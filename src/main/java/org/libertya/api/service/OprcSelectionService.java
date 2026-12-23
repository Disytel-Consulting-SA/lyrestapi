package org.libertya.api.service;

import lombok.RequiredArgsConstructor;
import org.libertya.api.common.ScopedCoreContext;
import org.libertya.api.repository.FormOptionsRepository;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.security.ClientOrgAuth;
import org.libertya.api.security.RecordAccessFilter;
import org.openXpertya.apps.form.VOrdenCobroModel;
import org.openXpertya.apps.form.VOrdenPagoModel;
import org.openXpertya.model.MBPartner;
import org.openXpertya.model.MInvoice;
import org.openXpertya.model.MPreference;
import org.openXpertya.model.MPOSPaymentMedium;
import org.openXpertya.model.MDocType;
import org.openXpertya.model.MSequence;
import org.openXpertya.util.Ini;
import org.openXpertya.util.Env;
import org.openXpertya.util.ValueNamePair;
import org.openXpertya.model.MRole;
import org.openXpertya.model.M_Table;
import org.openXpertya.util.DB;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.*;

/** Simulación de OP/RC: deuda y medios de pago, sin persistencia ni emisión. */
@Service
@RequiredArgsConstructor
public class OprcSelectionService {
    private final FormOptionsRepository formOptions;

    private static final String PAYMENT_CLASS = "org.openXpertya.apps.form.VOrdenPago";
    private static final String RECEIPT_CLASS = "org.openXpertya.apps.form.VOrdenCobro";

    public static class Selection {
        public Integer invoice_id;
        public Integer schedule_id;
        // null: seleccionar el total según CORE; importe explícito: moneda del comprobante.
        public BigDecimal amount;
        // Si se informa, el importe está expresado en moneda de la compañía.
        public Boolean company_currency;
    }

    public static class PaymentMedium {
        public String type;
        public Integer account_id;
        public Integer payment_medium_id;
        public BigDecimal amount;
        public String reference;
        public String date;
    }

    public static class PreviewRequest {
        public Integer partner_id;
        public String date;
        public Boolean all_invoices;
        public Integer org_id;
        public Integer document_type_id;
        public String description;
        public String payment_rule;
        public String due_date;
        public Boolean advance;
        public BigDecimal advance_amount;
        public List<Selection> selections;
        // null conserva la respuesta de la primera etapa; [] inicia la simulación de medios.
        public List<PaymentMedium> payment_media;
    }

    private MRole role(UserInfo info) throws AuthException {
        if (!info.hasRole()) throw new AuthException("Se requiere un perfil contextual");
        MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
        if (role == null) throw new AuthException("Perfil no disponible");
        return role;
    }

    private boolean receipt(UserInfo info, int formId) throws AuthException, SQLException {
        Map<String, Object> form = formOptions.requireAuthorized(info, formId);
        Object classname = form.get("classname");
        if (!PAYMENT_CLASS.equals(classname) && !RECEIPT_CLASS.equals(classname))
            throw new AuthException("El formulario no corresponde a una orden de pago o recibo de cliente");
        if (info.getClientID() <= 0 || info.getOrgID() <= 0
                || !role(info).isOrgAccess(info.getOrgID(), false))
            throw new AuthException("Seleccione una compañía y organización concretas y autorizadas");
        return RECEIPT_CLASS.equals(classname);
    }

    public List<Map<String, Object>> partners(UserInfo info, int formId, String term, int page)
            throws AuthException, SQLException {
        boolean receipt = receipt(info, formId);
        MRole role = role(info);
        M_Table table = M_Table.get(info.getCtx(), "C_BPartner");
        if (!role.isTableAccess(table.getAD_Table_ID(), true) || !role.isClientAccess(info.getClientID(), false))
            throw new AuthException("Acceso a entidades comerciales no autorizado");
        String orgWhere = role.getOrgWhere(false);
        String sql = "SELECT C_BPartner_ID, Value, Name FROM C_BPartner WHERE IsActive='Y' AND AD_Client_ID=? AND "
                + (receipt ? "IsCustomer" : "IsVendor") + "='Y'"
                + (orgWhere == null ? "" : " AND (" + orgWhere + ")")
                + " AND (" + RecordAccessFilter.where(role, table, "C_BPartner") + ")"
                + " AND (lower(Name) LIKE ? OR lower(Value) LIKE ?) ORDER BY Name, C_BPartner_ID LIMIT 50 OFFSET ?";
        String search = "%" + (term == null ? "" : term.trim().toLowerCase(Locale.ROOT)) + "%";
        List<Map<String, Object>> result = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            ps.setString(2, search);
            ps.setString(3, search);
            ps.setLong(4, (Math.max(1, page) - 1L) * 50L);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", rs.getInt(1));
                    item.put("value", rs.getString(2));
                    item.put("name", rs.getString(3));
                    result.add(item);
                }
            }
        }
        return result;
    }

    private List<Map<String, Object>> organizations(UserInfo info) throws AuthException, SQLException {
        MRole role = role(info);
        List<Map<String, Object>> result = new ArrayList<>();
        String sql = "SELECT AD_Org_ID, Name FROM AD_Org WHERE AD_Client_ID=? AND IsActive='Y' AND AD_Org_ID>0 ORDER BY Name, AD_Org_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt(1);
                    if (!role.isOrgAccess(id, false)) continue;
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", id);
                    item.put("name", rs.getString(2));
                    result.add(item);
                }
            }
        }
        return result;
    }

    private int authorizedOrg(UserInfo info, Integer requested, List<Map<String, Object>> organizations) throws AuthException {
        int id = requested == null ? info.getOrgID() : requested;
        for (Map<String, Object> org : organizations)
            if (id == (Integer) org.get("id")) return id;
        throw new AuthException("Organización no autorizada para la compañía y perfil actuales");
    }

    private Properties orgContext(UserInfo info, int orgId) {
        Properties ctx = new Properties();
        ctx.putAll(info.getCtx());
        Env.setContext(ctx, "#AD_Org_ID", orgId);
        return ctx;
    }

    private List<Map<String, Object>> documentTypes(UserInfo info, VOrdenPagoModel model) throws SQLException, AuthException {
        List<Map<String, Object>> result = new ArrayList<>();
        MRole role = role(info);
        M_Table table = M_Table.get(info.getCtx(), "C_DocType");
        if (!role.isTableAccess(table.getAD_Table_ID(), true))
            return result;
        // La condición procede exclusivamente del modelo de CORE, no del request.
        String sql = "SELECT C_DocType_ID, Name, DocTypeKey FROM C_DocType WHERE AD_Client_ID=? AND IsActive='Y' AND ("
                + model.getDocumentTypeSqlValidation() + ") AND ("
                + RecordAccessFilter.where(role, table, "C_DocType") + ") ORDER BY Name, C_DocType_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", rs.getInt(1));
                    item.put("name", rs.getString(2));
                    item.put("key", rs.getString(3));
                    result.add(item);
                }
            }
        }
        return result;
    }

    /**
     * Vista previa de la secuencia, nunca una reserva. MSequence.getDocumentNo()
     * incrementa y confirma CurrentNext, por lo que no debe invocarse desde GET.
     * La emisión deberá obtener el número definitivo a través del modelo de CORE.
     */
    private String nextDocumentNoPreview(UserInfo info, Properties ctx, int typeId) {
        MDocType type = MDocType.get(ctx, typeId);
        if (type == null || type.getID() != typeId || !type.isDocNoControlled() || type.getDocNoSequence_ID() <= 0)
            return null;
        MSequence seq = new MSequence(ctx, type.getDocNoSequence_ID(), null);
        if (seq.getID() != type.getDocNoSequence_ID() || !seq.isActive() || seq.isTableID() || !seq.isAutoSequence()
                || (seq.getAD_Client_ID() != 0 && seq.getAD_Client_ID() != info.getClientID()))
            return null;
        boolean systemSequence = Ini.getPropertyBool(Ini.P_OXPSYS) && seq.getAD_Client_ID() <= 11;
        BigDecimal next = systemSequence ? BigDecimal.valueOf(seq.getCurrentNextSys()) : seq.getCurrentNext();
        if (next == null || next.signum() < 0) return null;
        return (seq.getPrefix() == null ? "" : seq.getPrefix()) + next.toString()
                + (seq.getSuffix() == null ? "" : seq.getSuffix());
    }

    public Map<String, Object> options(UserInfo info, int formId, Integer requestedOrg) throws AuthException, SQLException {
        boolean receipt = receipt(info, formId);
        List<Map<String, Object>> orgs = organizations(info);
        int orgId = authorizedOrg(info, requestedOrg, orgs);
        try (ScopedCoreContext.Scope ignored = ScopedCoreContext.open(orgContext(info, orgId))) {
            VOrdenPagoModel model = receipt ? new VOrdenCobroModel() : new VOrdenPagoModel();
            try {
                List<Map<String, Object>> rules = new ArrayList<>();
                for (ValueNamePair rule : model.getPaymentRulesList()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("value", rule.getValue());
                    item.put("name", rule.getName());
                    rules.add(item);
                }
                List<Map<String, Object>> types = documentTypes(info, model);
                for (Map<String, Object> type : types)
                    type.put("next_document_no", nextDocumentNoPreview(info, model.getCtx(), (Integer) type.get("id")));
                String preferredType = MPreference.searchCustomPreferenceValue(
                        VOrdenPagoModel.DOCTYPE_DEFAULT_VALUE_PREFERENCE_NAME, info.getClientID(), orgId,
                        info.getUserID(), true);
                Integer defaultType = null;
                for (Map<String, Object> type : types) {
                    if (preferredType != null && preferredType.equals(type.get("key"))) {
                        defaultType = (Integer) type.get("id");
                        break;
                    }
                }
                if (defaultType == null && types.size() == 1) defaultType = (Integer) types.get(0).get("id");
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("org_id", orgId);
                result.put("organizations", orgs);
                result.put("document_types", types);
                result.put("default_document_type_id", defaultType);
                result.put("payment_rules", rules);
                result.put("default_payment_rule", model.getDefaultPaymentRule());
                result.put("currency_id", model.C_Currency_ID);
                result.put("currency", org.openXpertya.model.MCurrency.get(model.getCtx(), model.C_Currency_ID).getISO_Code());
                result.put("independent_due_date", !receipt);
                return result;
            } finally {
                model.dispose();
            }
        }
    }

    private boolean validAmount(BigDecimal amount) {
        return amount != null && amount.signum() >= 0 && amount.precision() <= 20
                && Math.abs((long) amount.scale()) <= 8;
    }

    private static String key(int invoice, int schedule) {
        return invoice + ":" + schedule;
    }

    private List<Map<String, Object>> paymentAccounts(UserInfo info, int orgId, VOrdenPagoModel model,
            Timestamp date, boolean cash) throws SQLException, AuthException {
        MRole role = role(info);
        String tableName = cash ? "C_Cash" : "C_BankAccount";
        M_Table table = M_Table.get(info.getCtx(), tableName);
        List<Map<String, Object>> result = new ArrayList<>();
        if (!role.isTableAccess(table.getAD_Table_ID(), true) || !role.isClientAccess(info.getClientID(), false)) return result;
        String validation = cash ? model.getEfectivoLibroCajaSqlValidation()
                : model.getTransfCtaBancariaSqlValidation();
        validation = validation.replace("@Date@", date.toLocalDateTime().toLocalDate().toString())
                .replace("@C_Currency_ID@", Integer.toString(model.C_Currency_ID));
        String label = cash ? "Name" : "AccountNo";
        String sql = "SELECT " + tableName + "_ID, " + label + " FROM " + tableName
                + " WHERE AD_Client_ID=? AND AD_Org_ID IN (" + (role.isOrgAccess(0, false) ? "0, " : "") + "?) AND IsActive='Y' AND (" + validation
                + ") AND (" + RecordAccessFilter.where(role, table, tableName) + ")"
                + (cash ? " AND EXISTS (SELECT 1 FROM C_CashBook cb WHERE cb.C_CashBook_ID=C_Cash.C_CashBook_ID"
                        + " AND cb.IsActive='Y' AND cb.C_Currency_ID=?)" : "")
                + " ORDER BY " + label + ", " + tableName + "_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            ps.setInt(2, orgId);
            if (cash) ps.setInt(3, model.C_Currency_ID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", rs.getInt(1));
                    item.put("name", rs.getString(2));
                    result.add(item);
                }
            }
        }
        return result;
    }

    private List<MPOSPaymentMedium> receiptMedia(UserInfo info, int orgId, VOrdenPagoModel model, boolean cash)
            throws AuthException {
        if (!(model instanceof VOrdenCobroModel)) return Collections.emptyList();
        List<MPOSPaymentMedium> available = ((VOrdenCobroModel) model).getPaymentMediums(
                cash ? MPOSPaymentMedium.TENDERTYPE_Cash : MPOSPaymentMedium.TENDERTYPE_DirectDeposit,
                model.C_Currency_ID);
        List<MPOSPaymentMedium> authorized = new ArrayList<>();
        if (available != null) for (MPOSPaymentMedium medium : available) {
            if (!medium.isActive() || medium.getAD_Client_ID() != info.getClientID()
                    || (medium.getAD_Org_ID() != 0 && medium.getAD_Org_ID() != orgId)) continue;
            try {
                ClientOrgAuth.validate(info, medium);
                authorized.add(medium);
            } catch (AuthException ignored) {
                // No ofrecer registros fuera del alcance del perfil.
            }
        }
        return authorized;
    }

    private List<Map<String, Object>> mediumOptions(List<MPOSPaymentMedium> media) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (MPOSPaymentMedium medium : media) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", medium.getID());
            item.put("name", medium.getName());
            result.add(item);
        }
        return result;
    }

    private void previewPayments(UserInfo info, int orgId, Timestamp date, VOrdenPagoModel model,
            List<PaymentMedium> media, Map<String, Object> result)
            throws AuthException, SQLException, ModelException {
        if (media.size() > 100) throw new ModelException("Demasiados medios de pago");
        if (!media.isEmpty() && model.getSumaTotalPagarFacturas().signum() <= 0)
            throw new ModelException("Seleccione un importe a pagar o cobrar");
        boolean receipt = model instanceof VOrdenCobroModel;
        List<Map<String, Object>> cash = paymentAccounts(info, orgId, model, date, true);
        List<Map<String, Object>> banks = paymentAccounts(info, orgId, model, date, false);
        List<MPOSPaymentMedium> cashMedia = receiptMedia(info, orgId, model, true);
        List<MPOSPaymentMedium> bankMedia = receiptMedia(info, orgId, model, false);
        for (PaymentMedium item : media) {
            if (item == null || (!"cash".equals(item.type) && !"transfer".equals(item.type))
                    || item.account_id == null || !validAmount(item.amount) || item.amount.signum() <= 0)
                throw new ModelException("Medio de pago o importe inválido");
            boolean isCash = "cash".equals(item.type);
            List<Map<String, Object>> accounts = isCash ? cash : banks;
            if (accounts.stream().noneMatch(a -> item.account_id.equals(a.get("id"))))
                throw new ModelException("Caja o cuenta bancaria no disponible");
            VOrdenPagoModel.MedioPago payment;
            if (isCash) {
                VOrdenPagoModel.MedioPagoEfectivo value = model.getNuevoMedioPagoEfectivo();
                value.libroCaja_ID = item.account_id;
                value.importe = item.amount;
                payment = value;
            } else {
                VOrdenPagoModel.MedioPagoTransferencia value = model.getNuevoMedioPagoTransferencia();
                if (item.reference == null || item.reference.trim().isEmpty() || item.reference.length() > 255)
                    throw new ModelException("Complete el número de transferencia");
                try {
                    value.fechaTransf = Timestamp.valueOf(LocalDate.parse(item.date).atStartOfDay());
                } catch (RuntimeException e) {
                    throw new ModelException("Fecha de transferencia inválida");
                }
                value.C_BankAccount_ID = item.account_id;
                value.nroTransf = item.reference.trim();
                value.importe = item.amount;
                payment = value;
            }
            payment.setMonedaOriginalID(model.C_Currency_ID);
            if (receipt) {
                MPOSPaymentMedium medium = (isCash ? cashMedia : bankMedia).stream()
                        .filter(m -> Integer.valueOf(m.getID()).equals(item.payment_medium_id))
                        .findFirst().orElse(null);
                if (medium == null) throw new ModelException("Seleccione un medio de cobro configurado");
                payment.setPaymentMedium(medium);
                payment.setDiscountSchemaToApply(((VOrdenCobroModel) model).getCurrentGeneralDiscount());
            }
            model.addMedioPago(payment);
        }
        Map<String, Object> options = new LinkedHashMap<>();
        options.put("cash_accounts", cash);
        options.put("bank_accounts", banks);
        options.put("cash_media", mediumOptions(cashMedia));
        options.put("transfer_media", mediumOptions(bankMedia));
        result.put("payment_options", options);
        result.put("payment_total", model.getSumaMediosPago());
        result.put("payment_balance", model.getSaldoMediosPago());
        if (receipt) result.put("payment_discounts", ((VOrdenCobroModel) model).getSumaDescuentos());
    }

    public Map<String, Object> preview(UserInfo info, int formId, PreviewRequest body)
            throws AuthException, SQLException, ModelException {
        boolean receipt = receipt(info, formId);
        if (body == null || body.partner_id == null || body.partner_id <= 0 || body.date == null)
            throw new ModelException("Complete la entidad comercial y la fecha");
        int orgId = authorizedOrg(info, body.org_id, organizations(info));
        boolean advance = Boolean.TRUE.equals(body.advance);
        BigDecimal advanceAmount = body.advance_amount == null ? BigDecimal.ZERO : body.advance_amount;
        if (!validAmount(advanceAmount) || (body.description != null && body.description.length() > 2000))
            throw new ModelException("Importe adelantado o descripción inválidos");
        final Timestamp date;
        final Timestamp dueDate;
        try {
            date = Timestamp.valueOf(LocalDate.parse(body.date).atStartOfDay());
            dueDate = body.due_date == null ? date : Timestamp.valueOf(LocalDate.parse(body.due_date).atStartOfDay());
        } catch (RuntimeException e) {
            throw new ModelException("Fecha inválida");
        }
        if (receipt && !advance && Boolean.FALSE.equals(body.all_invoices) && !date.equals(dueDate))
            throw new ModelException("En recibos de cliente, CORE utiliza la fecha de operación como fecha de corte");
        Map<String, Selection> pending = new HashMap<>();
        if (body.selections != null) {
            for (Selection selection : body.selections) {
                if (selection == null || selection.invoice_id == null || selection.invoice_id <= 0
                        || selection.schedule_id == null || selection.schedule_id < 0
                        || (selection.amount != null && !validAmount(selection.amount)))
                    throw new ModelException("Selección de comprobante inválida");
                if (pending.put(key(selection.invoice_id, selection.schedule_id), selection) != null)
                    throw new ModelException("Comprobante seleccionado más de una vez");
            }
        }
        try (ScopedCoreContext.Scope ignored = ScopedCoreContext.open(orgContext(info, orgId))) {
            MBPartner partner = new MBPartner(info.getCtx(), body.partner_id, null);
            if (partner.getID() != body.partner_id || !partner.isActive()
                    || partner.getAD_Client_ID() != info.getClientID()
                    || (receipt ? !partner.isCustomer() : !partner.isVendor()))
                throw new ModelException("Entidad comercial no disponible");
            ClientOrgAuth.validate(info, partner);
            VOrdenPagoModel model = receipt ? new VOrdenCobroModel() : new VOrdenPagoModel();
            try {
                model.setActualizarFacturasAuto(false);
                model.setFechaOP(date);
                model.setFechaTablaFacturas(dueDate, !Boolean.FALSE.equals(body.all_invoices));
                model.setPagoNormal(!advance, advanceAmount);
                String paymentRule = body.payment_rule == null ? model.getDefaultPaymentRule() : body.payment_rule;
                boolean validRule = false;
                for (ValueNamePair rule : model.getPaymentRulesList())
                    if (rule.getValue().equals(paymentRule)) validRule = true;
                if (!validRule) throw new ModelException("Condición de pago no disponible");
                model.setPaymentRule(paymentRule);
                if (body.document_type_id != null) {
                    boolean validType = false;
                    for (Map<String, Object> type : documentTypes(info, model))
                        if (body.document_type_id.equals(type.get("id"))) validType = true;
                    if (!validType) throw new ModelException("Tipo de documento no disponible");
                    model.setDocumentType(body.document_type_id);
                }
                model.setDescription(body.description == null ? "" : body.description);
                model.updateOrg(orgId);
                model.updateBPartner(body.partner_id);
                model.setActualizarFacturasAuto(true);
                model.actualizarFacturas();

                List<Map<String, Object>> rows = new ArrayList<>();
                Set<String> identities = new HashSet<>();
                for (int i = 0; i < model.m_facturas.size(); i++) {
                    VOrdenPagoModel.ResultItemFactura row = (VOrdenPagoModel.ResultItemFactura) model.m_facturas.get(i);
                    int invoiceId = ((Number) row.getItem(model.m_facturasTableModel.getIdColIdx())).intValue();
                    Object scheduleValue = row.getItem(model.m_facturasTableModel.getInvoicePayScheduleColIdx());
                    int scheduleId = scheduleValue == null ? 0 : ((Number) scheduleValue).intValue();
                    MInvoice invoice = new MInvoice(info.getCtx(), invoiceId, null);
                    if (invoice.getID() != invoiceId || invoice.getAD_Client_ID() != info.getClientID()
                            || invoice.getAD_Org_ID() != orgId || invoice.getC_BPartner_ID() != body.partner_id)
                        throw new AuthException("CORE devolvió comprobantes fuera del contexto autorizado");
                    // No calcular un total de CORE sobre una grilla que contenga registros
                    // fuera del alcance del perfil: se rechaza la consulta completa.
                    ClientOrgAuth.validate(info, invoice);
                    int currency = ((Number) row.getItem(model.m_facturasTableModel.getCurrencyColIdx())).intValue();
                    String identity = key(invoiceId, scheduleId);
                    if (!identities.add(identity)) throw new ModelException("CORE devolvió comprobantes con identidad repetida; no se puede seleccionar de forma inequívoca");
                    Selection selected = pending.remove(identity);
                    if (selected != null) {
                        if (selected.amount == null) {
                            model.updatePayInvoice(true, i, false);
                        } else if (Boolean.TRUE.equals(selected.company_currency)) {
                            row.setManualAmtClientCurrency(selected.amount);
                            model.actualizarPagarConPagarCurrency(i, row, currency, true);
                        } else {
                            row.setManualAmount(selected.amount);
                            model.actualizarPagarCurrencyConPagar(i, row, currency, true);
                        }
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("invoice_id", invoiceId);
                    item.put("schedule_id", scheduleId);
                    item.put("document_no", invoice.getDocumentNo());
                    item.put("date_invoiced", invoice.getDateInvoiced() == null ? null : invoice.getDateInvoiced().toLocalDateTime().toLocalDate().toString());
                    Object due = row.getItem(model.m_facturasTableModel.getDueDateColIdx());
                    item.put("due_date", due == null ? null : due.toString().substring(0, Math.min(10, due.toString().length())));
                    item.put("currency_id", currency);
                    item.put("currency", org.openXpertya.model.MCurrency.get(info.getCtx(), currency).getISO_Code());
                    item.put("organization", row.getItem(2));
                    item.put("total_amount", row.getItem(model.m_facturasTableModel.getOpenAmtColIdx() - 1));
                    item.put("total_company_amount", row.getItem(model.m_facturasTableModel.getOpenCurrentAmtColIdx() - 1));
                    if (!receipt) {
                        item.put("open_discount_company_amount", row.getItem(model.m_facturasTableModel.getOpenCurrentAmtColIdx() + 1));
                    } else {
                        VOrdenCobroModel.OpenInvoicesCustomerReceiptsTableModel receiptTable =
                                (VOrdenCobroModel.OpenInvoicesCustomerReceiptsTableModel) model.m_facturasTableModel;
                        item.put("discount_company_amount", row.getItem(receiptTable.getDescuentoColIdx()));
                        item.put("total_company_at_invoice", row.getItem(receiptTable.getTotalCurrentAmtFecFactColIdx()));
                        item.put("open_company_at_invoice", row.getItem(receiptTable.getOpenCurrentAmtFecFactColIdx()));
                    }
                    item.put("open_amount", row.getItem(model.m_facturasTableModel.getOpenAmtColIdx()));
                    item.put("open_company_amount", row.getItem(model.m_facturasTableModel.getOpenCurrentAmtColIdx()));
                    item.put("amount", row.getManualAmount());
                    item.put("company_amount", row.getManualAmtClientCurrency());
                    rows.add(item);
                }
                if (!pending.isEmpty()) throw new ModelException("Uno o más comprobantes seleccionados ya no están disponibles");
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("currency_id", model.C_Currency_ID);
                result.put("currency", org.openXpertya.model.MCurrency.get(info.getCtx(), model.C_Currency_ID).getISO_Code());
                if (body.payment_media != null) previewPayments(info, orgId, date, model, body.payment_media, result);
                result.put("total", model.getSumaTotalPagarFacturas());
                result.put("rows", rows);
                return result;
            } finally {
                model.dispose();
            }
        }
    }
}
