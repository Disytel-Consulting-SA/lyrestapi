package org.libertya.api.repository;

import lombok.extern.slf4j.Slf4j;
import org.libertya.api.common.ScopedCoreContext;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.security.ClientOrgAuth;
import org.openXpertya.grid.CreateFromInvoiceModel;
import org.openXpertya.grid.CreateFromModel.DocumentLine;
import org.openXpertya.grid.CreateFromModel.InOutLine;
import org.openXpertya.grid.CreateFromModel.OrderLine;
import org.openXpertya.model.MDocType;
import org.openXpertya.model.MInOut;
import org.openXpertya.model.MInOutLine;
import org.openXpertya.model.MInvoice;
import org.openXpertya.model.MInvoiceLine;
import org.openXpertya.model.MOrder;
import org.openXpertya.model.MOrderLine;
import org.openXpertya.util.DB;
import org.openXpertya.util.Env;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Modalidad de facturas de compra/venta de Crear Desde. */
@Repository
@Slf4j
public class CreateFromInvoiceRepository extends CreateFromSupport {
    public CreateFromInvoiceRepository(WindowSchemaRepository schemas, WindowRecordRepository records,
            GenericRepository genericRepository) {
        super(schemas, records, genericRepository);
    }

    // Las notas de crédito tienen reglas adicionales en VCreateFromInvoice.
    // En esta etapa se habilitan únicamente documentos base de facturas.
    private MDocType invoiceDocType(MInvoice target) throws ModelException {
        MDocType docType = new MDocType(target.getCtx(), target.getC_DocTypeTarget_ID(), target.get_TrxName());
        if (docType.getID() <= 0 || !docType.isActive()
                || !(MDocType.DOCBASETYPE_ARInvoice.equals(docType.getDocBaseType())
                    || MDocType.DOCBASETYPE_APInvoice.equals(docType.getDocBaseType())))
            throw new ModelException("Crear Desde aún no está disponible para este tipo de factura");
        return docType;
    }

    Map<String, Object> retrieve(UserInfo info, MInvoice target, String source, String search,
            int limit, int page, Integer sourceId) throws AuthException, ModelException, NotFoundException {
        invoiceDocType(target);
        try (ScopedCoreContext.Scope scope = ScopedCoreContext.open(info.getCtx())) {
            CreateFromInvoiceModel model = new CreateFromInvoiceModel();
            List<Map<String, Object>> types = new ArrayList<>();
            types.add(option("order", "Pedido"));
            types.add(option("invoice-order", "Pedido de factura"));
            types.add(option("shipment", "Entrega / Recibo"));
            List<Map<String, Object>> documents = new ArrayList<>();
            if (source != null && !source.isEmpty()) {
                SourceSpec spec = sourceSpec(info, target, source, model);
                documents = retrieveDocuments(target, spec, search, limit, page);
                if (sourceId != null) {
                    if (sourceId <= 0) throw new ModelException("Identidad de origen inválida");
                    requireSource(target, spec, sourceId, "invoice-order".equals(source));
                }
            } else if (sourceId != null) {
                throw new ModelException("Tipo de documento origen requerido");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("sales_transaction", target.isSOTrx());
            result.put("bpartner_id", target.getC_BPartner_ID());
            result.put("warehouse_id", 0); // La factura no requiere almacén ni ubicación.
            result.put("source_types", types);
            result.put("documents", documents);
            result.put("locator_required", false);
            result.put("locators", Collections.emptyList());
            result.put("default_locator_id", null);
            return result;
        }
    }

    private SourceSpec sourceSpec(UserInfo info, MInvoice target, String source, CreateFromInvoiceModel model)
            throws AuthException, ModelException {
        if (source == null) throw new ModelException("Tipo de documento origen requerido");
        String sales = target.isSOTrx() ? "Y" : "N";
        String orderFilter = model.getOrderFilter(true, sales);
        switch (source) {
            case "order":
                return sourceSpec(info, "C_Order", "DateOrdered", orderFilter);
            case "invoice-order":
                return sourceSpec(info, "C_Invoice", "DateInvoiced",
                        CreateFromInvoiceModel.getInvoiceOrderFilter(sales, orderFilter)
                        + " AND C_Invoice.C_Invoice_ID<>" + target.getID()
                        + " AND C_Invoice.C_Order_ID IN (SELECT C_Order_ID FROM C_Order WHERE "
                        + genericRepository.filterByRole(info, "C_Order") + ")");
            case "shipment":
                return sourceSpec(info, "M_InOut", "MovementDate",
                        CreateFromInvoiceModel.getShipmentFilter(sales, orderFilter));
            default:
                throw new ModelException("Tipo de documento origen no soportado");
        }
    }

    List<Map<String, Object>> retrieveLines(UserInfo info, MInvoice target, String source, int sourceId)
            throws AuthException, ModelException, NotFoundException {
        invoiceDocType(target);
        try (ScopedCoreContext.Scope scope = ScopedCoreContext.open(info.getCtx())) {
            CreateFromInvoiceModel model = new CreateFromInvoiceModel();
            SourceSpec spec = sourceSpec(info, target, source, model);
            int documentId = requireSource(target, spec, sourceId, "invoice-order".equals(source));
            MOrder order = isOrderSource(source) ? loadOrder(info, target, documentId) : null;
            Map<Integer, DocumentLine> eligible = eligibleLines(info, target, documentId, order, model);
            List<Map<String, Object>> result = new ArrayList<>();
            eligible.forEach((id, line) -> result.add(lineEntry(id, line)));
            return result;
        }
    }

    private Map<Integer, DocumentLine> eligibleLines(UserInfo info, MInvoice target, int documentId,
            MOrder order, CreateFromInvoiceModel model) throws AuthException, ModelException {
        boolean fromOrder = order != null;
        String lineTable = fromOrder ? "C_OrderLine" : "M_InOutLine";
        Set<Integer> allowed = allowedLineIds(info, target, lineTable,
                fromOrder ? "C_Order_ID" : "M_InOut_ID", documentId);
        // Para facturas normales el modelo compara QtyOrdered con QtyInvoiced.
        String remaining = model.getRemainingQtySQLLine(true, Env.isAllowDeliveryReturn(info.getCtx()));
        String query = fromOrder ? model.loadOrderQuery(remaining).toString()
                : model.loadShipmentQuery(remaining).toString();
        Map<Integer, DocumentLine> lines = new LinkedHashMap<>();
        try (PreparedStatement ps = DB.prepareStatement(query, target.get_TrxName())) {
            ps.setInt(1, documentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt(lineTable + "_ID");
                    if (!allowed.contains(id)) continue;
                    if (fromOrder) {
                        OrderLine line = new OrderLine();
                        model.loadOrderLine(order, line, rs);
                        if (CreateFromInvoiceModel.beforeAddOrderLine(line, target)
                                && (line.remainingQty.compareTo(BigDecimal.ZERO) > 0 || "E".equals(line.productType)))
                            lines.put(id, line);
                    } else {
                        InOutLine line = new InOutLine();
                        model.loadShipmentLine(line, rs);
                        if (line.remainingQty.compareTo(BigDecimal.ZERO) <= 0) continue;
                        // No repetir una línea de remito en la misma factura, incluso en borrador.
                        if (DB.getSQLValue(target.get_TrxName(),
                                "SELECT COUNT(*) FROM C_InvoiceLine WHERE C_Invoice_ID=? AND M_InOutLine_ID=?",
                                target.getID(), id) != 0) continue;
                        // El modelo toma datos y cantidades del pedido vinculado.
                        if (line.orderLineID > 0) validateOrderLink(info, target, line.orderLineID);
                        lines.put(id, line);
                    }
                }
            }
        } catch (AuthException e) {
            throw e;
        } catch (Exception e) {
            log.warn("No se pudieron recuperar las líneas origen de la factura", e);
            throw new ModelException("No se pudieron recuperar las líneas origen");
        }
        return lines;
    }

    Map<String, Object> create(UserInfo info, int tabId, MInvoice initialTarget, String source,
            int sourceId, Set<Integer> selectedIds) throws AuthException, ModelException, NotFoundException {
        invoiceDocType(initialTarget);
        int recordId = initialTarget.getID();
        return inTransaction(info, trxName -> {
            lockRecord("C_Invoice", recordId, trxName);
            if (!(requireTarget(info, tabId, recordId) instanceof MInvoice))
                throw new ModelException("La pestaña destino cambió");
            MInvoice target = new MInvoice(info.getCtx(), recordId, trxName);
            validateTarget(info, target, recordId);
            MDocType docType = invoiceDocType(target);
            CreateFromInvoiceModel model = new CreateFromInvoiceModel();
            SourceSpec spec = sourceSpec(info, target, source, model);
            boolean invoiceOrder = "invoice-order".equals(source);
            int documentId = requireSource(target, spec, sourceId, invoiceOrder);
            lockRecord(spec.table, sourceId, trxName);
            if (requireSource(target, spec, sourceId, invoiceOrder) != documentId)
                throw new ModelException("El documento origen cambió. Vuelva a consultar sus líneas");
            if (invoiceOrder) {
                lockRecord("C_Order", documentId, trxName);
                if (requireSource(target, spec, sourceId, true) != documentId)
                    throw new ModelException("El pedido origen cambió. Vuelva a consultar sus líneas");
                MInvoice origin = new MInvoice(info.getCtx(), sourceId, trxName);
                ClientOrgAuth.validate(info, origin);
                model.setPaymentRule(origin.getPaymentRule());
            }
            MOrder order = isOrderSource(source) ? loadOrder(info, target, documentId) : null;
            MInOut shipment = order == null ? new MInOut(info.getCtx(), documentId, trxName) : null;
            if (shipment != null) {
                if (shipment.getID() != documentId) throw new NotFoundException("Remito origen no disponible");
                ClientOrgAuth.validate(info, shipment);
                // CORE asocia el remito a la primera factura generada.
                if (shipment.getC_Invoice_ID() == 0) ClientOrgAuth.validateWrite(info, shipment, true);
            }
            String lineTable = order != null ? "C_OrderLine" : "M_InOutLine";
            if (!allowedLineIds(info, target, lineTable,
                    order != null ? "C_Order_ID" : "M_InOut_ID", documentId).containsAll(selectedIds))
                throw new ModelException("Una o más líneas origen no están disponibles");
            for (Integer id : new TreeSet<>(selectedIds)) lockRecord(lineTable, id, trxName);
            Map<Integer, DocumentLine> eligible = eligibleLines(info, target, documentId, order, model);
            if (!eligible.keySet().containsAll(selectedIds))
                throw new ModelException("Una o más líneas ya no están disponibles. Vuelva a consultar");

            ClientOrgAuth.validateWrite(info, new MInvoiceLine(target), false);
            List<DocumentLine> selected = new ArrayList<>();
            for (Map.Entry<Integer, DocumentLine> entry : eligible.entrySet()) {
                if (selectedIds.contains(entry.getKey())) selected.add(entry.getValue());
            }
            Set<Integer> previous = targetLineIds(target, "C_InvoiceLine");
            // CORE arrastra cantidades, precios, impuestos, descuentos y asociaciones.
            model.save(order, target, shipment, docType, selected, trxName, (origin, line) -> {});
            ClientOrgAuth.validateWrite(info, target, true);
            Set<Integer> inserted = targetLineIds(target, "C_InvoiceLine");
            inserted.removeAll(previous);
            if (inserted.size() != selected.size())
                throw new ModelException("La cantidad de líneas creadas no coincide con la selección");
            for (int id : inserted) {
                MInvoiceLine line = new MInvoiceLine(info.getCtx(), id, trxName);
                ClientOrgAuth.validateWrite(info, line, true);
                // CORE también puede seleccionar un remito asociado a un pedido.
                // Verificar los vínculos que realmente resultaron de la operación.
                if (line.getC_OrderLine_ID() > 0) validateOrderLink(info, target, line.getC_OrderLine_ID());
                if (line.getM_InOutLine_ID() > 0) validateShipmentLink(info, target, line.getM_InOutLine_ID());
            }
            return createdResult(inserted);
        });
    }

    private void validateOrderLink(UserInfo info, MInvoice target, int id)
            throws AuthException, ModelException {
        MOrderLine line = new MOrderLine(info.getCtx(), id, target.get_TrxName());
        if (line.getID() != id || line.getAD_Client_ID() != target.getAD_Client_ID() || !line.isActive())
            throw new ModelException("Línea de pedido vinculada no disponible");
        ClientOrgAuth.validate(info, line);
        MOrder order = new MOrder(info.getCtx(), line.getC_Order_ID(), target.get_TrxName());
        if (order.getID() <= 0 || order.getAD_Client_ID() != target.getAD_Client_ID())
            throw new ModelException("Pedido vinculado no disponible");
        ClientOrgAuth.validate(info, order);
    }

    private void validateShipmentLink(UserInfo info, MInvoice target, int id)
            throws AuthException, ModelException {
        MInOutLine line = new MInOutLine(info.getCtx(), id, target.get_TrxName());
        if (line.getID() != id || line.getAD_Client_ID() != target.getAD_Client_ID() || !line.isActive())
            throw new ModelException("Línea de remito vinculada no disponible");
        ClientOrgAuth.validate(info, line);
        MInOut shipment = new MInOut(info.getCtx(), line.getM_InOut_ID(), target.get_TrxName());
        if (shipment.getID() <= 0 || shipment.getAD_Client_ID() != target.getAD_Client_ID())
            throw new ModelException("Remito vinculado no disponible");
        ClientOrgAuth.validate(info, shipment);
    }
}
