package org.libertya.api.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.libertya.api.common.UserInfo;
import org.libertya.api.common.ScopedCoreContext;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.security.ClientOrgAuth;
import org.libertya.api.stub.model.WindowRecordQuery;
import org.libertya.api.stub.model.WindowSchema;
import org.libertya.api.stub.model.WindowSchemaTab;
import org.openXpertya.grid.CreateFromModel.DocumentLine;
import org.openXpertya.grid.CreateFromModel.CreateFromSaveException;
import org.openXpertya.model.MInOut;
import org.openXpertya.model.MInvoice;
import org.openXpertya.model.MOrder;
import org.openXpertya.model.MRole;
import org.openXpertya.model.PO;
import org.openXpertya.util.DB;
import org.openXpertya.util.Trx;
import org.openXpertya.util.Msg;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Operaciones comunes de Crear Desde; las reglas funcionales permanecen en cada modelo CORE. */
@Slf4j
@RequiredArgsConstructor
abstract class CreateFromSupport {
    protected final WindowSchemaRepository schemas;
    protected final WindowRecordRepository records;
    protected final GenericRepository genericRepository;

    protected PO requireTarget(UserInfo info, int tabId, int recordId)
            throws AuthException, ModelException, NotFoundException {
        if (info == null || !info.hasRole())
            throw new AuthException("Se requiere un rol");
        if (recordId <= 0)
            throw new ModelException("Identidad inválida");
        int windowId = DB.getSQLValue(null, "SELECT AD_Window_ID FROM AD_Tab WHERE AD_Tab_ID=? AND IsActive='Y'", tabId);
        if (windowId <= 0) throw new NotFoundException("Pestaña no disponible");
        MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
        if (role == null || !Boolean.TRUE.equals(role.getWindowAccess(windowId)))
            throw new AuthException("Acceso de escritura no autorizado a la ventana");
        WindowSchema schema = schemas.retrieve(info, windowId, null);
        WindowSchemaTab tab = schema == null || schema.getTabs() == null ? null : schema.getTabs().stream()
                .filter(t -> Integer.valueOf(tabId).equals(t.getAdTabId())).findFirst().orElse(null);
        if (tab == null || !Integer.valueOf(0).equals(tab.getTablevel())
                || (!"M_InOut".equalsIgnoreCase(tab.getTablename())
                    && !"C_Invoice".equalsIgnoreCase(tab.getTablename())))
            throw new ModelException("Crear Desde aún no está disponible para esta pestaña");
        if (tab.getFields() == null || tab.getFields().stream().noneMatch(field ->
                Boolean.TRUE.equals(field.isIsdisplayed()) && !Boolean.TRUE.equals(field.isIsreadonly())
                        && field.getReference() != null && "create-from".equals(field.getReference().getButtonType())))
            throw new AuthException("La pestaña no dispone del botón Crear Desde");
        records.validateTabWrite(info, tabId, false);
        String table = "M_InOut".equalsIgnoreCase(tab.getTablename()) ? "M_InOut" : "C_Invoice";
        if (records.retrieveTabRecords(info, tabId, new WindowRecordQuery()
                .filter(table + "_ID=" + recordId).limit(1).page(1)).isEmpty())
            throw new NotFoundException("Documento no disponible en la pestaña");

        PO target = "M_InOut".equals(table) ? new MInOut(info.getCtx(), recordId, null)
                : new MInvoice(info.getCtx(), recordId, null);
        validateTarget(info, target, recordId);
        return target;
    }

    protected void validateTarget(UserInfo info, PO target, int recordId)
            throws AuthException, ModelException, NotFoundException {
        if (target.getID() != recordId) throw new NotFoundException("Documento no disponible");
        ClientOrgAuth.validateWrite(info, target, true);
        if (!target.isActive()) throw new ModelException("El documento está inactivo");
        boolean processed = target instanceof MInOut ? ((MInOut) target).isProcessed()
                : ((MInvoice) target).isProcessed();
        if (processed) throw new ModelException("El documento ya está procesado");
        if (partnerId(target) <= 0) throw new ModelException("El documento debe tener una entidad comercial");
    }

    protected static int partnerId(PO target) {
        return target instanceof MInOut ? ((MInOut) target).getC_BPartner_ID()
                : ((MInvoice) target).getC_BPartner_ID();
    }

    protected List<Map<String, Object>> retrieveDocuments(PO target, SourceSpec spec,
            String search, int limit, int page) throws ModelException {
        String table = spec.table;
        String dateColumn = spec.dateColumn;
        String sql = "SELECT " + table + "_ID, DocumentNo, " + dateColumn + ("M_InOut".equals(table) ? ", CAST(NULL AS NUMERIC) FROM " : ", GrandTotal FROM ") + table
                + spec.where;
        boolean searching = search != null && !search.trim().isEmpty();
        if (searching) sql += " AND DocumentNo ILIKE ?";
        sql += " ORDER BY " + dateColumn + " DESC, " + table + "_ID DESC LIMIT ? OFFSET ?";
        List<Map<String, Object>> documents = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            int index = 1;
            ps.setInt(index++, target.getAD_Client_ID());
            ps.setInt(index++, partnerId(target));
            if (searching) ps.setString(index++, "%" + search.trim() + "%");
            ps.setInt(index++, limit);
            ps.setLong(index, ((long) page - 1) * limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> document = new LinkedHashMap<>();
                    document.put("id", rs.getInt(1));
                    document.put("document_no", rs.getString(2));
                    document.put("date", rs.getString(3));
                    document.put("total", rs.getBigDecimal(4));
                    documents.add(document);
                }
            }
        } catch (SQLException e) {
            throw new ModelException("No se pudieron recuperar los documentos origen");
        }
        return documents;
    }

    protected static final class SourceSpec {
        final String table;
        final String dateColumn;
        final String where;

        SourceSpec(String table, String dateColumn, String where) {
            this.table = table;
            this.dateColumn = dateColumn;
            this.where = where;
        }
    }

    protected SourceSpec sourceSpec(UserInfo info, String table, String dateColumn, String filter)
            throws AuthException {
        return new SourceSpec(table, dateColumn, " WHERE AD_Client_ID=? AND C_BPartner_ID=? AND IsActive='Y'"
                + " AND (" + filter + ") AND (" + genericRepository.filterByRole(info, table) + ")");
    }

    protected static boolean isOrderSource(String source) {
        return "order".equals(source) || "invoice-order".equals(source);
    }

    protected MOrder loadOrder(UserInfo info, PO target, int documentId)
            throws AuthException, NotFoundException {
        MOrder order = new MOrder(info.getCtx(), documentId, target.get_TrxName());
        if (order.getID() != documentId || order.getAD_Client_ID() != target.getAD_Client_ID()
                || !order.isActive())
            throw new NotFoundException("Pedido origen no disponible");
        ClientOrgAuth.validate(info, order);
        return order;
    }

    protected int requireSource(PO target, SourceSpec spec, int sourceId, boolean invoiceOrder)
            throws ModelException, NotFoundException {
        String sql = "SELECT " + (invoiceOrder ? "C_Order_ID" : spec.table + "_ID")
                + " FROM " + spec.table + spec.where + " AND " + spec.table + "_ID=?";
        try (PreparedStatement ps = DB.prepareStatement(sql, target.get_TrxName())) {
            ps.setInt(1, target.getAD_Client_ID());
            ps.setInt(2, partnerId(target));
            ps.setInt(3, sourceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    if (id > 0) return id;
                }
            }
        } catch (SQLException e) {
            log.warn("No se pudo verificar el documento origen de Crear Desde", e);
            throw new ModelException("No se pudo verificar el documento origen");
        }
        throw new NotFoundException("Documento origen no disponible");
    }

    protected Set<Integer> allowedLineIds(UserInfo info, PO target, String table, String parent, int documentId)
            throws AuthException, ModelException {
        String sql = "SELECT " + table + "_ID FROM " + table + " WHERE " + parent
                + "=? AND AD_Client_ID=? AND IsActive='Y' AND (" + genericRepository.filterByRole(info, table) + ")";
        Set<Integer> ids = new HashSet<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, target.get_TrxName())) {
            ps.setInt(1, documentId);
            ps.setInt(2, target.getAD_Client_ID());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            log.warn("No se pudo verificar el acceso a las líneas origen de Crear Desde", e);
            throw new ModelException("No se pudo verificar el acceso a las líneas origen");
        }
        return ids;
    }

    @FunctionalInterface
    protected interface TransactionWork {
        Map<String, Object> run(String trxName) throws AuthException, ModelException, NotFoundException, CreateFromSaveException;
    }

    protected Map<String, Object> inTransaction(UserInfo info, TransactionWork work)
            throws AuthException, ModelException, NotFoundException {
        Trx trx = Trx.createTrx(Trx.createTrxName("RESTCreateFrom"));
        boolean committed = false;
        try (ScopedCoreContext.Scope scope = ScopedCoreContext.open(info.getCtx())) {
            Map<String, Object> result = work.run(trx.getTrxName());
            if (!trx.commit()) throw new ModelException("No se pudo confirmar Crear Desde");
            committed = true;
            return result;
        } catch (CreateFromSaveException e) {
            log.warn("CORE rechazó Crear Desde", e);
            throw new ModelException(e.getMessage() == null ? "CORE rechazó Crear Desde"
                    : Msg.parseTranslation(info.getCtx(), e.getMessage()));
        } catch (RuntimeException e) {
            if (e instanceof SecurityException) throw e;
            log.warn("Error inesperado durante Crear Desde", e);
            throw new ModelException("No se pudo incorporar la selección al documento");
        } finally {
            try {
                if (!committed) trx.rollback();
            } finally {
                trx.close(false);
            }
        }
    }

    protected static Map<String, Object> createdResult(Set<Integer> inserted) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("created_count", inserted.size());
        result.put("line_ids", new ArrayList<>(new TreeSet<>(inserted)));
        return result;
    }

    static Set<Integer> validateSelection(List<Integer> ids) throws ModelException {
        if (ids == null || ids.isEmpty())
            throw new ModelException("Debe seleccionar al menos una línea");
        Set<Integer> result = new HashSet<>();
        for (Integer id : ids) {
            if (id == null || id <= 0 || !result.add(id))
                throw new ModelException("La selección contiene identidades inválidas o repetidas");
        }
        return result;
    }

    protected void lockRecord(String table, int id, String trxName)
            throws NotFoundException, ModelException {
        // table siempre proviene de constantes internas o del SourceSpec.
        String sql = "SELECT " + table + "_ID FROM " + table + " WHERE " + table + "_ID=? FOR UPDATE";
        try (PreparedStatement ps = DB.prepareStatement(sql, trxName)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new NotFoundException("Registro no disponible");
            }
        } catch (SQLException e) {
            log.warn("No se pudo bloquear un registro de Crear Desde", e);
            throw new ModelException("No se pudo reservar el registro para Crear Desde");
        }
    }

    protected Set<Integer> targetLineIds(PO target, String lineTable) throws ModelException {
        Set<Integer> ids = new HashSet<>();
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT " + lineTable + "_ID FROM " + lineTable + " WHERE " + target.get_TableName() + "_ID=?", target.get_TrxName())) {
            ps.setInt(1, target.getID());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            log.warn("No se pudieron verificar las líneas del documento", e);
            throw new ModelException("No se pudieron verificar las líneas del documento");
        }
        return ids;
    }

    protected static Map<String, Object> lineEntry(int id, DocumentLine line) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("line_no", line.lineNo);
        result.put("item_code", line.itemCode);
        result.put("product_name", line.productName);
        result.put("description", line.description);
        result.put("instance_name", line.instanceName);
        result.put("uom", line.uomName);
        result.put("quantity", line.lineQty);
        result.put("remaining_quantity", line.remainingQty);
        return result;
    }

    protected static Map<String, Object> option(String value, String name) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("value", value);
        entry.put("name", name);
        return entry;
    }
}
