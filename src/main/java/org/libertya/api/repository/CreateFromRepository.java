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
import org.openXpertya.grid.CreateFromModel.InvoiceLine;
import org.openXpertya.grid.CreateFromModel.OrderLine;
import org.openXpertya.grid.CreateFromShipmentModel;
import org.openXpertya.model.MBPartner;
import org.openXpertya.model.MOrder;
import org.openXpertya.model.MInOut;
import org.openXpertya.model.MInOutLine;
import org.openXpertya.model.MInvoice;
import org.openXpertya.model.MInvoiceLine;
import org.openXpertya.model.MLocator;
import org.openXpertya.model.MWarehouse;
import org.openXpertya.model.X_C_DocType;
import org.openXpertya.model.MRole;
import org.openXpertya.util.DB;
import org.openXpertya.util.Env;
import org.openXpertya.util.Trx;
import org.openXpertya.util.Msg;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.TreeSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Crear Desde: consulta y persistencia de líneas elegibles de remitos. */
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
        return retrieve(info, tabId, recordId, source, search, limit, page, null);
    }

    public Map<String, Object> retrieve(UserInfo info, int tabId, int recordId,
            String source, String search, int limit, int page, Integer sourceId)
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
        // El almacén efectivo puede cambiar al utilizar el del pedido.
        MOrder order = null;
        if (sourceId != null) {
            if (sourceId <= 0) throw new ModelException("Identidad de origen inválida");
            SourceSpec spec = sourceSpec(info, target, source);
            int documentId = requireSource(target, spec, sourceId, "invoice-order".equals(source));
            if (isOrderSource(source)) order = loadOrder(info, target, documentId);
        }
        int warehouseId = effectiveWarehouse(target, order);
        result.put("locator_required", true);
        result.put("locator_warehouse_id", warehouseId);
        List<Map<String, Object>> locators = new ArrayList<>();
        try {
            locators = retrieveLocators(info, target, warehouseId);
        } catch (AuthException | ModelException e) {
            // Los consumidores de la consulta histórica de documentos no
            // necesitan acceso a ubicaciones. La escritura sí lo exige.
            result.put("locator_error", e.getMessage());
        }
        result.put("locators", locators);
        result.put("default_locator_id", locators.isEmpty() ? null : locators.get(0).get("id"));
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
        if (!target.isActive()) throw new ModelException("El remito está inactivo");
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
        int documentId = requireSource(target, spec, sourceId, "invoice-order".equals(source));
        try (ScopedCoreContext.Scope scope = ScopedCoreContext.open(info.getCtx())) {
            MOrder order = isOrderSource(source) ? loadOrder(info, target, documentId) : null;
            Map<Integer, DocumentLine> eligible = eligibleLines(info, target, documentId, order,
                    new CreateFromShipmentModel());
            List<Map<String, Object>> lines = new ArrayList<>();
            eligible.forEach((id, line) -> lines.add(lineEntry(id, line)));
            return lines;
        }
    }

    private static boolean isOrderSource(String source) {
        return "order".equals(source) || "invoice-order".equals(source);
    }

    private MOrder loadOrder(UserInfo info, MInOut target, int documentId)
            throws AuthException, NotFoundException {
        MOrder order = new MOrder(info.getCtx(), documentId, target.get_TrxName());
        if (order.getID() != documentId || order.getAD_Client_ID() != target.getAD_Client_ID()
                || !order.isActive())
            throw new NotFoundException("Pedido origen no disponible");
        ClientOrgAuth.validate(info, order);
        return order;
    }

    private Map<Integer, DocumentLine> eligibleLines(UserInfo info, MInOut target, int documentId,
            MOrder order, CreateFromShipmentModel model) throws AuthException, ModelException {
        boolean fromOrder = order != null;
        Set<Integer> allowed = allowedLineIds(info, target, fromOrder, documentId);
        String query = fromOrder
                ? model.loadOrderQuery(model.getRemainingQtySQLLine(target, false,
                        Env.isAllowDeliveryReturn(info.getCtx()))).toString()
                : model.loadInvoiceQuery().toString();
        Map<Integer, DocumentLine> lines = new LinkedHashMap<>();
        try (PreparedStatement ps = DB.prepareStatement(query, target.get_TrxName())) {
            ps.setInt(1, documentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt(fromOrder ? "C_OrderLine_ID" : "C_InvoiceLine_ID");
                    if (!allowed.contains(id)) continue;
                    DocumentLine line;
                    if (fromOrder) {
                        OrderLine ol = new OrderLine();
                        model.loadOrderLine(order, ol, rs);
                        if (!model.beforeAddOrderLine(ol, target, target.isSOTrx())) continue;
                        line = ol;
                    } else {
                        InvoiceLine il = new InvoiceLine();
                        model.loadInvoiceLine(il, rs);
                        line = il;
                    }
                    // Misma condición de VCreateFrom y VCreateFromShipment.
                    if (line.remainingQty.compareTo(BigDecimal.ZERO) > 0 || "E".equals(line.productType)) {
                        if (!fromOrder && DB.getSQLValue(target.get_TrxName(),
                                "SELECT COUNT(*) FROM M_InOutLine WHERE M_InOut_ID=? AND C_InvoiceLine_ID=?",
                                target.getID(), id) != 0) continue;
                        lines.put(id, line);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("No se pudieron recuperar las líneas origen de Crear Desde", e);
            throw new ModelException("No se pudieron recuperar las líneas origen");
        }
        return lines;
    }

    private int requireSource(MInOut target, SourceSpec spec, int sourceId, boolean invoiceOrder)
            throws ModelException, NotFoundException {
        String sql = "SELECT " + (invoiceOrder ? "C_Order_ID" : spec.table + "_ID")
                + " FROM " + spec.table + spec.where + " AND " + spec.table + "_ID=?";
        try (PreparedStatement ps = DB.prepareStatement(sql, target.get_TrxName())) {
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

    private int effectiveWarehouse(MInOut target, MOrder order) {
        // La misma decisión de CreateFromShipmentModel.setWarehouse().
        if (order != null && (target.getM_Warehouse_ID() <= 0 || usesOrderWarehouse(target)))
            return order.getM_Warehouse_ID();
        return target.getM_Warehouse_ID();
    }

    private boolean usesOrderWarehouse(MInOut target) {
        return new X_C_DocType(target.getCtx(), target.getC_DocType_ID(),
                target.get_TrxName()).isUseOrderWarehouse();
    }

    private List<Map<String, Object>> retrieveLocators(UserInfo info, MInOut target, int warehouseId)
            throws AuthException, ModelException {
        List<Map<String, Object>> locators = new ArrayList<>();
        if (warehouseId <= 0) return locators;
        MWarehouse warehouse = new MWarehouse(info.getCtx(), warehouseId, target.get_TrxName());
        if (warehouse.getID() != warehouseId || !warehouse.isActive()
                || warehouse.getAD_Client_ID() != target.getAD_Client_ID())
            throw new ModelException("Almacén no disponible");
        ClientOrgAuth.validate(info, warehouse);
        // No usar getDefaultLocator(): CORE puede crear una ubicación si no existe.
        String sql = "SELECT M_Locator_ID, Value FROM M_Locator WHERE M_Warehouse_ID=?"
                + " AND AD_Client_ID=? AND IsActive='Y' AND (" + genericRepository.filterByRole(info, "M_Locator")
                + ") ORDER BY IsDefault DESC, X, Y, Z, M_Locator_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, target.get_TrxName())) {
            ps.setInt(1, warehouseId);
            ps.setInt(2, target.getAD_Client_ID());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> locator = new LinkedHashMap<>();
                    locator.put("id", rs.getInt(1));
                    locator.put("name", rs.getString(2));
                    locators.add(locator);
                }
            }
        } catch (SQLException e) {
            log.warn("No se pudieron recuperar las ubicaciones de Crear Desde", e);
            throw new ModelException("No se pudieron recuperar las ubicaciones");
        }
        return locators;
    }

    public Map<String, Object> create(UserInfo info, int tabId, int recordId, String source,
            Integer sourceId, Integer locatorId, List<Integer> lineIds)
            throws AuthException, ModelException, NotFoundException {
        if (sourceId == null || sourceId <= 0 || locatorId == null || locatorId <= 0)
            throw new ModelException("Debe indicar el documento origen y la ubicación");
        Set<Integer> selectedIds = validateSelection(lineIds);
        // Autorizar el destino antes de adquirir bloqueos.
        requireTarget(info, tabId, recordId);
        Trx trx = Trx.createTrx(Trx.createTrxName("RESTCreateFrom"));
        boolean committed = false;
        try (ScopedCoreContext.Scope scope = ScopedCoreContext.open(info.getCtx())) {
            String trxName = trx.getTrxName();
            lockRecord("M_InOut", recordId, trxName);
            // Revalidar tras adquirir el bloqueo; otro usuario pudo modificar el documento.
            requireTarget(info, tabId, recordId);
            MInOut target = new MInOut(info.getCtx(), recordId, trxName);
            if (target.getID() != recordId || !target.isActive() || target.isProcessed()
                    || target.getC_BPartner_ID() <= 0)
                throw new ModelException("El remito ya no está disponible para Crear Desde");
            ClientOrgAuth.validateWrite(info, target, true);
            SourceSpec spec = sourceSpec(info, target, source);
            boolean invoiceOrder = "invoice-order".equals(source);
            int documentId = requireSource(target, spec, sourceId, invoiceOrder);
            lockRecord(spec.table, sourceId, trxName);
            if (requireSource(target, spec, sourceId, invoiceOrder) != documentId)
                throw new ModelException("El documento origen cambió. Vuelva a consultar sus líneas");
            if (invoiceOrder) lockRecord("C_Order", documentId, trxName);
            if (requireSource(target, spec, sourceId, invoiceOrder) != documentId)
                throw new ModelException("El documento origen cambió. Vuelva a consultar sus líneas");
            MOrder order = isOrderSource(source) ? loadOrder(info, target, documentId) : null;
            MInvoice invoice = order == null ? new MInvoice(info.getCtx(), documentId, trxName) : null;
            if (invoice != null) {
                if (invoice.getID() != documentId) throw new NotFoundException("Factura origen no disponible");
                ClientOrgAuth.validate(info, invoice);
            }

            String lineTable = order != null ? "C_OrderLine" : "C_InvoiceLine";
            if (!allowedLineIds(info, target, order != null, documentId).containsAll(selectedIds))
                throw new ModelException("Una o más líneas origen no están disponibles");
            for (Integer id : new TreeSet<>(selectedIds))
                lockRecord(lineTable, id, trxName);

            CreateFromShipmentModel model = new CreateFromShipmentModel();
            Map<Integer, DocumentLine> eligible = eligibleLines(info, target, documentId, order, model);
            if (!eligible.keySet().containsAll(selectedIds))
                throw new ModelException("Una o más líneas ya no están disponibles. Vuelva a consultar");

            int warehouseId = effectiveWarehouse(target, order);
            if (retrieveLocators(info, target, warehouseId).stream().noneMatch(l -> locatorId.equals(l.get("id"))))
                throw new AuthException("Ubicación no disponible en el almacén del remito");
            lockRecord("M_Locator", locatorId, trxName);
            MLocator locator = new MLocator(info.getCtx(), locatorId, trxName);
            ClientOrgAuth.validate(info, locator);
            if (!locator.isActive() || locator.getM_Warehouse_ID() != warehouseId)
                throw new ModelException("La ubicación no corresponde al almacén del remito");

            // CORE puede trasladar el remito a la organización del pedido.
            // Verificar la autorización de esa organización antes de guardar.
            if (order != null && usesOrderWarehouse(target)) {
                MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
                if (role == null || !role.isOrgAccess(order.getAD_Org_ID(), false))
                    throw new AuthException("Acceso de escritura no autorizado a la organización del pedido");
            }
            ClientOrgAuth.validateWrite(info, new MInOutLine(target), false);

            List<DocumentLine> selected = new ArrayList<>();
            for (Map.Entry<Integer, DocumentLine> entry : eligible.entrySet()) {
                if (!selectedIds.contains(entry.getKey())) continue;
                if (invoice != null) {
                    // CORE actualiza M_InOutLine_ID en la línea de factura origen.
                    MInvoiceLine invoiceLine = new MInvoiceLine(info.getCtx(), entry.getKey(), trxName);
                    ClientOrgAuth.validateWrite(info, invoiceLine, true);
                    // No duplicar una línea de factura en un mismo remito, incluso antes de completar.
                    if (DB.getSQLValue(trxName, "SELECT COUNT(*) FROM M_InOutLine WHERE M_InOut_ID=? AND C_InvoiceLine_ID=?",
                            recordId, entry.getKey()) != 0)
                        throw new ModelException("La línea de factura ya fue incorporada al remito");
                }
                selected.add(entry.getValue());
            }

            Set<Integer> previous = targetLineIds(target);
            // El callback estándar de VCreateFromShipment no realiza acciones adicionales.
            // La escritura, cantidades, atributos y vínculos quedan a cargo de CORE.
            model.save(locatorId, target, order, invoice, selected, trxName, target.isSOTrx(),
                    (orderLine, shipmentLine) -> {});
            ClientOrgAuth.validateWrite(info, target, true);
            Set<Integer> inserted = targetLineIds(target);
            inserted.removeAll(previous);
            if (inserted.size() != selected.size())
                throw new ModelException("La cantidad de líneas creadas no coincide con la selección");
            for (int id : inserted) {
                MInOutLine line = new MInOutLine(info.getCtx(), id, trxName);
                ClientOrgAuth.validateWrite(info, line, true);
                MLocator actualLocator = new MLocator(info.getCtx(), line.getM_Locator_ID(), trxName);
                ClientOrgAuth.validate(info, actualLocator);
                if (actualLocator.getID() <= 0 || !actualLocator.isActive()
                        || actualLocator.getM_Warehouse_ID() != target.getM_Warehouse_ID())
                    throw new ModelException("Una línea tiene una ubicación no válida para el almacén");
            }
            if (!trx.commit()) throw new ModelException("No se pudo confirmar Crear Desde");
            committed = true;
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("created_count", inserted.size());
            result.put("line_ids", new ArrayList<>(new TreeSet<>(inserted)));
            return result;
        } catch (CreateFromSaveException e) {
            log.warn("CORE rechazó Crear Desde", e);
            throw new ModelException(e.getMessage() == null ? "CORE rechazó Crear Desde"
                    : Msg.parseTranslation(info.getCtx(), e.getMessage()));
        } catch (RuntimeException e) {
            if (e instanceof SecurityException) throw e;
            log.warn("Error inesperado durante Crear Desde", e);
            throw new ModelException("No se pudo incorporar la selección al remito");
        } finally {
            try {
                if (!committed) trx.rollback();
            } finally {
                trx.close(false);
            }
        }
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

    private void lockRecord(String table, int id, String trxName)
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

    private Set<Integer> targetLineIds(MInOut target) throws ModelException {
        Set<Integer> ids = new HashSet<>();
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT M_InOutLine_ID FROM M_InOutLine WHERE M_InOut_ID=?", target.get_TrxName())) {
            ps.setInt(1, target.getID());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            log.warn("No se pudieron verificar las líneas del remito", e);
            throw new ModelException("No se pudieron verificar las líneas del remito");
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
