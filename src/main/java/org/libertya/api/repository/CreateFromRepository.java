package org.libertya.api.repository;

import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.security.ClientOrgAuth;
import org.libertya.api.stub.model.WindowRecordQuery;
import org.libertya.api.stub.model.WindowSchema;
import org.libertya.api.stub.model.WindowSchemaTab;
import org.openXpertya.model.MBPartner;
import org.openXpertya.model.MInOut;
import org.openXpertya.model.MRole;
import org.openXpertya.util.DB;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Primera etapa de Crear Desde: consulta de orígenes elegibles de remitos, sin escritura. */
@Repository
@RequiredArgsConstructor
public class CreateFromRepository {
    private final WindowSchemaRepository schemas;
    private final WindowRecordRepository records;
    private final GenericRepository genericRepository;

    public Map<String, Object> retrieve(UserInfo info, int tabId, int recordId,
            String source, String search, int limit, int page)
            throws AuthException, ModelException, NotFoundException {
        if (info == null || !info.hasRole())
            throw new AuthException("Se requiere un rol");
        if (recordId <= 0 || limit < 1 || limit > 100 || page < 1)
            throw new ModelException("Identidad o paginación inválida");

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

        // Igual que VCreateFromShipment: la regla de entrega del cliente solo
        // oculta pedidos directos para un movimiento de salida de ventas.
        boolean allowOrder = true;
        if (target.isSOTrx() && target.getMovementType() != null
                && target.getMovementType().endsWith("-")) {
            MBPartner partner = new MBPartner(info.getCtx(), target.getC_BPartner_ID(), null);
            String deliveryRule = partner.getDeliveryRule();
            allowOrder = !MBPartner.DELIVERYRULE_AfterInvoicing.equals(deliveryRule)
                    && !MBPartner.DELIVERYRULE_Force_AfterInvoicing.equals(deliveryRule);
        }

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
            if ("order".equals(source) && !allowOrder)
                throw new ModelException("La regla de entrega exige una factura");
            documents = retrieveDocuments(info, target, source, search, limit, page);
        }
        result.put("documents", documents);
        return result;
    }

    private List<Map<String, Object>> retrieveDocuments(UserInfo info, MInOut target,
            String source, String search, int limit, int page) throws AuthException, ModelException {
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

        // Los filtros funcionales los aporta CORE. El filtro de acceso es el
        // mismo utilizado para los listados CRUD de la API. Nunca se acepta SQL
        // procedente del cliente. En esta etapa se conserva el socio de cabecera.
        String sql = "SELECT " + table + "_ID, DocumentNo, " + dateColumn + ", GrandTotal FROM " + table
                + " WHERE AD_Client_ID=? AND C_BPartner_ID=? AND IsActive='Y'"
                + " AND (" + filter + ") AND (" + genericRepository.filterByRole(info, table) + ")";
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

    private static Map<String, Object> option(String value, String name) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("value", value);
        entry.put("name", name);
        return entry;
    }
}
