package org.libertya.api.repository;

import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.stub.model.GenericRecord;
import org.libertya.api.stub.model.WindowRecordQuery;
import org.libertya.api.stub.model.WindowCalloutRequest;
import org.libertya.api.stub.model.WindowCalloutResponse;
import org.libertya.api.util.WindowCalloutExecutor;
import org.libertya.api.security.ClientOrgAuth;
import org.openXpertya.model.MQuery;
import org.openXpertya.model.MRole;
import org.openXpertya.model.PO;
import java.util.LinkedHashMap;
import org.libertya.api.security.SafeQueryFilter;
import org.openXpertya.model.MQueryPreparation;
import org.openXpertya.model.MTab;
import org.openXpertya.model.MTabQueryDefinition;
import org.openXpertya.model.MWindow;
import org.openXpertya.model.MWindowVO;
import org.openXpertya.model.M_Column;
import org.openXpertya.model.M_Table;
import org.openXpertya.util.DB;
import org.openXpertya.util.Env;
import org.openXpertya.util.Trx;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Repository
@RequiredArgsConstructor
public class WindowRecordRepository extends AbstractRepository {

    private static final AtomicInteger NEXT_WINDOW_NO = new AtomicInteger(2000);

    private static final Pattern SORT_PATTERN = Pattern.compile(
            "(?i)^([A-Za-z][A-Za-z0-9_]*)(?:\\s+(ASC|DESC))?$");

    private final GenericRepository genericRepository;

    @FunctionalInterface
    private interface CoreTransactionWork<T> {
        T execute(String trxName) throws ModelException, NotFoundException, AuthException;
    }

    /**
     * La transacción pertenece al repositorio contextual. Ante cualquier
     * fallo no se confirma ninguna escritura realizada con este trxName.
     */
    private <T> T inCoreTransaction(CoreTransactionWork<T> work)
            throws ModelException, NotFoundException, AuthException {
        Trx trx = Trx.createTrx(Trx.createTrxName());
        boolean committed = false;
        try {
            T result = work.execute(trx.getTrxName());
            if (!trx.commit())
                throw new ModelException("No se pudo confirmar la transacción contextual");
            committed = true;
            return result;
        } finally {
            try {
                if (!committed)
                    trx.rollback();
            } finally {
                trx.close(false);
            }
        }
    }



    /* =========================== API pública =========================== */

    public List<GenericRecord> retrieveTabRecords(UserInfo info, int adTabId, WindowRecordQuery query)
            throws ModelException, NotFoundException, AuthException {

        return withTab(info, adTabId, query,
                (tab, windowNo) -> retrieveRecords(info, tab, windowNo, query));
    }

    public int countTabRecords(UserInfo info, int adTabId, WindowRecordQuery query)
            throws ModelException, NotFoundException, AuthException {

        return withTab(info, adTabId, query,
                (tab, windowNo) -> countRecords(info, tab, windowNo, query));
    }


    /**
     * Verifica autorización contextual para escrituras de una pestaña.
     * No ejecuta la escritura: la invocación posterior debe volver a
     * verificar los permisos de tabla/registro en el repositorio genérico.
     */
    public void validateTabWrite(UserInfo info, int adTabId, boolean inserting)
            throws ModelException, NotFoundException, AuthException {
        withTab(info, adTabId, null, (tab, windowNo) -> {
            String sql = "SELECT IsReadOnly, IsInsertRecord FROM AD_Tab WHERE AD_Tab_ID=? AND IsActive='Y'";
            try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
                ps.setInt(1, adTabId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next())
                        throw new NotFoundException("Pestaña inexistente o inactiva");
                    if ("Y".equalsIgnoreCase(rs.getString("IsReadOnly")))
                        throw new AuthException("La pestaña es de solo lectura");
                    if (inserting && !"Y".equalsIgnoreCase(rs.getString("IsInsertRecord")))
                        throw new AuthException("La pestaña no permite insertar registros");
                }
            } catch (java.sql.SQLException ex) {
                throw new ModelException("No fue posible validar los permisos de la pestaña: " + ex.getMessage());
            }
            return null;
        });
    }

    /**
     * Escrituras contextuales: comprueba el registro contra el mismo universo
     * de consulta de la pestaña, con contexto maestro/detalle.
     */
    /**
     * Creación contextual de pestañas raíz. Las pestañas detalle requieren
     * validación explícita de la relación padre/hijo antes de habilitar POST.
     */
    /**
     * Inserción contextual. En detalles solo se habilita una relación directa
     * inequívoca con el padre, que se valida y se impone desde el servidor.
     */
    public String insertTabRecord(UserInfo info, int tabId,
            Map<String, String> parentValues, Map<String, Object> values)
            throws ModelException, NotFoundException, AuthException {
        if (values == null || values.isEmpty())
            throw new ModelException("Debe indicar los valores del nuevo registro");
        validateWriteParentValues(info, tabId, parentValues);
        return inCoreTransaction(trxName -> withTab(info, tabId, parentQuery(parentValues), (tab, windowNo) -> {
            checkTabWritable(tabId);
            String sql = "SELECT IsInsertRecord FROM AD_Tab WHERE AD_Tab_ID=? AND IsActive='Y'";
            try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
                ps.setInt(1, tabId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !"Y".equalsIgnoreCase(rs.getString(1)))
                        throw new AuthException("La pestaña no permite crear registros");
                }
            } catch (java.sql.SQLException e) {
                throw new ModelException("Error verificando creación en pestaña: " + e.getMessage());
            }
            GenericRepository.TableSpec spec = genericRepository.resolveTable(
                    info, tab.getQueryDefinition().getTableName());
            validateAncestorRelations(info, tabId, parentValues, trxName);
            ParentLink parent = requireParentContext(info, tab, parentValues, trxName);
            Map<String, Object> insertValues = new HashMap<>(values);
            if (parent != null) {
                M_Table childTable = M_Table.get(info.getCtx(), spec.getTableName());
                if (childTable == null || childTable.getColumn(parent.key) == null)
                    throw new AuthException("No se puede resolver una relación directa padre-hijo para crear el detalle");
                for (String field : values.keySet()) {
                    if (parent.key.equalsIgnoreCase(field))
                        throw new AuthException("La referencia al padre debe provenir exclusivamente del contexto validado");
                }
                insertValues.put(parent.key, parent.id);
            }
            String createdId = genericRepository.insertRecord(info, spec.getTableName(), insertValues, trxName);
            // Verificar antes del commit que el registro nuevo resulte
            // efectivamente visible dentro del universo de esta pestaña.
            int numericId;
            try {
                numericId = Integer.parseInt(createdId);
            } catch (NumberFormatException ex) {
                throw new ModelException("La creación contextual requiere una clave primaria numérica simple");
            }
            contextualTable(info, tab, windowNo, numericId, trxName);
            verifyParentLink(info, spec, numericId, parent, trxName);
            return createdId;
        }));
    }

    public void updateTabRecord(UserInfo info, int tabId, int recordId,
            Map<String, String> parentValues, Map<String, Object> values)
            throws ModelException, NotFoundException, AuthException {
        if (values == null || values.isEmpty())
            throw new ModelException("Debe indicar al menos un campo para actualizar");
        validateWriteParentValues(info, tabId, parentValues);
        inCoreTransaction(trxName -> withTab(info, tabId, parentQuery(parentValues), (tab, windowNo) -> {
            validateAncestorRelations(info, tabId, parentValues, trxName);
            ParentLink parent = requireParentContext(info, tab, parentValues, trxName);
            checkTabWritable(tabId);
            GenericRepository.TableSpec spec = genericRepository.resolveTable(
                    info, tab.getQueryDefinition().getTableName());
            lockRecordForWrite(spec, recordId, trxName);
            spec = contextualTable(info, tab, windowNo, recordId, trxName);
            verifyParentLink(info, spec, recordId, parent, trxName);
            if (parent != null) {
                for (String field : values.keySet()) {
                    if (parent.key.equalsIgnoreCase(field))
                        throw new AuthException("No se permite cambiar la referencia al padre desde esta pestaña");
                }
            }
            genericRepository.updateRecord(info, spec.getTableName(), recordId, values, trxName);
            // Un PUT no puede desplazar el registro fuera del universo
            // contextual que autorizó la modificación.
            contextualTable(info, tab, windowNo, recordId, trxName);
            verifyParentLink(info, spec, recordId, parent, trxName);
            return null;
        }));
    }

    public void deleteTabRecord(UserInfo info, int tabId, int recordId,
            Map<String, String> parentValues)
            throws ModelException, NotFoundException, AuthException {
        validateWriteParentValues(info, tabId, parentValues);
        inCoreTransaction(trxName -> withTab(info, tabId, parentQuery(parentValues), (tab, windowNo) -> {
            validateAncestorRelations(info, tabId, parentValues, trxName);
            ParentLink parent = requireParentContext(info, tab, parentValues, trxName);
            checkTabWritable(tabId);
            GenericRepository.TableSpec spec = genericRepository.resolveTable(
                    info, tab.getQueryDefinition().getTableName());
            lockRecordForWrite(spec, recordId, trxName);
            spec = contextualTable(info, tab, windowNo, recordId, trxName);
            verifyParentLink(info, spec, recordId, parent, trxName);
            genericRepository.deleteRecord(info, spec.getTableName(), recordId, trxName);
            return null;
        }));
    }

    /**
     * Un detalle no puede evaluarse con contexto padre ausente: las
     * expresiones de CORE podrían quedar sin resolver o ampliar el filtro.
     */
    /**
     * Las variables de contexto provienen del cliente y se aplican a Env.
     * Las escrituras solo admiten identificadores de registros, nunca
     * variables de seguridad, organización o contexto arbitrario.
     */
    /**
     * Solo admite claves primarias de las pestañas ancestras reales.
     * Se valida antes de poblar Env para impedir inyección de variables
     * arbitrarias con apariencia de identificadores.
     */
    private void validateWriteParentValues(UserInfo info, int tabId,
            Map<String, String> values) throws AuthException, ModelException, NotFoundException {
        if (info == null)
            throw new AuthException("Usuario no autenticado");
        String sql = "SELECT p.AD_Table_ID, p.TabLevel FROM AD_Tab c "
                + "JOIN AD_Tab p ON p.AD_Window_ID=c.AD_Window_ID "
                + "AND p.IsActive='Y' AND p.SeqNo<c.SeqNo "
                + "WHERE c.AD_Tab_ID=? AND c.IsActive='Y' ORDER BY p.SeqNo";
        int targetLevel;
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT TabLevel FROM AD_Tab WHERE AD_Tab_ID=? AND IsActive='Y'", null)) {
            ps.setInt(1, tabId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new AuthException("Pestaña no disponible");
                targetLevel = rs.getInt(1);
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error consultando nivel de pestaña: " + e.getMessage());
        }
        // Reconstruye la rama activa: una pestaña del mismo nivel reemplaza
        // a sus hermanas; una de nivel inferior cierra los descendientes.
        List<Integer> branch = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, tabId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int level = rs.getInt(2);
                    if (level < 0 || level > branch.size())
                        throw new AuthException("Jerarquía de pestañas inconsistente");
                    while (branch.size() > level)
                        branch.remove(branch.size() - 1);
                    branch.add(rs.getInt(1));
                }
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error resolviendo jerarquía de pestañas: " + e.getMessage());
        }
        if (targetLevel < 0 || targetLevel > branch.size())
            throw new AuthException("Jerarquía de pestañas incompleta");
        while (branch.size() > targetLevel)
            branch.remove(branch.size() - 1);
        Set<String> allowed = new HashSet<>();
        for (Integer tableId : branch) {
            M_Table table = M_Table.get(info.getCtx(), tableId);
            if (table == null)
                throw new AuthException("Metadatos de tabla ancestra no disponibles");
            GenericRepository.TableSpec spec = genericRepository.resolveTable(info, table.getTableName());
            if (!allowed.add(spec.getKeyColumn().toLowerCase(Locale.ROOT)))
                throw new AuthException("La jerarquía reutiliza una clave primaria y no admite un contexto inequívoco");
        }
        if (values == null || values.isEmpty()) {
            if (targetLevel > 0)
                throw new AuthException("Falta el contexto de las pestañas ancestras");
            return;
        }
        Set<String> supplied = new HashSet<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || !supplied.add(key.toLowerCase(Locale.ROOT))
                    || !allowed.contains(key.toLowerCase(Locale.ROOT))
                    || value == null || !value.matches("[0-9]{1,10}"))
                throw new AuthException("El contexto contiene una columna ajena a la jerarquía de pestañas");
            try {
                if (Integer.parseInt(value) <= 0)
                    throw new AuthException("Identificador padre inválido");
            } catch (NumberFormatException e) {
                throw new AuthException("Identificador padre fuera de rango");
            }
        }
        if (supplied.size() != allowed.size())
            throw new AuthException("Faltan identificadores de pestañas ancestras");

    }

    /**
     * Comprobación relacional ejecutada dentro de la misma Trx CORE que
     * la escritura. No se confía en relaciones suministradas por el cliente.
     */
    private void validateAncestorRelations(UserInfo info, int tabId,
            Map<String, String> values, String trxName)
            throws AuthException, ModelException, NotFoundException {
        if (values == null || values.isEmpty())
            return;
        String sql = "SELECT p.AD_Tab_ID, p.AD_Table_ID, p.TabLevel, c.TabLevel FROM AD_Tab c "
                + "JOIN AD_Tab p ON p.AD_Window_ID=c.AD_Window_ID "
                + "AND p.IsActive='Y' AND p.SeqNo<c.SeqNo "
                + "WHERE c.AD_Tab_ID=? AND c.IsActive='Y' ORDER BY p.SeqNo";
        List<Integer> tableIds = new ArrayList<>();
        int targetLevel = -1;
        List<Integer> ancestorTabIds = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, trxName)) {
            ps.setInt(1, tabId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int level = rs.getInt(3);
                    targetLevel = rs.getInt(4);
                    if (level < 0 || level > tableIds.size())
                        throw new AuthException("Jerarquía de pestañas inconsistente");
                    while (tableIds.size() > level) {
                        tableIds.remove(tableIds.size() - 1);
                        ancestorTabIds.remove(ancestorTabIds.size() - 1);
                    }
                    tableIds.add(rs.getInt(2));
                    ancestorTabIds.add(rs.getInt(1));
                }
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error consultando ancestros: " + e.getMessage());
        }
        if (targetLevel < 0 || targetLevel > tableIds.size())
            throw new AuthException("Jerarquía de pestañas incompleta");
        while (tableIds.size() > targetLevel) {
            tableIds.remove(tableIds.size() - 1);
            ancestorTabIds.remove(ancestorTabIds.size() - 1);
        }
        List<GenericRepository.TableSpec> branch = new ArrayList<>();
        for (Integer tableId : tableIds) {
            M_Table table = M_Table.get(info.getCtx(), tableId);
            if (table == null)
                throw new AuthException("Tabla ancestral no disponible");
            branch.add(genericRepository.resolveTable(info, table.getTableName()));
        }
        Set<String> uniqueKeys = new HashSet<>();
        for (GenericRepository.TableSpec ancestor : branch) {
            if (!uniqueKeys.add(ancestor.getKeyColumn().toLowerCase(Locale.ROOT)))
                throw new AuthException("La jerarquía reutiliza una clave primaria y no admite un contexto inequívoco");
        }
        // Bloquear siempre en orden raíz -> hoja para minimizar
        // interbloqueos entre operaciones sobre una misma jerarquía.
        // La autorización genérica sigue siendo necesaria: el bloqueo
        // por sí solo no concede acceso al registro.
        for (GenericRepository.TableSpec ancestor : branch) {
            int id = contextRecordId(values, ancestor.getKeyColumn());
            lockRecordForWrite(ancestor, id, trxName);
            if (!genericRepository.retrieveRecord(info, ancestor.getTableName(), id,
                    ancestor.getKeyColumn()).isPresent())
                throw new AuthException("Registro ancestral inexistente o no accesible");
        }
        // Cada ancestro debe ser visible bajo el WhereClause contextual
        // de SU pestaña, no solamente bajo los permisos de tabla.
        Map<String, String> prefix = new HashMap<>();
        for (int i = 0; i < branch.size(); i++) {
            GenericRepository.TableSpec ancestor = branch.get(i);
            final int ancestorId = contextRecordId(values, ancestor.getKeyColumn());
            final int ancestorTabId = ancestorTabIds.get(i);
            final Map<String, String> ancestorContext = new HashMap<>(prefix);
            withTab(info, ancestorTabId, parentQuery(ancestorContext), (tab, windowNo) -> {
                contextualTable(info, tab, windowNo, ancestorId, trxName);
                return null;
            });
            prefix.put(ancestor.getKeyColumn(), String.valueOf(ancestorId));
        }
        for (int i = 1; i < branch.size(); i++) {
            GenericRepository.TableSpec parent = branch.get(i - 1);
            GenericRepository.TableSpec child = branch.get(i);
            // Aplicar exactamente la misma resolución de vínculo utilizada
            // para la pestaña destino: AD_Tab.AD_Column_ID o IsParent
            // inequívoco. La mera existencia de una columna homónima
            // no prueba que sea la relación configurada en la ventana.
            M_Table parentTable = M_Table.get(info.getCtx(), parent.getTableName());
            if (parentTable == null)
                throw new AuthException("Metadatos del padre ancestral no disponibles");
            String linkColumn = resolveParentLinkColumn(
                    ancestorTabIds.get(i), parentTable.getAD_Table_ID(), parent.getKeyColumn());
            String relationSql = "SELECT 1 FROM " + child.getTableName()
                    + " WHERE " + child.getKeyColumn() + "=? AND "
                    + linkColumn + "=?";
            try (PreparedStatement ps = DB.prepareStatement(relationSql, trxName)) {
                ps.setInt(1, contextRecordId(values, child.getKeyColumn()));
                ps.setInt(2, contextRecordId(values, parent.getKeyColumn()));
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next())
                        throw new AuthException("Los registros ancestrales no pertenecen a la misma jerarquía");
                }
            } catch (java.sql.SQLException e) {
                throw new ModelException("Error validando jerarquía de registros: " + e.getMessage());
            }
        }
    }

    /** Identidad de un ancestro, separada del contexto plano de CORE. */
    private static final class AncestorIdentity {
        final int tabId;
        final GenericRepository.TableSpec spec;
        final Object[] identity;

        AncestorIdentity(int tabId, GenericRepository.TableSpec spec, Object[] identity) {
            this.tabId = tabId;
            this.spec = spec;
            this.identity = identity;
        }
    }

    /**
     * Reconstruye exclusivamente la rama de ancestros de la pestaña destino.
     * Las identidades se reciben por AD_Tab_ID, nunca por nombre de tabla.
     */
    private List<AncestorIdentity> resolveAncestorIdentities(UserInfo info, int tabId,
            Map<Integer, ? extends Map<String, ?>> identities, String trxName)
            throws AuthException, ModelException, NotFoundException {
        if (info == null)
            throw new AuthException("Usuario no autenticado");
        int targetLevel;
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT TabLevel FROM AD_Tab WHERE AD_Tab_ID=? AND IsActive='Y'", trxName)) {
            ps.setInt(1, tabId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new AuthException("Pestaña no disponible");
                targetLevel = rs.getInt(1);
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error consultando nivel de pestaña: " + e.getMessage());
        }
        String sql = "SELECT p.AD_Tab_ID, p.AD_Table_ID, p.TabLevel FROM AD_Tab c "
                + "JOIN AD_Tab p ON p.AD_Window_ID=c.AD_Window_ID "
                + "AND p.IsActive='Y' AND p.SeqNo<c.SeqNo "
                + "WHERE c.AD_Tab_ID=? AND c.IsActive='Y' ORDER BY p.SeqNo, p.AD_Tab_ID";
        List<int[]> branch = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, trxName)) {
            ps.setInt(1, tabId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int level = rs.getInt(3);
                    if (level < 0 || level > branch.size())
                        throw new AuthException("Jerarquía de pestañas inconsistente");
                    while (branch.size() > level)
                        branch.remove(branch.size() - 1);
                    branch.add(new int[]{rs.getInt(1), rs.getInt(2)});
                }
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error consultando ancestros: " + e.getMessage());
        }
        if (targetLevel < 0 || targetLevel > branch.size())
            throw new AuthException("Jerarquía de pestañas incompleta");
        while (branch.size() > targetLevel)
            branch.remove(branch.size() - 1);
        if ((identities == null ? 0 : identities.size()) != branch.size())
            throw new AuthException("El contexto debe contener exactamente las identidades ancestrales");
        List<AncestorIdentity> result = new ArrayList<>();
        for (int[] ancestor : branch) {
            M_Table table = M_Table.get(info.getCtx(), ancestor[1]);
            if (table == null || !identities.containsKey(ancestor[0]))
                throw new AuthException("Falta contexto de una pestaña ancestral");
            GenericRepository.TableSpec spec = genericRepository.resolveTableIdentity(info, table.getTableName());
            Object[] identity = genericRepository.resolveIdentityValues(spec, identities.get(ancestor[0]));
            result.add(new AncestorIdentity(ancestor[0], spec, identity));
        }
        return result;
    }

    /**
     * Valida y bloquea la rama ancestral antes de operar sobre la pestaña destino.
     * CORE solo garantiza un vínculo automático de una columna por nivel.
     */
    private Map<String, String> validateStructuredAncestors(UserInfo info, int targetTabId,
            List<AncestorIdentity> ancestors, String trxName)
            throws AuthException, ModelException, NotFoundException {
        Map<String, String> context = new HashMap<>();
        for (AncestorIdentity ancestor : ancestors) {
            if (!ancestor.spec.hasLegacyNumericKey() || ancestor.spec.isView())
                throw new AuthException("La pestaña ancestral no posee una identidad simple bloqueable: " + ancestor.tabId);
        }
        AncestorIdentity previous = null;
        for (AncestorIdentity ancestor : ancestors) {
            String key = ancestor.spec.getKeyColumns()[0];
            Object value = ancestor.identity[0];
            if (!(value instanceof Integer) || ((Integer) value) <= 0)
                throw new AuthException("Identificador ancestral inválido");
            if (key.equalsIgnoreCase("AD_Client_ID") || key.equalsIgnoreCase("AD_Org_ID")
                    || key.equalsIgnoreCase("AD_Role_ID") || key.equalsIgnoreCase("AD_User_ID"))
                throw new AuthException("La clave ancestral coincide con una variable de contexto reservada");
            for (String existing : context.keySet()) {
                if (existing.equalsIgnoreCase(key))
                    throw new AuthException("CORE no permite representar inequívocamente las claves ancestrales repetidas");
            }
            lockRecordForWrite(ancestor.spec, ancestor.identity, trxName);
            Map<String, Object> identity = new HashMap<>();
            identity.put(key, value);
            if (!genericRepository.retrieveRecord(info, ancestor.spec.getTableName(), identity, key).isPresent())
                throw new AuthException("Registro ancestral inexistente o no accesible");
            final AncestorIdentity immediateParent = previous;
            withTab(info, ancestor.tabId, parentQuery(new HashMap<>(context)), (tab, windowNo) -> {
                if (immediateParent != null)
                    checkedStructuredLink(info, tab, immediateParent);
                contextualTable(info, tab, windowNo, ancestor.spec, ancestor.identity, trxName);
                return null;
            });
            if (previous != null)
                verifyStructuredParentLink(info, ancestor.tabId, ancestor.spec, ancestor.identity, previous, trxName);
            context.put(key, String.valueOf(value));
            previous = ancestor;
        }
        if (previous != null)
            resolveStructuredParentLink(info, targetTabId, previous);
        return context;
    }

    private String resolveStructuredParentLink(UserInfo info, int childTabId, AncestorIdentity parent)
            throws AuthException, ModelException {
        String[] keys = parent.spec.getKeyColumns();
        if (keys.length != 1)
            throw new AuthException("CORE no garantiza vínculos con padres de identidad compuesta");
        M_Table table = M_Table.get(info.getCtx(), parent.spec.getTableName());
        if (table == null)
            throw new AuthException("Metadatos del padre no disponibles");
        String link = resolveParentLinkColumn(childTabId, table.getAD_Table_ID(), keys[0]);
        // CORE interpreta los nombres terminados en _ID como números.
        if (link.endsWith("_ID") && !(parent.identity[0] instanceof Number))
            throw new AuthException("El vínculo alfanumérico no es compatible con el contexto de CORE");
        return link;
    }

    private void verifyStructuredParentLink(UserInfo info, int childTabId, GenericRepository.TableSpec child,
            Object[] childIdentity, AncestorIdentity parent, String trxName)
            throws AuthException, ModelException {
        String link = resolveStructuredParentLink(info, childTabId, parent);
        String sql = "SELECT 1 FROM " + child.getTableName() + " WHERE "
                + getParameterizedKeyWhereClause(child.getKeyColumns(), childIdentity) + " AND " + link + "=?";
        try (PreparedStatement ps = DB.prepareStatement(sql, trxName)) {
            for (int i = 0; i < childIdentity.length; i++)
                ps.setObject(i + 1, childIdentity[i]);
            ps.setObject(childIdentity.length + 1, parent.identity[0]);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new AuthException("El registro no pertenece al padre indicado");
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error verificando relación padre-hijo: " + e.getMessage());
        }
    }

    /**
     * Convierte las identidades por AD_Tab_ID del contrato REST.
     * Compartido con el CRUD contextual.
     */
    public static Map<Integer, GenericRecord> parseAncestorIdentities(Map<String, GenericRecord> source)
            throws ModelException {
        if (source == null)
            throw new ModelException("Se requiere el contexto ancestral");
        Map<Integer, GenericRecord> result = new LinkedHashMap<>();
        for (Map.Entry<String, GenericRecord> entry : source.entrySet()) {
            String key = entry.getKey();
            if (key == null || !key.matches("[1-9][0-9]*") || entry.getValue() == null || entry.getValue().isEmpty())
                throw new ModelException("Identidad ancestral inválida");
            final int tabId;
            try {
                tabId = Integer.parseInt(key);
            } catch (NumberFormatException ex) {
                throw new ModelException("Identificador ancestral fuera de rango");
            }
            if (result.putIfAbsent(tabId, entry.getValue()) != null)
                throw new ModelException("Identificador de pestaña ancestral duplicado");
        }
        return result;
    }

    /**
     * Callout de detalle sobre una ventana CORE temporal, con toda la cadena
     * de ancestros autorizada y cargada desde la base de datos. No guarda POs.
     */
    public WindowCalloutResponse executeDetailCallout(UserInfo info, int tabId, WindowCalloutRequest request)
            throws AuthException, ModelException, NotFoundException {
        if (request == null || request.getAdFieldId() == null || request.getValues() == null)
            throw new ModelException("Se requieren ad_field_id y values");
        boolean inserting = Boolean.TRUE.equals(request.isInserting());
        Map<Integer, GenericRecord> ancestors = parseAncestorIdentities(request.getAncestors());
        return inCoreTransaction(trxName -> {
            List<AncestorIdentity> branch = resolveAncestorIdentities(info, tabId, ancestors, trxName);
            if (branch.isEmpty())
                throw new AuthException("El callout de detalle requiere ancestros");
            Map<String, String> context = validateStructuredAncestors(info, tabId, branch, trxName);
            validateTabWrite(info, tabId, inserting);

            return withWindowTab(info, tabId, parentQuery(context), (window, tab, windowNo) -> {
                try {
                    MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
                    if (role == null || !Boolean.TRUE.equals(role.getWindowAccess(window.getAD_Window_ID())))
                        throw new AuthException("Acceso de escritura no autorizado a la ventana");
                    AncestorIdentity parent = structuredParent(tab, branch);
                    String link = checkedStructuredLink(info, tab, parent);
                    GenericRepository.TableSpec spec = genericRepository.resolveTableIdentity(info, tab.getTableName());
                    if (spec.isView())
                        throw new AuthException("No se puede ejecutar un callout de escritura sobre una vista");
                    genericRepository.checkWriteAccess(info, spec);

                    Object[] targetIdentity = null;
                    if (!inserting) {
                        String[] keys = spec.getKeyColumns();
                        if (request.getRecordIds() == null || request.getRecordIds().size() != keys.length)
                            throw new ModelException("Se requiere la identidad completa del registro");
                        Map<String, Object> identity = new LinkedHashMap<>();
                        for (int i = 0; i < keys.length; i++)
                            identity.put(keys[i], request.getRecordIds().get(i));
                        targetIdentity = genericRepository.resolveIdentityValues(spec, identity);
                        lockRecordForWrite(spec, targetIdentity, trxName);
                        contextualTable(info, tab, windowNo, spec, targetIdentity, trxName);
                        verifyStructuredParentLink(info, tabId, spec, targetIdentity, parent, trxName);
                        PO po = getPO(info, spec.getTableName(), keys, targetIdentity, trxName);
                        ClientOrgAuth.validateWrite(info, po, true);
                    }

                    // No alcanza con los IDs: los callouts consultan campos de
                    // la cabecera mediante Env y el estado de cada MTab.
                    AncestorIdentity previous = null;
                    for (AncestorIdentity ancestor : branch) {
                        MTab ancestorTab = findTab(window, ancestor.tabId);
                        if (previous != null) {
                            String ancestorLink = checkedStructuredLink(info, ancestorTab, previous);
                            Env.setContext(info.getCtx(), windowNo, ancestorLink,
                                    String.valueOf(previous.identity[0]));
                        }
                        MQuery query = identityQuery(ancestor.spec, ancestor.identity);
                        ancestorTab.setQuery(query);
                        ancestorTab.query(false, 0);
                        String key = ancestor.spec.getKeyColumns()[0];
                        if (!ancestorTab.isOpen() || ancestorTab.getRowCount() != 1
                                || !String.valueOf(ancestor.identity[0]).equals(String.valueOf(ancestorTab.getValue(key))))
                            throw new AuthException("No se pudo posicionar la pestaña ancestral");
                        previous = ancestor;
                    }

                    Env.setContext(info.getCtx(), windowNo, link, String.valueOf(parent.identity[0]));
                    if (inserting) {
                        // No cargar ni navegar otras líneas cuando sólo se
                        // requiere una fila de trabajo temporal.
                        MQuery empty = new MQuery(spec.getTableName());
                        empty.addRestriction("1=0");
                        tab.setQuery(empty);
                    } else {
                        tab.setQuery(identityQuery(spec, targetIdentity));
                    }
                    return new WindowCalloutExecutor().executeInTab(info, tab, request,
                            link, (Integer) parent.identity[0]);
                } finally {
                    WindowCalloutExecutor.discardWindowChanges(window);
                }
            });
        });
    }

    private MQuery identityQuery(GenericRepository.TableSpec spec, Object[] identity) {
        MQuery query = new MQuery(spec.getTableName());
        String[] keys = spec.getKeyColumns();
        for (int i = 0; i < keys.length; i++)
            query.addRestriction(keys[i], MQuery.EQUAL, identity[i]);
        return query;
    }

    /** Alta contextual por identidad completa, sin modificar el contrato histórico. */
    public Map<String, Object> insertTabRecordByIdentity(UserInfo info, int tabId,
            Map<Integer, ? extends Map<String, ?>> ancestors, Map<String, Object> values)
            throws ModelException, NotFoundException, AuthException {
        if (values == null || values.isEmpty())
            throw new ModelException("Debe indicar los valores del nuevo registro");
        return inCoreTransaction(trxName -> {
            List<AncestorIdentity> branch = resolveAncestorIdentities(info, tabId, ancestors, trxName);
            Map<String, String> context = validateStructuredAncestors(info, tabId, branch, trxName);
            return withTab(info, tabId, parentQuery(context), (tab, windowNo) -> {
                validateTabWrite(info, tabId, true);
                GenericRepository.TableSpec spec = genericRepository.resolveTableIdentity(info, tab.getQueryDefinition().getTableName());
                AncestorIdentity parent = structuredParent(tab, branch);
                Map<String, Object> insertValues = new HashMap<>(values);
                if (parent != null) {
                    String link = checkedStructuredLink(info, tab, parent);
                    rejectParentField(values, link);
                    insertValues.put(link, parent.identity[0]);
                }
                Map<String, Object> created = genericRepository.insertRecordByIdentity(info, spec.getTableName(), insertValues, trxName);
                Object[] id = genericRepository.resolveIdentityValues(spec, created);
                contextualTable(info, tab, windowNo, spec, id, trxName);
                if (parent != null)
                    verifyStructuredParentLink(info, tabId, spec, id, parent, trxName);
                return created;
            });
        });
    }

    public void updateTabRecordByIdentity(UserInfo info, int tabId, Map<String, ?> identity,
            Map<Integer, ? extends Map<String, ?>> ancestors, Map<String, Object> values)
            throws ModelException, NotFoundException, AuthException {
        if (values == null || values.isEmpty())
            throw new ModelException("Debe indicar al menos un campo para actualizar");
        writeExistingTabRecordByIdentity(info, tabId, identity, ancestors, values, false);
    }

    public void deleteTabRecordByIdentity(UserInfo info, int tabId, Map<String, ?> identity,
            Map<Integer, ? extends Map<String, ?>> ancestors)
            throws ModelException, NotFoundException, AuthException {
        writeExistingTabRecordByIdentity(info, tabId, identity, ancestors, null, true);
    }

    private void writeExistingTabRecordByIdentity(UserInfo info, int tabId, Map<String, ?> identity,
            Map<Integer, ? extends Map<String, ?>> ancestors, Map<String, Object> values, boolean deleting)
            throws ModelException, NotFoundException, AuthException {
        inCoreTransaction(trxName -> {
            List<AncestorIdentity> branch = resolveAncestorIdentities(info, tabId, ancestors, trxName);
            Map<String, String> context = validateStructuredAncestors(info, tabId, branch, trxName);
            return withTab(info, tabId, parentQuery(context), (tab, windowNo) -> {
                checkTabWritable(tabId);
                GenericRepository.TableSpec spec = genericRepository.resolveTableIdentity(info, tab.getQueryDefinition().getTableName());
                if (spec.isView())
                    throw new AuthException("No se permite escribir sobre una vista");
                AncestorIdentity parent = structuredParent(tab, branch);
                Object[] id = genericRepository.resolveIdentityValues(spec, identity);
                if (parent != null) {
                    String link = checkedStructuredLink(info, tab, parent);
                    if (!deleting)
                        rejectParentField(values, link);
                }
                lockRecordForWrite(spec, id, trxName);
                contextualTable(info, tab, windowNo, spec, id, trxName);
                if (parent != null)
                    verifyStructuredParentLink(info, tabId, spec, id, parent, trxName);
                if (deleting) {
                    if (!spec.supportsIdentityDelete())
                        throw new ModelException("Eliminación contextual no habilitada para esta identidad");
                    genericRepository.deleteRecord(info, spec.getTableName(), identity, trxName);
                } else {
                    genericRepository.updateRecord(info, spec.getTableName(), identity, values, trxName);
                    contextualTable(info, tab, windowNo, spec, id, trxName);
                    if (parent != null)
                        verifyStructuredParentLink(info, tabId, spec, id, parent, trxName);
                }
                return null;
            });
        });
    }

    private AncestorIdentity structuredParent(MTab tab, List<AncestorIdentity> branch) throws AuthException {
        if (tab.getTabLevel() != branch.size() || (tab.isDetail() && branch.isEmpty()))
            throw new AuthException("Contexto ancestral incompatible con la pestaña");
        return branch.isEmpty() ? null : branch.get(branch.size() - 1);
    }

    private String checkedStructuredLink(UserInfo info, MTab tab, AncestorIdentity parent)
            throws AuthException, ModelException {
        String link = resolveStructuredParentLink(info, tab.getAD_Tab_ID(), parent);
        if (!link.equalsIgnoreCase(tab.getLinkColumnName()))
            throw new AuthException("El vínculo validado no coincide con el vínculo efectivo de CORE");
        return link;
    }

    private void rejectParentField(Map<String, Object> values, String link) throws AuthException {
        for (String field : values.keySet()) {
            if (link.equalsIgnoreCase(field))
                throw new AuthException("La referencia al padre debe provenir exclusivamente del contexto validado");
        }
    }

    private int contextRecordId(Map<String, String> values, String column) throws AuthException {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (column.equalsIgnoreCase(entry.getKey())) {
                try {
                    return Integer.parseInt(entry.getValue());
                } catch (NumberFormatException ex) {
                    throw new AuthException("Identificador ancestral inválido");
                }
            }
        }
        throw new AuthException("Falta identificador ancestral: " + column);
    }

    private ParentLink requireParentContext(UserInfo info, MTab tab, Map<String, String> parentValues, String trxName)
            throws AuthException, ModelException, NotFoundException {
        if (tab.getTabLevel() <= 0)
            return null;
        if (parentValues == null || parentValues.isEmpty())
            throw new AuthException("Se requiere contexto del registro padre para operar en una pestaña detalle");

        for (Map.Entry<String, String> entry : parentValues.entrySet()) {
            if (entry.getKey() == null || !entry.getKey().matches("[A-Za-z_][A-Za-z0-9_]*")
                    || entry.getValue() == null || entry.getValue().trim().isEmpty())
                throw new AuthException("Contexto del registro padre inválido o incompleto");
        }

        // El padre inmediato se identifica por la jerarquía de AD_Tab, no por
        // un nombre de columna arbitrario enviado por el cliente.
        String sql = "SELECT p.AD_Table_ID FROM AD_Tab c JOIN AD_Tab p "
                + "ON p.AD_Window_ID=c.AD_Window_ID AND p.IsActive='Y' "
                + "AND p.SeqNo=(SELECT MAX(p2.SeqNo) FROM AD_Tab p2 "
                + "WHERE p2.AD_Window_ID=c.AD_Window_ID AND p2.IsActive='Y' "
                + "AND p2.SeqNo<c.SeqNo AND p2.TabLevel=c.TabLevel-1) "
                + "WHERE c.AD_Tab_ID=? AND c.IsActive='Y'";
        int parentTableId;
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, tab.getAD_Tab_ID());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new AuthException("No se pudo determinar la pestaña padre");
                parentTableId = rs.getInt(1);
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error resolviendo pestaña padre: " + e.getMessage());
        }
        M_Table parentTable = M_Table.get(info.getCtx(), parentTableId);
        if (parentTable == null)
            throw new AuthException("Metadatos de la tabla padre no disponibles");
        GenericRepository.TableSpec parentSpec = genericRepository.resolveTable(info, parentTable.getTableName());
        String parentKey = parentSpec.getKeyColumn();
        String rawId = null;
        for (Map.Entry<String, String> entry : parentValues.entrySet()) {
            if (parentKey.equalsIgnoreCase(entry.getKey())) {
                rawId = entry.getValue();
                break;
            }
        }
        if (rawId == null || !rawId.matches("[0-9]{1,10}"))
            throw new AuthException("Falta el identificador de la entidad padre: " + parentKey);
        int parentId;
        try {
            parentId = Integer.parseInt(rawId);
        } catch (NumberFormatException e) {
            throw new AuthException("Identificador de entidad padre inválido");
        }
        if (!genericRepository.retrieveRecord(info, parentSpec.getTableName(), parentId, parentKey).isPresent())
            throw new AuthException("El registro padre no existe o no es accesible");
        // validateAncestorRelations ya bloqueó toda la cadena, incluido
        // el padre inmediato, en la misma transacción.
        String linkColumn = resolveParentLinkColumn(tab.getAD_Tab_ID(), parentTableId, parentKey);
        return new ParentLink(linkColumn, parentId);
    }

    /**
     * Respeta AD_Tab.AD_Column_ID cuando está configurado. En su ausencia
     * acepta únicamente una columna IsParent inequívoca que referencie la
     * tabla padre. Nunca deduce la relación solo por coincidencia de nombres.
     */
    String resolveParentLinkColumn(int tabId, int parentTableId, String parentKey)
            throws ModelException, AuthException {
        String sql = "SELECT t.AD_Column_ID, c.ColumnName FROM AD_Tab t "
                + "LEFT JOIN AD_Column c ON c.AD_Column_ID=t.AD_Column_ID "
                + "AND c.AD_Table_ID=t.AD_Table_ID AND c.IsActive='Y' "
                + "WHERE t.AD_Tab_ID=?";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, tabId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new AuthException("Pestaña no disponible");
                int explicitId = rs.getInt(1);
                if (explicitId > 0) {
                    String column = rs.getString(2);
                    if (column == null || !column.equalsIgnoreCase(parentKey))
                        throw new AuthException("El vínculo explícito de la pestaña no coincide con la clave del padre");
                    return column;
                }
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error resolviendo vínculo explícito: " + e.getMessage());
        }
        // Solo considerar columnas IsParent homónimas a la clave del padre.
        // Otras columnas IsParent pueden integrar la identidad del hijo.
        sql = "SELECT c.ColumnName FROM AD_Tab t "
                + "JOIN AD_Column c ON c.AD_Table_ID=t.AD_Table_ID "
                + "WHERE t.AD_Tab_ID=? AND c.IsActive='Y' AND c.IsParent='Y' AND UPPER(c.ColumnName)=UPPER(?)";
        String candidate = null;
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, tabId);
            ps.setString(2, parentKey);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (candidate != null)
                        throw new AuthException("La pestaña tiene múltiples columnas IsParent coincidentes con la clave del padre");
                    candidate = rs.getString(1);
                }
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error resolviendo vínculo IsParent: " + e.getMessage());
        }
        if (candidate != null && candidate.equalsIgnoreCase(parentKey))
            return candidate;
        throw new AuthException("No hay relación padre-hijo explícita y verificable en los metadatos");
    }

    private static final class ParentLink {
        final String key;
        final int id;
        ParentLink(String key, int id) {
            this.key = key;
            this.id = id;
        }
    }

    /**
     * Verificación explícita de la FK padre-hijo. Solo se admiten tablas
     * con columna directa homónima a la PK del padre; relaciones indirectas
     * requieren resolución específica y se deniegan por defecto.
     */
    private void verifyParentLink(UserInfo info, GenericRepository.TableSpec child,
            int recordId, ParentLink parent, String trxName) throws AuthException, ModelException {
        if (parent == null)
            return;
        M_Table childTable = M_Table.get(info.getCtx(), child.getTableName());
        if (childTable == null || childTable.getColumn(parent.key) == null)
            throw new AuthException("No se puede verificar la relación directa padre-hijo de esta pestaña");
        String sql = "SELECT 1 FROM " + child.getTableName()
                + " WHERE " + child.getKeyColumn() + "=? AND " + parent.key + "=?";
        try (PreparedStatement ps = DB.prepareStatement(sql, trxName)) {
            ps.setInt(1, recordId);
            ps.setInt(2, parent.id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new AuthException("El registro no pertenece al padre indicado");
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error verificando relación padre-hijo: " + e.getMessage());
        }
    }

    private WindowRecordQuery parentQuery(Map<String, String> values) {
        WindowRecordQuery query = new WindowRecordQuery();
        query.setParentValues(values);
        return query;
    }

    private void checkTabWritable(int tabId) throws ModelException, AuthException {
        String sql = "SELECT IsReadOnly FROM AD_Tab WHERE AD_Tab_ID=? AND IsActive='Y'";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, tabId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || "Y".equalsIgnoreCase(rs.getString(1)))
                    throw new AuthException("La pestaña no permite modificar registros");
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error verificando la pestaña: " + e.getMessage());
        }
    }

    /**
     * Bloquea la fila antes de comprobar su pertenencia contextual.
     * El bloqueo se conserva hasta el commit/rollback de la misma Trx.
     */
    private void lockRecordForWrite(GenericRepository.TableSpec spec, int recordId,
            String trxName) throws ModelException, AuthException {
        lockRecordForWrite(spec, new Object[]{recordId}, trxName);
    }

    private void lockRecordForWrite(GenericRepository.TableSpec spec, Object[] identity, String trxName)
            throws ModelException, AuthException {
        String sql = "SELECT 1 FROM " + spec.getTableName() + " WHERE "
                + getParameterizedKeyWhereClause(spec.getKeyColumns(), identity) + " FOR UPDATE";
        try (PreparedStatement ps = DB.prepareStatement(sql, trxName)) {
            for (int i = 0; i < identity.length; i++)
                ps.setObject(i + 1, identity[i]);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new AuthException("El registro no existe o no está disponible para modificar");
                if (rs.next())
                    throw new ModelException("La identidad no identifica un único registro");
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error bloqueando registro para escritura: " + e.getMessage());
        }
    }

    private GenericRepository.TableSpec contextualTable(UserInfo info, MTab tab,
            int windowNo, int recordId, String trxName) throws ModelException, NotFoundException, AuthException {
        GenericRepository.TableSpec spec = genericRepository.resolveTable(
                info, tab.getQueryDefinition().getTableName());
        return contextualTable(info, tab, windowNo, spec, new Object[]{recordId}, trxName);
    }

    private GenericRepository.TableSpec contextualTable(UserInfo info, MTab tab, int windowNo,
            GenericRepository.TableSpec spec, Object[] identity, String trxName) throws ModelException, AuthException {
        if (!spec.getTableName().equalsIgnoreCase(tab.getQueryDefinition().getTableName()))
            throw new AuthException("La identidad no corresponde a la tabla efectiva de la pestaña");
        SafeQueryFilter.Compiled filter = validateFilter(info, spec, null);
        String sql = "SELECT 1 FROM (" + buildBaseSelect(info, tab, windowNo, spec, filter)
                + ") contextual WHERE " + getParameterizedKeyWhereClause(spec.getKeyColumns(), identity);
        try (PreparedStatement ps = DB.prepareStatement(sql, trxName)) {
            for (int i = 0; i < identity.length; i++)
                ps.setObject(i + 1, identity[i]);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new AuthException("El registro no pertenece al contexto accesible de la pestaña");
                if (rs.next())
                    throw new ModelException("La identidad no identifica un único registro contextual");
            }
        } catch (java.sql.SQLException e) {
            throw new ModelException("Error verificando pertenencia a la pestaña: " + e.getMessage());
        }
        return spec;
    }

    /* =========================== Recuperación =========================== */

    private List<GenericRecord> retrieveRecords(UserInfo info, MTab tab, int windowNo, WindowRecordQuery query)
            throws ModelException, NotFoundException, AuthException {

        MTabQueryDefinition definition = tab.getQueryDefinition();
        GenericRepository.TableSpec table = genericRepository.resolveTableIdentity(info, definition.getTableName());

        SafeQueryFilter.Compiled filter = validateFilter(info, table, query != null ? query.getFilter() : null);
        String sql = buildBaseSelect(info, tab, windowNo, table, filter);

        /*
         * El sort explícito tiene prioridad. Si no viene, usamos
         * el OrderByClause efectivo de la pestaña.
         */
        String orderBy = validateSort(info, table, query != null ? query.getSort() : null);

        if (orderBy == null) {
            orderBy = MQueryPreparation.resolveContext(
                    info.getCtx(), windowNo, definition.getOrderByClause());
        }

        java.util.StringJoiner stableOrder = new java.util.StringJoiner(", ");
        if (orderBy != null && !orderBy.trim().isEmpty())
            stableOrder.add(orderBy);
        for (String key : table.getKeyColumns())
            stableOrder.add(table.getTableName() + "." + key);
        sql += " ORDER BY " + stableOrder;

        int limit = query != null && query.getLimit() != null ? query.getLimit() : DEFAULT_LIMIT;
        int page = query != null && query.getPage() != null ? query.getPage() : 1;

        if (limit <= 0) {
            limit = DEFAULT_LIMIT;
        }
        if (page <= 0) {
            page = 1;
        }

        long offset = (page - 1L) * limit;
        sql += " LIMIT " + limit + " OFFSET " + offset;

        String[] keys = table.getKeyColumns();
        List<Object[]> ids = new ArrayList<>();
        PreparedStatement statement = null;
        ResultSet result = null;

        try {
            statement = DB.prepareStatement(sql, null);
            filter.bind(statement, 1);
            result = statement.executeQuery();

            while (result.next()) {
                Object[] identity = new Object[keys.length];
                for (int i = 0; i < keys.length; i++)
                    identity[i] = result.getObject(i + 1);
                ids.add(identity);
            }
        } catch (Exception e) {
            throw new ModelException(
                    "Error consultando registros de AD_Tab_ID=" + tab.getAD_Tab_ID() + ": " + e.getMessage());
        } finally {
            DB.close(result, statement);
        }

        List<GenericRecord> records = new ArrayList<>();
        String fields = query != null ? query.getFields() : null;
        if (fields != null && table.hasLegacyNumericKey())
            fields = fields + "," + table.getKeyColumn();

        boolean includeBinarySizes = query != null && Boolean.TRUE.equals(query.isIncludeBinarySizes());
        for (Object[] id : ids) {
            if (table.hasLegacyNumericKey()) {
                loadRecordFromPO(info, table.getTableName(), table.getKeyColumn(), ((Number) id[0]).intValue(), null, fields, includeBinarySizes)
                        .ifPresent(values -> records.add(toGenericRecord(values)));
            } else {
                loadRecordFromPO(info, table.getTableName(), keys, id, null, fields, includeBinarySizes)
                        .ifPresent(values -> records.add(toGenericRecord(values)));
            }
        }

        return records;
    }


    /* =========================== Count =========================== */

    private int countRecords(UserInfo info, MTab tab, int windowNo, WindowRecordQuery query)
            throws ModelException, NotFoundException, AuthException {

        MTabQueryDefinition definition = tab.getQueryDefinition();
        GenericRepository.TableSpec table = genericRepository.resolveTableIdentity(info, definition.getTableName());

        /*
         * Mismo universo que retrieveRecords(), pero sin ORDER BY
         * ni paginación.
         */
        SafeQueryFilter.Compiled filter = validateFilter(info, table, query != null ? query.getFilter() : null);
        String innerSql = buildBaseSelect(info, tab, windowNo, table, filter);
        String sql = "SELECT COUNT(*) FROM (" + innerSql + ") tab_records";

        PreparedStatement statement = null;
        ResultSet result = null;

        try {
            statement = DB.prepareStatement(sql, null);
            filter.bind(statement, 1);
            result = statement.executeQuery();
            return result.next() ? result.getInt(1) : 0;
        } catch (Exception e) {
            throw new ModelException(
                    "Error contando registros de AD_Tab_ID=" + tab.getAD_Tab_ID() + ": " + e.getMessage());
        } finally {
            DB.close(result, statement);
        }
    }


    /* =========================== SELECT base =========================== */

    private String buildBaseSelect(UserInfo info, MTab tab, int windowNo,
                                   GenericRepository.TableSpec table, SafeQueryFilter.Compiled userFilter)
            throws ModelException, AuthException {

        MTabQueryDefinition definition = tab.getQueryDefinition();

        /*
         * El WhereClause viene de CORE y, en pestañas detail,
         * incluye además la relación con el registro padre.
         */
        String whereClause = tab.getContextualWhereClause();
        whereClause = MQueryPreparation.resolveContext(info.getCtx(), windowNo, whereClause);

        /*
         * El filtro HTTP es input externo y por eso sí se valida.
         */
        StringBuilder sql = new StringBuilder();
        java.util.StringJoiner projection = new java.util.StringJoiner(", ");
        for (String key : table.getKeyColumns())
            projection.add(table.getTableName() + "." + key);
        sql.append("SELECT ").append(projection).append(" FROM ").append(table.getTableName());

        boolean hasWhere = false;

        if (whereClause != null && !whereClause.trim().isEmpty()) {
            sql.append(" WHERE (").append(whereClause).append(")");
            hasWhere = true;
        }

        /*
         * El filtro del usuario siempre se agrega con AND:
         * puede reducir el universo de CORE, nunca ampliarlo.
         */
        if (!userFilter.values.isEmpty() || !"1=1".equals(userFilter.sql)) {
            sql.append(hasWhere ? " AND (" : " WHERE (").append(userFilter.sql).append(")");
        }

        if (!table.hasLegacyNumericKey()) {
            if (!info.hasRole())
                throw new AuthException("Se requiere un rol para recuperar identidades no convencionales");
            sql.append(hasWhere || !userFilter.values.isEmpty() || !"1=1".equals(userFilter.sql)
                    ? " AND (" : " WHERE (").append(filterByRole(info, table.getTableName())).append(")");
        }
        return MQueryPreparation.applyReadAccess(
                info.getCtx(), sql.toString(), definition.getTableName());
    }


    /* =========================== Filtro HTTP =========================== */

    private SafeQueryFilter.Compiled validateFilter(UserInfo info, GenericRepository.TableSpec tableSpec, String filter)
            throws ModelException {
        Map<String, String> columns = new HashMap<>();
        M_Table table = M_Table.get(info.getCtx(), tableSpec.getTableName());
        for (M_Column column : table.getColumns(false))
            columns.put(column.getColumnName().toLowerCase(Locale.ROOT), column.getColumnName());
        return SafeQueryFilter.compile(filter, columns);
    }

    /* =========================== Sort HTTP =========================== */

    private String validateSort(UserInfo info, GenericRepository.TableSpec tableSpec, String sort)
            throws ModelException {

        if (sort == null || sort.trim().isEmpty()) {
            return null;
        }

        Matcher matcher = SORT_PATTERN.matcher(sort.trim());

        if (!matcher.matches()) {
            throw new ModelException("Orden no valido: " + sort);
        }

        Set<String> columns = getTableColumns(info, tableSpec.getTableName());
        String column = matcher.group(1);

        if (!columns.contains(column.toLowerCase())) {
            throw new ModelException("Columna no valida para ordenar: " + column);
        }

        String direction = matcher.group(2);
        return column + (direction != null ? " " + direction.toUpperCase() : "");
    }


    /* =========================== Metadata =========================== */

    private Set<String> getTableColumns(UserInfo info, String tableName) {

        M_Table table = M_Table.get(info.getCtx(), tableName);
        Set<String> columns = new HashSet<>();

        for (M_Column column : table.getColumns(false)) {
            columns.add(column.getColumnName().toLowerCase());
        }

        return columns;
    }


    /* =========================== GenericRecord =========================== */

    private GenericRecord toGenericRecord(Map<String, Object> values) {
        GenericRecord record = new GenericRecord();
        record.putAll(values);
        return record;
    }


    /* =========================== MWindow / MTab =========================== */

    private <T> T withTab(UserInfo info, int adTabId, WindowRecordQuery query, TabOperation<T> operation)
            throws ModelException, NotFoundException, AuthException {
        return withWindowTab(info, adTabId, query, (window, tab, windowNo) -> operation.perform(tab, windowNo));
    }

    private <T> T withWindowTab(UserInfo info, int adTabId, WindowRecordQuery query, WindowTabOperation<T> operation)
            throws ModelException, NotFoundException, AuthException {

        if (info == null) {
            throw new AuthException("Usuario no autenticado");
        }

        if (!info.hasRole()) {
            throw new AuthException("El token no contiene AD_Role_ID");
        }

        int adWindowId = findWindowId(adTabId);
        int windowNo = NEXT_WINDOW_NO.incrementAndGet();

        MWindowVO vo = MWindowVO.create(info.getCtx(), windowNo, adWindowId);

        if (vo == null) {
            throw new SecurityException("El rol no tiene acceso a AD_Window_ID=" + adWindowId);
        }

        MWindow window = new MWindow(vo);

        try {
            /*
             * MTab.getParentTabNo() resuelve la jerarquía leyendo
             * CTX_TabLevel del contexto por número de pestaña. Los
             * clientes clásicos cargan explícitamente ese contexto al
             * inicializar cada tab; el endpoint REST construía MWindow
             * pero no reproducía ese paso. En tabs de nivel > 1 eso
             * podía dejar getParentTabNo() recorriendo tabNo hacia
             * valores negativos indefinidamente.
             */
            initializeTabLevelContext(info, windowNo, window);

            MTab tab = findTab(window, adTabId);

            applyParentContext(
                    info,
                    windowNo,
                    query != null ? query.getParentValues() : null);

            return operation.perform(window, tab, windowNo);
        } finally {
            window.dispose();
            Env.clearWinContext(info.getCtx(), windowNo);
        }
    }

    private void initializeTabLevelContext(UserInfo info, int windowNo, MWindow window) {

        for (int tabNo = 0; tabNo < window.getTabCount(); tabNo++) {
            MTab tab = window.getTab(tabNo);

            Env.setContext(
                    info.getCtx(),
                    windowNo,
                    tabNo,
                    MTab.CTX_TabLevel,
                    Integer.toString(tab.getTabLevel())
            );
        }
    }


    private void applyParentContext(UserInfo info, int windowNo, Map<String, String> parentValues) {

        if (parentValues == null) {
            return;
        }

        for (Map.Entry<String, String> entry : parentValues.entrySet()) {
            if (entry.getKey() == null || entry.getKey().trim().isEmpty()) {
                continue;
            }

            Env.setContext(info.getCtx(), windowNo, entry.getKey(), entry.getValue());
        }
    }


    /* =========================== AD_Tab / AD_Window =========================== */

    private int findWindowId(int adTabId) throws NotFoundException, ModelException {

        String sql = "SELECT AD_Window_ID FROM AD_Tab WHERE AD_Tab_ID=? AND IsActive='Y'";

        PreparedStatement statement = null;
        ResultSet result = null;

        try {
            statement = DB.prepareStatement(sql, null);
            statement.setInt(1, adTabId);
            result = statement.executeQuery();

            if (!result.next()) {
                throw new NotFoundException("No existe AD_Tab_ID=" + adTabId);
            }

            return result.getInt(1);
        } catch (NotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ModelException("Error recuperando AD_Tab_ID=" + adTabId + ": " + e.getMessage());
        } finally {
            DB.close(result, statement);
        }
    }

    private MTab findTab(MWindow window, int adTabId) {

        for (int i = 0; i < window.getTabCount(); i++) {
            MTab tab = window.getTab(i);

            if (tab.getAD_Tab_ID() == adTabId) {
                return tab;
            }
        }

        throw new SecurityException("El rol no tiene acceso a AD_Tab_ID=" + adTabId);
    }


    /* =========================== Callback interno =========================== */

    @FunctionalInterface
    private interface WindowTabOperation<T> {
        T perform(MWindow window, MTab tab, int windowNo)
                throws ModelException, NotFoundException, AuthException;
    }

    @FunctionalInterface
    private interface TabOperation<T> {
        T perform(MTab tab, int windowNo)
                throws ModelException, NotFoundException, AuthException;
    }
}
