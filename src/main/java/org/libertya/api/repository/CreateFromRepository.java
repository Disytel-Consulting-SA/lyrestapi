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
import org.openXpertya.grid.CreateFromModel.InvoiceLine;
import org.openXpertya.grid.CreateFromModel.OrderLine;
import org.openXpertya.grid.CreateFromShipmentModel;
import org.openXpertya.model.MBPartner;
import org.openXpertya.model.MOrder;
import org.openXpertya.model.MInOut;
import org.openXpertya.model.MRole;
import org.openXpertya.util.DB;
import org.openXpertya.util.Env;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Crear Desde: consulta de documentos y líneas elegibles de remitos, sin escritura. */
@Repository
@Slf4j
@RequiredArgsConstructor
public class CreateFromRepository {
    private final WindowSchemaRepository schemas;
    private final WindowRecordRepository records;
    private final GenericRepository genericRepository;

    public Map<String, Object> retrieve(UserInfo info, int tabId, int recordId,
            String source, String search, int limit, int page)
            throws AuthException, ModelException, NotFoundException {
        if (limit < 1 || limit > 100 || page < 1)
            throw new ModelException("Paginación inválida");
        MInOut target = requireTarget(info, tabId, recordId);
        boolean allowOrder = isOrderAllowed(target);

        List<Map<String, Object>> types = new ArrayList<>();
        if (allowOrder) types.add(option("order", "Pedido"));
        types.add(option("invoice-order", "Pedido de factura"));
        types.add(option("invoice", "Factura"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sales_transaction", target.isSOTrx());
        result.put("bpartner_id", target.getC_BPartner_ID());
        result.put("warehouse_id", target.getM_Warehouse_ID());
        result.put("source_types", types);
        List<Map<String, Object>> documents = new ArrayList<>();
        if (source != null && !source.isEmpty()) {
            documents = retrieveDocuments(info, target, source, search, limit, page);
        }
        result.put("documents", documents);
        return result;
    }

    private MInOut requireTarget(UserInfo info, int tabId, int recordId)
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
                || !"M_InOut".equalsIgnoreCase(tab.getTablename()))
            throw new ModelException("Crear Desde aún no está disponible para esta pestaña");
        if (tab.getFields() == null || tab.getFields().stream().noneMatch(field ->
                Boolean.TRUE.equals(field.isIsdisplayed()) && !Boolean.TRUE.equals(field.isIsreadonly())
                        && field.getReference() != null && "create-from".equals(field.getReference().getButtonType())))
            throw new AuthException("La pestaña no dispone del botón Crear Desde");
        records.validateTabWrite(info, tabId, false);
        if (records.retrieveTabRecords(info, tabId, new WindowRecordQuery()
                .filter("M_InOut_ID=" + recordId).limit(1).page(1)).isEmpty())
            throw new NotFoundException("Remito no disponible en la pestaña");

        MInOut target = new MInOut(info.getCtx(), recordId, null);
        if (target.getID() != recordId) throw new NotFoundException("Remito no disponible");
        ClientOrgAuth.validateWrite(info, target, true);
        if (target.isProcessed()) throw new ModelException("El remito ya está procesado");
        if (target.getC_BPartner_ID() <= 0)
            throw new ModelException("El remito debe tener una entidad comercial");

        return target;
    }

    private boolean isOrderAllowed(MInOut target) {
        // Igual que VCreateFromShipment: la regla de entrega del cliente solo
        // oculta pedidos directos para un movimiento de salida de ventas.
        boolean allowOrder = true;
        if (target.isSOTrx() && target.getMovementType() != null
                && target.getMovementType().endsWith("-")) {
            MBPartner partner = new MBPartner(target.getCtx(), target.getC_BPartner_ID(), null);
            String deliveryRule = partner.getDeliveryRule();
            allowOrder = !MBPartner.DELIVERYRULE_AfterInvoicing.equals(deliveryRule)
                    && !MBPartner.DELIVERYRULE_Force_AfterInvoicing.equals(deliveryRule);
        }

        return allowOrder;
    }

    private List<Map<String, Object>> retrieveDocuments(UserInfo info, MInOut target,
            String source, String search, int limit, int page) throws AuthException, ModelException {
        SourceSpec spec = sourceSpec(info, target, source);
        String table = spec.table;
        String dateColumn = spec.dateColumn;
        String sql = "SELECT " + table + "_ID, DocumentNo, " + dateColumn + ", GrandTotal FROM " + table
                + spec.where;
        boolean searching = search != null && !search.trim().isEmpty();
        if (searching) sql += " AND DocumentNo ILIKE ?";
        sql += " ORDER BY " + dateColumn + " DESC, " + table + "_ID DESC LIMIT ? OFFSET ?";
        List<Map<String, Object>> documents = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            int index = 1;
            ps.setInt(index++, target.getAD_Client_ID());
            ps.setInt(index++, target.getC_BPartner_ID());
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

    private static final class SourceSpec {
        final String table;
        final String dateColumn;
        final String where;

        SourceSpec(String table, String dateColumn, String where) {
            this.table = table;
            this.dateColumn = dateColumn;
            this.where = where;
        }
    }

    private SourceSpec sourceSpec(UserInfo info, MInOut target, String source)
            throws AuthException, ModelException {
        if (source == null) throw new ModelException("Tipo de documento origen requerido");
        if ("order".equals(source) && !isOrderAllowed(target))
            throw new ModelException("La regla de entrega exige una factura");
        String table;
        String dateColumn;
        String filter;
        switch (source) {
            case "order":
                table = "C_Order";
                dateColumn = "DateOrdered";
                filter = MInOut.getOrderFilter(target);
                break;
            case "invoice":
                table = "C_Invoice";
                dateColumn = "DateInvoiced";
                filter = MInOut.getInvoiceFilter(target);
                break;
            case "invoice-order":
                table = "C_Invoice";
                dateColumn = "DateInvoiced";
                filter = MInOut.getInvoiceOrderFilter(target)
                        + " AND C_Invoice.C_Order_ID IN (SELECT C_Order_ID FROM C_Order WHERE "
                        + genericRepository.filterByRole(info, "C_Order") + ")";
                break;
            default:
                throw new ModelException("Tipo de documento origen no soportado");
        }

        // Reutilizado por el listado y la validación de una identidad concreta.
        return new SourceSpec(table, dateColumn, " WHERE AD_Client_ID=? AND C_BPartner_ID=? AND IsActive='Y'"
                + " AND (" + filter + ") AND (" + genericRepository.filterByRole(info, table) + ")");
    }

    public List<Map<String, Object>> retrieveLines(UserInfo info, int tabId, int recordId,
            String source, int sourceId) throws AuthException, ModelException, NotFoundException {
        if (sourceId <= 0) throw new ModelException("Identidad de origen inválida");
        MInOut target = requireTarget(info, tabId, recordId);
        SourceSpec spec = sourceSpec(info, target, source);
        boolean invoiceOrder = "invoice-order".equals(source);
        boolean order = invoiceOrder || "order".equals(source);
        // El ID recibido siempre se verifica contra los mismos filtros del listado.
        int documentId = requireSource(target, spec, sourceId, invoiceOrder);
        try (ScopedCoreContext.Scope scope = ScopedCoreContext.open(info.getCtx())) {
            MOrder orderDocument = order ? new MOrder(info.getCtx(), documentId, null) : null;
            if (order && (orderDocument.getID() != documentId
                    || orderDocument.getAD_Client_ID() != target.getAD_Client_ID()
                    || !orderDocument.isActive()))
                throw new NotFoundException("Pedido origen no disponible");
            if (order) ClientOrgAuth.validate(info, orderDocument);
            Set<Integer> allowed = allowedLineIds(info, target, order, documentId);
            CreateFromShipmentModel model = new CreateFromShipmentModel();
            String query = order
                    ? model.loadOrderQuery(model.getRemainingQtySQLLine(target, false,
                            Env.isAllowDeliveryReturn(info.getCtx()))).toString()
                    : model.loadInvoiceQuery().toString();
            List<Map<String, Object>> lines = new ArrayList<>();
            try (PreparedStatement ps = DB.prepareStatement(query, null)) {
                ps.setInt(1, documentId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int id = rs.getInt(order ? "C_OrderLine_ID" : "C_InvoiceLine_ID");
                        if (!allowed.contains(id)) continue;
                        DocumentLine line;
                        if (order) {
                            OrderLine ol = new OrderLine();
                            model.loadOrderLine(orderDocument, ol, rs);
                            if (!model.beforeAddOrderLine(ol, target, target.isSOTrx())) continue;
                            line = ol;
                        } else {
                            InvoiceLine il = new InvoiceLine();
                            model.loadInvoiceLine(il, rs);
                            line = il;
                        }
                        // Misma condición de VCreateFrom y VCreateFromShipment.
                        if (line.remainingQty.compareTo(BigDecimal.ZERO) > 0 || "E".equals(line.productType))
                            lines.add(lineEntry(id, line));
                    }
                }
            } catch (Exception e) {
                log.warn("No se pudieron recuperar las líneas origen de Crear Desde", e);
                throw new ModelException("No se pudieron recuperar las líneas origen");
            }
            return lines;
        }
    }

    private int requireSource(MInOut target, SourceSpec spec, int sourceId, boolean invoiceOrder)
            throws ModelException, NotFoundException {
        String sql = "SELECT " + (invoiceOrder ? "C_Order_ID" : spec.table + "_ID")
                + " FROM " + spec.table + spec.where + " AND " + spec.table + "_ID=?";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, target.getAD_Client_ID());
            ps.setInt(2, target.getC_BPartner_ID());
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

    private Set<Integer> allowedLineIds(UserInfo info, MInOut target, boolean order, int documentId)
            throws AuthException, ModelException {
        String table = order ? "C_OrderLine" : "C_InvoiceLine";
        String parent = order ? "C_Order_ID" : "C_Invoice_ID";
        String sql = "SELECT " + table + "_ID FROM " + table + " WHERE " + parent
                + "=? AND AD_Client_ID=? AND IsActive='Y' AND (" + genericRepository.filterByRole(info, table) + ")";
        Set<Integer> ids = new HashSet<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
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

    private static Map<String, Object> lineEntry(int id, DocumentLine line) {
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

    private static Map<String, Object> option(String value, String name) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("value", value);
        entry.put("name", name);
        return entry;
    }
}
