package org.libertya.api.repository;

import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.stub.model.GenericRecord;
import org.libertya.api.stub.model.WindowRecordQuery;
import org.libertya.api.stub.model.WindowSchema;
import org.libertya.api.stub.model.WindowSchemaField;
import org.libertya.api.stub.model.WindowSchemaTab;
import org.openXpertya.model.MRole;
import org.openXpertya.util.DB;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Resuelve el destino y la rama contextual de Zoom sin recuperar colecciones de registros. */
@Repository
@RequiredArgsConstructor
public class ZoomRepository {
    private final WindowSchemaRepository schemas;
    private final GenericRepository generic;
    private final WindowRecordRepository records;
    private final DynamicLookupResolver lookups = new DynamicLookupResolver();

    public Map<String, Object> resolve(UserInfo info, int windowId, int tabId, int recordId, Integer columnId)
            throws AuthException, ModelException, NotFoundException {
        if (info == null || !info.hasRole())
            throw new AuthException("Se requiere un perfil para utilizar Zoom");
        if (windowId <= 0 || tabId <= 0 || recordId < 0)
            throw new ModelException("Identificadores de Zoom inválidos");

        WindowSchema schema = visibleSchema(info, windowId);
        WindowSchemaTab tab = visibleTab(schema, tabId);

        // Con columna se resuelve una referencia de origen. Sin ella se
        // vuelve a validar un destino directo (apertura o recarga del navegador).
        if (columnId != null) {
            MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
            if (role == null || !role.isTableAccess(tab.getAdTableId(), true))
                throw new AuthException("El perfil no tiene acceso a la tabla de origen");
            WindowSchemaField field = null;
            for (WindowSchemaField candidate : tab.getFields()) {
                if (columnId.equals(candidate.getAdColumnId())) {
                    field = candidate;
                    break;
                }
            }
            if (field == null || Boolean.TRUE.equals(field.isIsencrypted()) || field.getReference() == null
                    || !("lookup".equals(field.getReference().getType()) || "search".equals(field.getReference().getType())))
                throw new AuthException("El campo no admite Zoom o no está disponible en esta pestaña");

            DynamicLookupResolver.LookupTarget target = lookups.resolveTarget(
                    new DynamicLookupResolver.DynamicLookupInfo("Zoom", field.getColumnname(),
                            field.getAdReferenceId(), field.getAdReferenceValueId(), null, null));
            if (target == null)
                throw new ModelException("No se pudo resolver la tabla referenciada por el campo");
            GenericRepository.TableSpec spec = generic.resolveTable(info, target.tableName);
            if (!spec.getKeyColumn().equalsIgnoreCase(target.keyColumn))
                throw new ModelException("Zoom requiere una referencia a la clave primaria simple de la tabla");

            // La lectura por identidad aplica permisos de tabla, cliente,
            // organización y registro antes de consultar el contexto de venta/compra.
            GenericRecord record = recordId == 0 ? null
                    : readIdentity(info, spec, recordId, spec.getKeyColumn() + ",IsSOTrx");
            windowId = zoomWindow(spec.getTableName(), record, Boolean.TRUE.equals(schema.isIssotrx()));
            schema = visibleSchema(info, windowId);
            tab = null;
            for (WindowSchemaTab candidate : schema.getTabs()) {
                if (spec.getTableName().equalsIgnoreCase(candidate.getTablename())) {
                    tab = candidate;
                    break;
                }
            }
            if (tab == null)
                throw new AuthException("La ventana de destino no contiene una pestaña accesible para la tabla referenciada");
        }

        // Sin registro seleccionado se autoriza el alta, no una consulta
        // abierta de la tabla. En un detalle vacío no hay identidad padre
        // que permita construir un contexto inequívoco.
        if (recordId == 0) {
            if (tab.getTablevel() != 0)
                throw new ModelException("Para crear mediante Zoom en una pestaña detalle se necesita un registro padre");
            GenericRepository.TableSpec spec = generic.resolveTable(info, tab.getTablename());
            if (!canCreate(info, windowId, tab))
                throw new AuthException("El perfil no tiene permiso para crear registros en la ventana de destino");
            generic.checkWriteAccess(info, spec);
            records.validateTabWrite(info, tab.getAdTabId(), true);
            return destination(windowId, tab.getAdTabId(), 0, Collections.emptyMap(), true);
        }

        // Resolver de hijo a raíz, comprobando el acceso por identidad
        // antes de usar el vínculo de cada registro.
        List<WindowSchemaTab> branch = new ArrayList<>();
        List<Integer> ids = new ArrayList<>();
        WindowSchemaTab current = tab;
        int currentId = recordId;
        while (true) {
            branch.add(current);
            ids.add(currentId);
            GenericRepository.TableSpec spec = generic.resolveTable(info, current.getTablename());
            if (current.getTablevel() == 0) {
                readIdentity(info, spec, currentId, spec.getKeyColumn());
                break;
            }
            WindowSchemaTab parent = visibleTab(schema, current.getParentAdTabId());
            GenericRepository.TableSpec parentSpec = generic.resolveTable(info, parent.getTablename());
            String link = records.resolveParentLinkColumn(current.getAdTabId(), parent.getAdTableId(), parentSpec.getKeyColumn());
            if (current.getLinkColumnname() == null || !link.equalsIgnoreCase(current.getLinkColumnname()))
                throw new ModelException("No se pudo determinar inequívocamente el vínculo de Zoom con la pestaña padre");
            GenericRecord row = readIdentity(info, spec, currentId, spec.getKeyColumn() + "," + link);
            Object value = row.get(link.toLowerCase(Locale.ROOT));
            if (!(value instanceof Number) || ((Number) value).intValue() <= 0)
                throw new ModelException("No se pudo resolver el registro padre para Zoom");
            currentId = ((Number) value).intValue();
            current = parent;
        }

        // Validar la rama de raíz a hijo mediante el mismo universo de
        // consulta del CRUD contextual, incluido el WhereClause de CORE.
        Map<String, String> context = new LinkedHashMap<>();
        Map<Integer, Map<String, Integer>> ancestors = new LinkedHashMap<>();
        for (int i = branch.size() - 1; i >= 0; i--) {
            WindowSchemaTab item = branch.get(i);
            int id = ids.get(i);
            String key = generic.resolveTable(info, item.getTablename()).getKeyColumn();
            WindowRecordQuery query = new WindowRecordQuery()
                    .parentValues(new LinkedHashMap<>(context))
                    .filter(key + "=" + id).fields(key).limit(1).page(1);
            List<GenericRecord> match = records.retrieveTabRecords(info, item.getAdTabId(), query);
            if (match.size() != 1 || !String.valueOf(id).equals(String.valueOf(match.get(0).get(key.toLowerCase(Locale.ROOT)))))
                throw new AuthException("El registro no está disponible en la pestaña " + item.getName());
            if (i > 0) {
                if (isReserved(key) || context.keySet().stream().anyMatch(key::equalsIgnoreCase))
                    throw new ModelException("El contexto ancestral de Zoom no es inequívoco");
                context.put(key, String.valueOf(id));
                ancestors.put(item.getAdTabId(), Collections.singletonMap(key, id));
            }
        }
        return destination(windowId, tab.getAdTabId(), recordId, ancestors, canCreate(info, windowId, tab));
    }

    /** Zoom para referencias declaradas por formularios sin AD_Field. */
    public Map<String, Object> resolveTableZoom(UserInfo info, String tableName, int recordId, boolean sales)
            throws AuthException, ModelException, NotFoundException {
        if (info == null || !info.hasRole())
            throw new AuthException("Se requiere un perfil para utilizar Zoom");
        if (tableName == null || !tableName.matches("[A-Za-z][A-Za-z0-9_]{0,79}") || recordId < 0)
            throw new ModelException("Referencia de Zoom inválida");
        GenericRepository.TableSpec spec = generic.resolveTable(info, tableName);
        MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
        if (role == null || !role.isTableAccess(org.openXpertya.model.M_Table.get(info.getCtx(), spec.getTableName()).getAD_Table_ID(), true))
            throw new AuthException("El perfil no tiene acceso a la tabla referenciada");
        GenericRecord row = recordId == 0 ? null : readIdentity(info, spec, recordId, spec.getKeyColumn() + ",IsSOTrx");
        int windowId = configuredZoomWindow(spec.getTableName(), row, sales);
        if (windowId == 0) {
            // Algunas tablas de detalle no tienen ventana propia en AD_Table.
            // No elegir arbitrariamente entre varias ventanas del diccionario.
            String sql = "SELECT DISTINCT t.AD_Window_ID FROM AD_Tab t JOIN AD_Table d ON d.AD_Table_ID=t.AD_Table_ID "
                    + "JOIN AD_Window w ON w.AD_Window_ID=t.AD_Window_ID WHERE t.IsActive='Y' AND w.IsActive='Y' "
                    + "AND UPPER(d.TableName)=UPPER(?)";
            List<Integer> candidates = new ArrayList<>();
            try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
                ps.setString(1, spec.getTableName());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int id = rs.getInt(1);
                        if (role.getWindowAccess(id) != null) candidates.add(id);
                    }
                }
            } catch (SQLException e) {
                throw new ModelException("No se pudo consultar la ventana de mantenimiento");
            }
            List<Integer> visible = new ArrayList<>();
            for (int id : candidates) {
                WindowSchema candidate = schemas.retrieve(info, id, null);
                if (candidate != null && candidate.getTabs() != null && candidate.getTabs().stream()
                        .anyMatch(t -> spec.getTableName().equalsIgnoreCase(t.getTablename()))) visible.add(id);
            }
            if (visible.size() != 1)
                throw new ModelException("No existe una ventana de mantenimiento inequívoca y accesible para la referencia");
            windowId = visible.get(0);
        }
        WindowSchema schema = visibleSchema(info, windowId);
        WindowSchemaTab tab = null;
        for (WindowSchemaTab candidate : schema.getTabs()) {
            if (spec.getTableName().equalsIgnoreCase(candidate.getTablename())) {
                if (tab != null) throw new ModelException("La ventana contiene varias pestañas para la referencia");
                tab = candidate;
            }
        }
        if (tab == null) throw new AuthException("La tabla no tiene una pestaña accesible en la ventana de destino");
        if (recordId > 0) return resolve(info, windowId, tab.getAdTabId(), recordId, null);
        while (tab.getTablevel() > 0) {
            WindowSchemaTab parent = visibleTab(schema, tab.getParentAdTabId());
            if (parent.getTablevel() != tab.getTablevel() - 1)
                throw new ModelException("Jerarquía de mantenimiento inválida");
            tab = parent;
        }
        return resolveBrowse(info, windowId, tab.getAdTabId());
    }

    /** Una referencia vacía abre mantenimiento normal, no un alta sin padre. */
    public Map<String, Object> resolveBrowse(UserInfo info, int windowId, int tabId)
            throws AuthException, ModelException {
        if (info == null || !info.hasRole())
            throw new AuthException("Se requiere un perfil para utilizar Zoom");
        WindowSchemaTab tab = visibleTab(visibleSchema(info, windowId), tabId);
        MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
        if (tab.getTablevel() != 0 || role == null || !role.isTableAccess(tab.getAdTableId(), true))
            throw new AuthException("No se puede abrir la ventana de mantenimiento solicitada");
        Map<String, Object> result = destination(windowId, tabId, 0, Collections.emptyMap(), false);
        result.put("browse", true);
        return result;
    }

    private boolean canCreate(UserInfo info, int windowId, WindowSchemaTab tab) {
        MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
        return role != null
                && Boolean.TRUE.equals(role.getWindowAccess(windowId))
                && Boolean.TRUE.equals(role.getTabAccess(windowId, tab.getAdTabId()))
                && Boolean.TRUE.equals(tab.isIsinsertrecord())
                && !Boolean.TRUE.equals(tab.isIsreadonly())
                && tab.getCrudEndpoints() != null
                && tab.getCrudEndpoints().get("POST") != null
                && tab.getCrudEndpoints().get("GET") != null;
    }

    private Map<String, Object> destination(int windowId, int tabId, int recordId,
            Map<Integer, Map<String, Integer>> ancestors, boolean canCreate) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("windowId", windowId);
        result.put("tabId", tabId);
        result.put("recordId", recordId);
        result.put("ancestors", ancestors);
        result.put("canCreate", canCreate);
        return result;
    }

    private WindowSchema visibleSchema(UserInfo info, int id) throws AuthException {
        WindowSchema schema = schemas.retrieve(info, id, null);
        if (schema == null || schema.getTabs() == null || schema.getTabs().isEmpty())
            throw new AuthException("El perfil no tiene acceso a la ventana solicitada");
        return schema;
    }

    private WindowSchemaTab visibleTab(WindowSchema schema, Integer id) throws AuthException {
        if (id != null) {
            for (WindowSchemaTab tab : schema.getTabs()) {
                if (id.equals(tab.getAdTabId())) return tab;
            }
        }
        throw new AuthException("La pestaña solicitada no está disponible en esta ventana");
    }

    private GenericRecord readIdentity(UserInfo info, GenericRepository.TableSpec spec, int id, String fields)
            throws AuthException, ModelException, NotFoundException {
        GenericRecord row = generic.retrieveRecord(info, spec.getTableName(),
                Collections.singletonMap(spec.getKeyColumn(), id), fields)
                .orElseThrow(() -> new AuthException("El registro referenciado no existe o no es accesible"));
        if (!String.valueOf(id).equals(String.valueOf(row.get(spec.getKeyColumn().toLowerCase(Locale.ROOT)))))
            throw new AuthException("La identidad del registro no está disponible");
        return row;
    }

    private int zoomWindow(String tableName, GenericRecord record, boolean sourceIsSOTrx)
            throws ModelException {
        int window = configuredZoomWindow(tableName, record, sourceIsSOTrx);
        if (window > 0) return window;
        throw new ModelException("La tabla referenciada no tiene una ventana de Zoom definida");
    }

    private int configuredZoomWindow(String tableName, GenericRecord record, boolean sourceIsSOTrx)
            throws ModelException {
        String sql = "SELECT AD_Window_ID, PO_Window_ID FROM AD_Table WHERE IsActive='Y' AND UPPER(TableName)=UPPER(?)";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setString(1, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Object value = record == null ? null : record.get("issotrx");
                    boolean sales = value == null ? sourceIsSOTrx : Boolean.TRUE.equals(value) || "Y".equals(value);
                    int purchase = rs.getInt(2);
                    int window = !sales && purchase > 0 ? purchase : rs.getInt(1);
                    if (window > 0) return window;
                }
            }
        } catch (SQLException e) {
            throw new ModelException("No se pudo consultar la ventana de Zoom");
        }
        return 0;
    }

    private boolean isReserved(String key) {
        return "AD_Client_ID".equalsIgnoreCase(key) || "AD_Org_ID".equalsIgnoreCase(key)
                || "AD_User_ID".equalsIgnoreCase(key) || "AD_Role_ID".equalsIgnoreCase(key);
    }
}

