package org.libertya.api.service;

import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.annotation.JsonProperty;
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
import org.openXpertya.model.MClient;
import org.openXpertya.model.MAcctSchema;
import org.openXpertya.model.MAcctSchemaElement;
import org.openXpertya.model.MInvoice;
import org.openXpertya.model.CalloutInvoiceExt;
import org.openXpertya.model.MAllocationHdr;
import org.openXpertya.model.X_C_AllocationHdr;
import org.openXpertya.model.AllocationGenerator;
import org.openXpertya.model.MCintoloExchangeDifSettings;
import org.openXpertya.util.KeyNamePair;
import org.openXpertya.model.MPreference;
import org.openXpertya.model.MPOSPaymentMedium;
import org.openXpertya.model.MEntidadFinanciera;
import org.openXpertya.model.MEntidadFinancieraPlan;
import org.openXpertya.model.MDiscountSchema;
import org.openXpertya.model.MRefList;
import org.openXpertya.model.RetencionProcessor;
import org.openXpertya.process.GeneratorRetenciones;
import org.openXpertya.model.PO;
import org.openXpertya.model.MDocType;
import org.openXpertya.model.MSequence;
import org.openXpertya.util.Ini;
import org.openXpertya.util.Env;
import org.openXpertya.util.ValueNamePair;
import org.openXpertya.model.MRole;
import org.openXpertya.model.X_AD_Role;
import org.openXpertya.model.M_Table;
import org.openXpertya.util.DB;
import org.openXpertya.util.Trx;
import org.openXpertya.util.Msg;
import org.openXpertya.util.UserAuthConstants;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.*;

/** Reconstrucción de OP/RC; preview sin persistencia y emisión explícita a través de CORE. */
@Service
@RequiredArgsConstructor
public class OprcSelectionService {
    private final FormOptionsRepository formOptions;
    private final AdditionalAuthorizationService additionalAuthorization;

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(OprcSelectionService.class);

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
        public Integer currency_id;
        public BigDecimal exchange_rate;
        public Integer account_id;
        public Integer source_id;
        public String source_kind;
        public Integer payment_medium_id;
        public BigDecimal amount;
        public String reference;
        public String date;
        public String due_date;
        public String payee;
        public String bank_name;
        public Integer bank_id;
        public String drawer_tax_id;
        public Integer plan_id;
        public Integer withholding_schema_id;
        public String card_bank_code;
        public String card_last4;
        public String coupon_batch;
        public String description;
    }

    /** Moneda extranjera determinada por el modelo y tasa manual opcional. */
    public static class DocumentExchangeRate {
        public Integer currency_id;
        public BigDecimal rate;
    }

    /** Decisión explícita del operador; amount identifica el cálculo que confirmó. */
    public static class ExchangeResolution {
        public BigDecimal amount;
        public Boolean emit;
        public Boolean include;
        public Integer document_type_id;
    }

    /** Selección global de RC para entidades que agrupan comprobantes. */
    public static class GroupingRequest {
        public String mode; // default, amount, all
        public BigDecimal amount; // moneda de compañía, sólo modo amount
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
        public Integer campaign_id;
        public Integer project_id;
        public DocumentExchangeRate document_exchange_rate;
        public ExchangeResolution exchange_resolution;
        public Integer payment_currency_id;
        public List<Selection> selections;
        public GroupingRequest grouping;
        // Punto de venta manual de RC, únicamente si CORE no lo determina.
        public Integer receipt_pos;
        // null conserva la respuesta de la primera etapa; [] inicia la simulación de medios.
        public List<PaymentMedium> payment_media;
        // Sólo preview: referencia del medio aún no cargado, sin importe.
        public PaymentMedium suggest_payment;
    }

    public static class IssueRequest extends PreviewRequest {
        public String expected_document_no;
        public String expected_fingerprint;
        public Boolean confirm_partial;
        public Boolean confirm_bank_warning;
        public Boolean confirm_balance_difference;
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        public AdditionalAuthorizationService.Credentials authorization;
    }

    /** Un resultado no confirmado no se debe presentar como un rechazo reintentable. */
    public static class IssueOutcomeUnknownException extends RuntimeException {
        public IssueOutcomeUnknownException(String documentNo) {
            super("No se pudo confirmar el resultado de la emisión de " + documentNo
                    + ". Verifique el comprobante en Libertya antes de iniciar otra operación.");
        }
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

    /** Reimpresión independiente de la transacción de emisión. */
    public byte[] print(UserInfo info, int formId, int allocationId, boolean printRetentions)
            throws AuthException, SQLException, ModelException {
        boolean isReceipt = receipt(info, formId);
        MAllocationHdr allocation = printableAllocation(info, allocationId, isReceipt);
        Properties ctx = orgContext(info, allocation.getAD_Org_ID());
        try (ScopedCoreContext.Scope ignored = ScopedCoreContext.open(ctx)) {
            return new org.libertya.api.util.OprcReportGenerator().generate(info, ctx, allocation,
                    isReceipt, !isReceipt && printRetentions);
        }
    }

    private MAllocationHdr printableAllocation(UserInfo info, int allocationId, boolean isReceipt)
            throws AuthException, ModelException {
        if (allocationId <= 0) throw new ModelException("Identificador de comprobante inválido");
        MAllocationHdr allocation = new MAllocationHdr(info.getCtx(), allocationId, null);
        if (allocation.getID() != allocationId || allocation.getAD_Client_ID() != info.getClientID())
            throw new AuthException("Comprobante no disponible para el perfil");
        ClientOrgAuth.validate(info, allocation);
        String type = allocation.getAllocationType();
        if (isReceipt ? !Arrays.asList(X_C_AllocationHdr.ALLOCATIONTYPE_CustomerReceipt,
                X_C_AllocationHdr.ALLOCATIONTYPE_AdvancedCustomerReceipt).contains(type)
                : !Arrays.asList(X_C_AllocationHdr.ALLOCATIONTYPE_PaymentOrder,
                        X_C_AllocationHdr.ALLOCATIONTYPE_AdvancedPaymentOrder).contains(type))
            throw new ModelException("El comprobante no corresponde al formulario");
        if (!Arrays.asList("CO", "CL").contains(allocation.getDocStatus()))
            throw new ModelException("El comprobante no está completo o cerrado");
        return allocation;
    }

    /** Sólo comprobantes de venta vinculados a una imputación RC accesible. */
    private MInvoice receiptInvoice(UserInfo info, MAllocationHdr allocation, int invoiceId)
            throws AuthException, ModelException, SQLException {
        if (invoiceId <= 0) throw new ModelException("Identificador de comprobante inválido");
        MInvoice invoice = new MInvoice(info.getCtx(), invoiceId, null);
        if (invoice.getID() != invoiceId || invoice.getAD_Client_ID() != info.getClientID()
                || !invoice.isSOTrx())
            throw new AuthException("Comprobante de venta no disponible");
        ClientOrgAuth.validate(info, invoice);
        // CORE distingue el débito de la factura utilizada como crédito.
        String sql = "SELECT 1 FROM C_AllocationLine WHERE C_AllocationHdr_ID=? "
                + "AND AD_Client_ID=? AND IsActive='Y' AND (C_Invoice_ID=? OR C_Invoice_Credit_ID=?)";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, allocation.getID());
            ps.setInt(2, info.getClientID());
            ps.setInt(3, invoiceId);
            ps.setInt(4, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new AuthException("El comprobante no está vinculado al recibo");
            }
        }
        if (!Arrays.asList("CO", "CL").contains(invoice.getDocStatus()))
            throw new ModelException("El comprobante adicional no está completo o cerrado");
        return invoice;
    }

    public byte[] printReceiptInvoice(UserInfo info, int formId, int allocationId, int invoiceId)
            throws AuthException, SQLException, ModelException {
        if (!receipt(info, formId)) throw new AuthException("La impresión adicional corresponde a recibos de cliente");
        MAllocationHdr allocation = printableAllocation(info, allocationId, true);
        MInvoice invoice = receiptInvoice(info, allocation, invoiceId);
        Properties ctx = orgContext(info, invoice.getAD_Org_ID());
        try (ScopedCoreContext.Scope ignored = ScopedCoreContext.open(ctx)) {
            if (CalloutInvoiceExt.ComprobantesFiscalesActivos()
                    && MDocType.isFiscalDocType(invoice.getC_DocTypeTarget_ID()))
                throw new ModelException("El comprobante corresponde a impresión fiscal; consulte el circuito fiscal de Libertya");
            return new org.libertya.api.util.OprcReportGenerator().generateInvoice(info, ctx, invoice);
        }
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
            Timestamp date, boolean cash, int currencyId) throws SQLException, AuthException {
        MRole role = role(info);
        String tableName = cash ? "C_Cash" : "C_BankAccount";
        M_Table table = M_Table.get(info.getCtx(), tableName);
        List<Map<String, Object>> result = new ArrayList<>();
        if (!role.isTableAccess(table.getAD_Table_ID(), true) || !role.isClientAccess(info.getClientID(), false)) return result;
        String validation = cash ? model.getEfectivoLibroCajaSqlValidation()
                : model.getTransfCtaBancariaSqlValidation();
        validation = validation.replace("@Date@", date.toLocalDateTime().toLocalDate().toString())
                .replace("@C_Currency_ID@", Integer.toString(currencyId));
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
            if (cash) ps.setInt(3, currencyId);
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

    private List<MPOSPaymentMedium> receiptMedia(UserInfo info, int orgId, VOrdenPagoModel model, String tenderType, int currencyId)
            throws AuthException {
        if (!(model instanceof VOrdenCobroModel)) return Collections.emptyList();
        List<MPOSPaymentMedium> available = ((VOrdenCobroModel) model).getPaymentMediums(
                tenderType, currencyId);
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

    /** Los tipos soportados no dependen de C_POSPaymentMedium en una OP. */
    private enum PaymentKind {
        CASH("cash", MPOSPaymentMedium.TENDERTYPE_Cash, X_AD_Role.PAYMENTMEDIUM_Efectivo, false),
        TRANSFER("transfer", MPOSPaymentMedium.TENDERTYPE_DirectDeposit, X_AD_Role.PAYMENTMEDIUM_TransferenciaBancaria, false),
        CREDIT("credit", MPOSPaymentMedium.TENDERTYPE_CreditNote, X_AD_Role.PAYMENTMEDIUM_Credito, true),
        ADVANCE("advance", MPOSPaymentMedium.TENDERTYPE_AdvanceReceipt, X_AD_Role.PAYMENTMEDIUM_PagoAdelantado, true),
        CHECK("check", MPOSPaymentMedium.TENDERTYPE_Check, X_AD_Role.PAYMENTMEDIUM_Cheque, false),
        THIRD_PARTY_CHECK("third_party_check", null, X_AD_Role.PAYMENTMEDIUM_ChequeDeTerceros, false),
        CARD("card", MPOSPaymentMedium.TENDERTYPE_CreditCard, null, false),
        WITHHOLDING("withholding", MPOSPaymentMedium.TENDERTYPE_Retencion, null, false);

        final String key, tenderType, roleType;
        final boolean normalOnly;
        PaymentKind(String key, String tenderType, String roleType, boolean normalOnly) {
            this.key = key;
            this.tenderType = tenderType;
            this.roleType = roleType;
            this.normalOnly = normalOnly;
        }
    }

    private enum CreditSource {
        CREDIT("C_Invoice", "DocumentNo", "invoiceOpen(C_Invoice_ID, 0)"),
        PAYMENT("C_Payment", "DocumentNo", "paymentAvailable(C_Payment_ID)"),
        CASH("C_CashLine", "COALESCE(Description, '') || ' #' || C_CashLine_ID", "ABS(cashlineAvailable(C_CashLine_ID))");
        final String table, name, available;
        CreditSource(String table, String name, String available) {
            this.table = table;
            this.name = name;
            this.available = available;
        }
        String validation(VOrdenPagoModel model) {
            switch (this) {
                case CREDIT: return model.getCreditSqlValidation();
                case PAYMENT: return model.getPagoAdelantadoSqlValidation();
                case CASH: return model.getCashAnticipadoSqlValidation();
                default: throw new IllegalStateException();
            }
        }
    }

    private List<Map<String, Object>> creditSources(UserInfo info, int orgId, VOrdenPagoModel model, CreditSource source, int currencyId)
            throws AuthException, SQLException {
        List<Map<String, Object>> result = new ArrayList<>();
        MRole role = role(info);
        M_Table table = M_Table.get(info.getCtx(), source.table);
        if (!role.isTableAccess(table.getAD_Table_ID(), true) || !role.isClientAccess(info.getClientID(), false))
            return result;
        // Sólo valores de contexto validados. La cláusula proviene del modelo de CORE.
        String validation = source.validation(model)
                .replace("@C_BPartner_ID@", Integer.toString(model.getBPartner().getID()))
                .replace("@C_Currency_ID@", Integer.toString(currencyId))
                .replace("@PaymentRule@", model.getPaymentRule().replace("'", "''"));
        String sql = "SELECT " + source.table + "_ID, " + source.name + ", " + source.available
                + " FROM " + source.table + " WHERE AD_Client_ID=? AND AD_Org_ID=? AND IsActive='Y'"
                + " AND (" + validation + ") AND (" + RecordAccessFilter.where(role, table, source.table) + ")"
                + " ORDER BY " + source.table + "_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            ps.setInt(2, orgId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal available = rs.getBigDecimal(3);
                    if (available == null || available.signum() <= 0) continue;
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", rs.getInt(1));
                    item.put("name", rs.getString(2));
                    item.put("available", available);
                    result.add(item);
                }
            }
        }
        return result;
    }

    private void requireOption(List<Map<String, Object>> options, Integer id, String message) throws ModelException {
        if (id == null || options.stream().noneMatch(a -> id.equals(a.get("id"))))
            throw new ModelException(message);
    }

    /** Cuentas de cheque en cartera para RC; chequeras autorizadas para OP. */
    private List<Map<String, Object>> checkAccounts(UserInfo info, int orgId, VOrdenPagoModel model, boolean receipt, int currencyId)
            throws AuthException, SQLException {
        MRole role = role(info);
        String name = receipt ? "C_BankAccount" : "C_BankAccountDoc";
        M_Table table = M_Table.get(info.getCtx(), name);
        M_Table bankTable = M_Table.get(info.getCtx(), "C_BankAccount");
        List<Map<String, Object>> result = new ArrayList<>();
        if (!role.isTableAccess(table.getAD_Table_ID(), true) ||
                !role.isTableAccess(bankTable.getAD_Table_ID(), true) || !role.isClientAccess(info.getClientID(), false)) return result;
        String orgs = role.isOrgAccess(0, false) ? "0," + orgId : Integer.toString(orgId);
        String validation = model.getChequeChequeraSqlValidation()
                .replace("@C_Currency_ID@", Integer.toString(currencyId))
                .replace("@#AD_User_ID@", Integer.toString(info.getUserID()));
        String sql = "SELECT " + name + "_ID, " + (receipt ? "AccountNo" : "Name, CurrentNext, AllowManualCheckNo, StartNo, EndNo")
                + " FROM " + name + " WHERE AD_Client_ID=? AND AD_Org_ID IN (" + orgs + ") AND IsActive='Y'"
                + " AND (" + validation + ") AND (" + RecordAccessFilter.where(role, table, name) + ")";
        if (!receipt) sql += " AND EXISTS (SELECT 1 FROM C_BankAccount WHERE C_BankAccount_ID=C_BankAccountDoc.C_BankAccount_ID"
                + " AND AD_Client_ID=C_BankAccountDoc.AD_Client_ID AND AD_Org_ID IN (" + orgs + ") AND IsActive='Y'"
                + " AND (" + RecordAccessFilter.where(role, bankTable, "C_BankAccount") + "))";
        sql += " ORDER BY " + name + "_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", rs.getInt(1));
                    item.put("name", rs.getString(2));
                    if (!receipt) {
                        item.put("next_number", rs.getInt(3));
                        item.put("manual_number", "Y".equals(rs.getString(4)));
                        item.put("start_number", rs.getInt(5));
                        item.put("end_number", rs.getInt(6));
                    }
                    result.add(item);
                }
            }
        }
        return result;
    }

    private List<Map<String, Object>> checkBanks(UserInfo info, int orgId) throws AuthException, SQLException {
        MRole role = role(info);
        M_Table table = M_Table.get(info.getCtx(), "C_Bank");
        List<Map<String, Object>> result = new ArrayList<>();
        if (!role.isTableAccess(table.getAD_Table_ID(), true) || !role.isClientAccess(info.getClientID(), false)) return result;
        String sql = "SELECT C_Bank_ID, Name FROM C_Bank WHERE IsActive='Y' AND AD_Client_ID IN ("
                + (role.isClientAccess(0, false) ? "0," : "") + "?) AND AD_Org_ID IN ("
                + (role.isOrgAccess(0, false) ? "0," : "") + "?) AND ("
                + RecordAccessFilter.where(role, table, "C_Bank") + ") ORDER BY Name, C_Bank_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            ps.setInt(2, orgId);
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

    private List<Map<String, Object>> thirdPartyChecks(UserInfo info, int orgId, VOrdenPagoModel model, int currencyId)
            throws AuthException, SQLException {
        MRole role = role(info);
        M_Table table = M_Table.get(info.getCtx(), "C_Payment");
        M_Table bank = M_Table.get(info.getCtx(), "C_BankAccount");
        List<Map<String, Object>> result = new ArrayList<>();
        if (!role.isTableAccess(table.getAD_Table_ID(), true) || !role.isTableAccess(bank.getAD_Table_ID(), true) || !role.isClientAccess(info.getClientID(), false))
            return result;
        String validation = model.getChequeTerceroSqlValidation()
                .replace("@C_BankAccount_ID@", "0")
                .replace("@C_Currency_ID@", Integer.toString(currencyId));
        String bankValidation = model.getChequeTerceroCuentaSqlValidation()
                .replace("@C_Currency_ID@", Integer.toString(currencyId));
        String sql = "SELECT C_Payment_ID, DocumentNo, CheckNo, PayAmt, C_BankAccount_ID FROM C_Payment"
                + " WHERE AD_Client_ID=? AND AD_Org_ID=? AND IsActive='Y' AND (" + validation + ")"
                + " AND (" + RecordAccessFilter.where(role, table, "C_Payment") + ")"
                + " AND EXISTS (SELECT 1 FROM C_BankAccount WHERE C_BankAccount_ID=C_Payment.C_BankAccount_ID"
                + " AND AD_Client_ID=C_Payment.AD_Client_ID AND AD_Org_ID IN ("
                + (role.isOrgAccess(0, false) ? "0," : "") + orgId + ") AND IsActive='Y' AND (" + bankValidation
                + ") AND (" + RecordAccessFilter.where(role, bank, "C_BankAccount") + "))"
                + " ORDER BY DocumentNo, C_Payment_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            ps.setInt(2, orgId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal amount = rs.getBigDecimal(4);
                    if (amount == null || amount.signum() <= 0) continue;
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", rs.getInt(1));
                    item.put("name", rs.getString(2) + " — Cheque " + Objects.toString(rs.getString(3), ""));
                    item.put("available", amount);
                    item.put("account_id", rs.getInt(5));
                    result.add(item);
                }
            }
        }
        return result;
    }

    private List<Map<String, Object>> checkMediaOptions(VOrdenCobroModel model, List<MPOSPaymentMedium> media) {
        List<Map<String, Object>> result = mediumOptions(media);
        for (int i = 0; i < media.size(); i++) {
            MPOSPaymentMedium medium = media.get(i);
            Map<String, Object> item = result.get(i);
            item.put("normalized_bank", medium.isNormalizedBank());
            item.put("mandatory_bank", medium.isMandatoryBank());
            item.put("bank_id", medium.getC_Bank_ID());
            item.put("bank_name", medium.getBank() == null ? null : model.getBankName(medium.getBank()));
            item.put("check_deadline", medium.getCheckDeadLine());
        }
        return result;
    }

    private String boundedText(String value, int max, String field) throws ModelException {
        String text = value == null ? "" : value.trim();
        if (text.length() > max) throw new ModelException(field + ": longitud inválida");
        return text;
    }

    private Timestamp checkDate(String date) throws ModelException {
        try {
            return Timestamp.valueOf(LocalDate.parse(date).atStartOfDay());
        } catch (RuntimeException e) {
            throw new ModelException("Fecha de emisión o vencimiento del cheque inválida");
        }
    }

    private Map<String, Object> option(List<Map<String, Object>> list, Integer id, String message) throws ModelException {
        for (Map<String, Object> item : list)
            if (id != null && id.equals(item.get("id"))) return item;
        throw new ModelException(message);
    }

    private void simulateCheck(UserInfo info, int orgId, VOrdenPagoModel model, boolean receipt, PaymentMedium item,
            List<Map<String, Object>> accounts, List<Map<String, Object>> banks,
            List<MPOSPaymentMedium> configurations, Map<Integer, Integer> nextNumbers, Set<String> usedNumbers,
            int currencyId, BigDecimal rate)
            throws ModelException {
        Map<String, Object> account = option(accounts, item.account_id, "Chequera o cuenta de cheques no disponible");
        Timestamp issued = checkDate(item.date);
        Timestamp due = checkDate(item.due_date);
        if (due.before(issued)) throw new ModelException("El vencimiento no puede ser anterior a la emisión");
        String reference = boundedText(item.reference, 20, "Número de cheque");
        String payee = boundedText(item.payee, 60, "A la orden");
        String bankName = boundedText(item.bank_name, 255, "Banco");
        String taxId = boundedText(item.drawer_tax_id, 255, "CUIT librador");
        String description = boundedText(item.description, 255, "Descripción");
        if (receipt) {
            MPOSPaymentMedium medium = configurations.stream()
                    .filter(m -> Integer.valueOf(m.getID()).equals(item.payment_medium_id)).findFirst().orElse(null);
            if (medium == null) throw new ModelException("Seleccione un medio de cobro configurado");
            Integer bankId = null;
            VOrdenCobroModel receiptModel = (VOrdenCobroModel) model;
            if (medium.isNormalizedBank()) {
                bankId = medium.getC_Bank_ID() > 0 ? Integer.valueOf(medium.getC_Bank_ID()) : item.bank_id;
                bankName = bankId == null ? "" : (String) option(banks, bankId, "Banco no disponible").get("name");
            } else if (medium.getBank() != null && !medium.getBank().trim().isEmpty()) {
                bankName = receiptModel.getBankName(medium.getBank());
            }
            if (medium.isMandatoryBank() && (bankName == null || bankName.trim().isEmpty()))
                throw new ModelException("Seleccione o complete el banco del cheque");
            if (reference.isEmpty()) throw new ModelException("Complete el número de cheque");
            try {
                receiptModel.addCheck(medium, item.account_id, reference, item.amount, issued, due,
                        payee, bankName, taxId, description, model.getCampaignID(), model.getProjectID(), currencyId, bankId);
            } catch (Exception e) {
                throw new ModelException("Cheque inválido: " + org.openXpertya.util.Msg.parseTranslation(model.getCtx(),
                        e.getMessage() == null ? "Verifique la configuración del medio" : e.getMessage()));
            }
            return; // addCheck ya incorpora el medio.
        }

        String preference = MPreference.searchCustomPreferenceValue(VOrdenPagoModel.MIN_CHECK_DIFF_DAYS_PREFERENCE_NAME,
                info.getClientID(), orgId, info.getUserID(), true);
        if (preference != null && !preference.trim().isEmpty()) {
            int minDays;
            try { minDays = Integer.parseInt(preference.trim()); }
            catch (NumberFormatException e) { throw new ModelException("Preferencia de días mínimos de cheque inválida"); }
            if (org.openXpertya.util.TimeUtil.getDiffDays(issued, due) < minDays)
                throw new ModelException("El cheque requiere al menos " + minDays + " días entre emisión y vencimiento");
        }
        int next = nextNumbers.getOrDefault(item.account_id, (Integer) account.get("next_number"));
        if (!Boolean.TRUE.equals(account.get("manual_number"))) reference = Integer.toString(next);
        if (reference.isEmpty()) throw new ModelException("Complete el número de cheque");
        try {
            int number = Integer.parseInt(reference);
            int first = (Integer) account.get("start_number");
            int last = (Integer) account.get("end_number");
            if (number < first || (last > 0 && number > last))
                throw new ModelException("Número de cheque fuera del rango de la chequera");
            if (number == Integer.MAX_VALUE) throw new ModelException("Numeración de chequera agotada");
            nextNumbers.put(item.account_id, number + 1);
            // Los ceros a la izquierda no convierten un número en otro cheque.
            if (!usedNumbers.add(item.account_id + ":" + number)) throw new ModelException("Cheque repetido");
        } catch (NumberFormatException e) {
            // Swing permite talones manuales alfanuméricos; no avanzan numeración.
            if (!Boolean.TRUE.equals(account.get("manual_number")) ||
                    !usedNumbers.add(item.account_id + ":" + reference))
                throw new ModelException("Número de cheque inválido o repetido");
        }
        VOrdenPagoModel.MedioPagoCheque value = model.getNuevoMedioPagoCheque();
        value.chequera_ID = item.account_id;
        value.nroCheque = reference;
        value.importe = item.amount;
        value.fechaEm = issued;
        value.fechaPago = due;
        value.aLaOrden = payee;
        value.banco = bankName;
        value.cuitLibrador = taxId;
        value.descripcion = description;
        value.setCampaign(model.getCampaignID());
        value.setProject(model.getProjectID());
        value.setMonedaOriginalID(currencyId);
        value.exchangeRate = rate;
        model.addMedioPago(value);
    }

    private static class CardCatalog {
        final List<Map<String, Object>> media = new ArrayList<>();
        final List<Map<String, Object>> banks = new ArrayList<>();
        final Map<Integer, MPOSPaymentMedium> configured = new HashMap<>();
        final Map<Integer, Map<Integer, MEntidadFinancieraPlan>> plans = new HashMap<>();
        final Set<String> bankCodes = new HashSet<>();
    }

    private boolean cardRecordAuthorized(UserInfo info, int orgId, PO record) {
        if (record.getID() <= 0 || !record.isActive() || record.getAD_Client_ID() != info.getClientID()
                || (record.getAD_Org_ID() != 0 && record.getAD_Org_ID() != orgId)) return false;
        try {
            ClientOrgAuth.validate(info, record);
            return true;
        } catch (AuthException ignored) {
            return false;
        }
    }

    private CardCatalog cardCatalog(UserInfo info, int orgId, VOrdenCobroModel model,
            List<MPOSPaymentMedium> configurations) {
        CardCatalog catalog = new CardCatalog();
        ValueNamePair[] bankList = MRefList.getList(MPOSPaymentMedium.BANK_AD_Reference_ID, false);
        if (bankList != null) for (ValueNamePair bank : bankList) {
            Map<String, Object> option = new LinkedHashMap<>();
            option.put("value", bank.getValue());
            option.put("name", bank.getName());
            catalog.banks.add(option);
            catalog.bankCodes.add(bank.getValue());
        }
        for (MPOSPaymentMedium medium : configurations) {
            int entityId = medium.getM_EntidadFinanciera_ID();
            if (entityId <= 0) continue;
            MEntidadFinanciera entity = new MEntidadFinanciera(model.getCtx(), entityId, null);
            if (!cardRecordAuthorized(info, orgId, entity)) continue;
            Map<Integer, MEntidadFinancieraPlan> allowed = new LinkedHashMap<>();
            List<Map<String, Object>> planOptions = new ArrayList<>();
            List<MEntidadFinancieraPlan> available = model.getPlans(entityId);
            if (available != null) for (MEntidadFinancieraPlan plan : available) {
                if (plan.getM_EntidadFinanciera_ID() != entityId || plan.getCuotasPago() <= 0
                        || !cardRecordAuthorized(info, orgId, plan)) continue;
                Map<String, Object> option = new LinkedHashMap<>();
                option.put("id", plan.getID());
                option.put("name", plan.getName());
                option.put("installments", plan.getCuotasPago());
                MDiscountSchema schema = model.getDiscountFrom(plan);
                option.put("has_discount", schema != null);
                planOptions.add(option);
                allowed.put(plan.getID(), plan);
            }
            Map<String, Object> option = new LinkedHashMap<>();
            option.put("id", medium.getID());
            option.put("name", medium.getName());
            option.put("financial_entity_id", entityId);
            option.put("financial_entity_name", entity.getName());
            option.put("bank_code", medium.getBank());
            option.put("plans", planOptions);
            catalog.media.add(option);
            catalog.configured.put(medium.getID(), medium);
            catalog.plans.put(medium.getID(), allowed);
        }
        return catalog;
    }

    private void simulateCard(VOrdenCobroModel model, CardCatalog catalog, PaymentMedium item, int currencyId)
            throws ModelException {
        MPOSPaymentMedium medium = catalog.configured.get(item.payment_medium_id);
        if (medium == null) throw new ModelException("Medio de cobro con tarjeta no disponible");
        MEntidadFinancieraPlan plan = catalog.plans.get(medium.getID()).get(item.plan_id);
        if (plan == null) throw new ModelException("Plan de tarjeta no disponible");
        String bank = boundedText(item.card_bank_code, 255, "Banco");
        String fixedBank = medium.getBank();
        if (fixedBank != null && !fixedBank.trim().isEmpty()) {
            if (!bank.isEmpty() && !fixedBank.equals(bank)) throw new ModelException("Banco no habilitado para el medio");
            bank = fixedBank;
        }
        if (!catalog.bankCodes.contains(bank) || bank.isEmpty()) throw new ModelException("Seleccione un banco válido");
        String last4 = boundedText(item.card_last4, 4, "Últimos cuatro dígitos");
        if (!last4.isEmpty() && !last4.matches("[0-9]{4}"))
            throw new ModelException("Indique únicamente los últimos cuatro dígitos de la tarjeta");
        String coupon = boundedText(item.reference, 30, "Cupón");
        String batch = boundedText(item.coupon_batch, 30, "Lote");
        int installments = plan.getCuotasPago();
        BigDecimal installmentAmount = item.amount.divide(BigDecimal.valueOf(installments), 10, RoundingMode.HALF_UP);
        try {
            selectReceiptDiscount(model, model.getDiscountFrom(plan));
            model.addCreditCard(medium, plan, last4, coupon, item.amount, bank, installments, installmentAmount,
                    model.getCampaignID(), model.getProjectID(), currencyId, batch);
        } catch (Exception e) {
            throw new ModelException("No se pudo simular el cobro con tarjeta");
        }
    }

    /** Dimensiones comunes de la operación, no asignaciones independientes por medio. */
    private enum PaymentDimension {
        CAMPAIGN("campaigns", "C_Campaign", MAcctSchemaElement.ELEMENTTYPE_Campaign),
        PROJECT("projects", "C_Project", MAcctSchemaElement.ELEMENTTYPE_Project);

        final String key, table, element;
        PaymentDimension(String key, String table, String element) {
            this.key = key;
            this.table = table;
            this.element = element;
        }
    }

    private Map<String, List<Map<String, Object>>> paymentDimensions(UserInfo info, int orgId,
            VOrdenPagoModel model) throws AuthException, SQLException {
        Map<String, List<Map<String, Object>>> result = new LinkedHashMap<>();
        // Igual que Login.getSchemaInfo: esquema principal de la compañía y elementos activos.
        MAcctSchema schema = MClient.get(model.getCtx(), info.getClientID()).getAcctSchema();
        if (schema == null) return result;
        MRole role = role(info);
        for (PaymentDimension dimension : PaymentDimension.values()) {
            MAcctSchemaElement element = schema.getAcctSchemaElement(dimension.element);
            if (element == null || !element.isActive()) continue;
            List<Map<String, Object>> options = new ArrayList<>();
            result.put(dimension.key, options);
            M_Table table = M_Table.get(info.getCtx(), dimension.table);
            if (!role.isTableAccess(table.getAD_Table_ID(), true) || !role.isClientAccess(info.getClientID(), false))
                continue;
            // Referencias de tabla como en ZK, acotadas al contexto operativo de OP/RC.
            String sql = "SELECT " + dimension.table + "_ID, Name FROM " + dimension.table
                    + " WHERE AD_Client_ID=? AND AD_Org_ID IN (" + (role.isOrgAccess(0, false) ? "0, " : "") + "?)"
                    + " AND IsActive='Y' AND (" + RecordAccessFilter.where(role, table, dimension.table)
                    + ") ORDER BY Name, " + dimension.table + "_ID";
            try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
                ps.setInt(1, info.getClientID());
                ps.setInt(2, orgId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("id", rs.getInt(1));
                        item.put("name", rs.getString(2));
                        options.add(item);
                    }
                }
            }
        }
        return result;
    }

    private int paymentDimensionId(Map<String, List<Map<String, Object>>> dimensions,
            PaymentDimension dimension, Integer requested) throws ModelException {
        if (requested == null || requested == 0) return 0;
        List<Map<String, Object>> options = dimensions.get(dimension.key);
        if (options == null) throw new ModelException("Dimensión contable no habilitada");
        requireOption(options, requested, dimension == PaymentDimension.CAMPAIGN
                ? "Campaña no disponible" : "Proyecto no disponible");
        return requested;
    }

    /**
     * Datos de entrada que CORE utiliza en doPreProcesar. En la simulación no
     * llamamos a ese método porque también administra la numeración del documento.
     */
    private static class SelectedInvoices {
        final Vector<Integer> ids = new Vector<>();
        final Vector<BigDecimal> amounts = new Vector<>();
        final Vector<BigDecimal> originalAmounts = new Vector<>();
        final Vector<VOrdenPagoModel.ResultItemFactura> rows = new Vector<>();

        SelectedInvoices(VOrdenPagoModel model) {
            for (Object entry : model.m_facturas) {
                VOrdenPagoModel.ResultItemFactura row = (VOrdenPagoModel.ResultItemFactura) entry;
                if (row.getManualAmtClientCurrency().signum() <= 0) continue;
                ids.add((Integer) row.getItem(model.m_facturasTableModel.getIdColIdx()));
                amounts.add(row.getManualAmtClientCurrency());
                originalAmounts.add(row.getManualAmount());
                rows.add(row);
            }
        }

        GeneratorRetenciones createGenerator(VOrdenPagoModel model, Timestamp date) {
            GeneratorRetenciones generator = new GeneratorRetenciones(model.getBPartner().getID(),
                    ids, amounts, model.getSumaTotalPagarFacturas(), model.isSOTrx(), date, model.getPaymentRule());
            generator.setTrxName(model.getTrxName());
            return generator;
        }
    }

    /** Permite recalcular las retenciones del generador original inicializado por doPreProcesar. */
    private static class PaymentFormModel extends VOrdenPagoModel {
        void recalculateWithholdings() {
            if (!isNormalPayment()) return;
            m_retenciones.clear();
            recalculateNetAmountNCFromCredits();
            calculateRetencions();
            m_retenciones = getGeneratorRetenciones().getRetenciones();
        }
    }

    /** Adaptador RC: preview en memoria y seguimiento de documentos adicionales al emitir. */
    private static class ReceiptPreviewModel extends VOrdenCobroModel {
        private GeneratorRetenciones previewGenerator;
        private boolean assumeDiscount;
        private UserInfo manualPosUser;
        private final List<MInvoice> additionalInvoices = new ArrayList<>();

        @Override
        protected void makeCustomDebitsCredits(Vector<MedioPago> pays) throws Exception {
            additionalInvoices.clear();
            super.makeCustomDebitsCredits(pays);
        }

        @Override
        protected MInvoice setDocType(MInvoice invoice, boolean credit) throws Exception {
            MInvoice result = super.setDocType(invoice, credit);
            if (manualPosUser != null) {
                // CORE resuelve clave, letra, organización y POS. Al optar por
                // un POS manual, no permitir elegir indirectamente un tipo de
                // documento fuera del alcance del perfil.
                MDocType type = new MDocType(getCtx(), result.getC_DocTypeTarget_ID(), getTrxName());
                if (type.getID() <= 0 || !type.isActive()
                        || type.getAD_Client_ID() != manualPosUser.getClientID())
                    throw new AuthException("Tipo de comprobante del punto de venta no disponible");
                ClientOrgAuth.validate(manualPosUser, type);
            }
            return result;
        }

        @Override
        protected MInvoice createCreditDebitInvoice(boolean credit) throws Exception {
            MInvoice invoice = super.createCreditDebitInvoice(credit);
            // CORE guarda este objeto y luego lo refresca. Conservar su identidad,
            // no calcular nuevamente los descuentos ni inferir por fecha/numeración.
            additionalInvoices.add(invoice);
            return invoice;
        }

        void assumeDiscount(boolean value) throws ModelException {
            if (isNormalPayment() && assumeDiscount != value) {
                // ReciboDeCliente.updateDiscounts elimina retenciones llamando a
                // removeRetencion, que vuelve a ejecutar updateDiscounts. Acotar
                // este caso recursivo hasta que CORE pueda corregirlo.
                if (m_retenciones.size() > 5)
                    throw new ModelException("Agregue los medios con descuentos antes de cargar más de cinco certificados de retención");
                setAssumeGeneralDiscountAdded(value);
                assumeDiscount = value;
            }
        }

        void prepare(SelectedInvoices selected, Timestamp date) {
            updateInvoicesModel(selected.ids, selected.amounts, selected.originalAmounts, selected.rows);
            updateAditionalInfo();
            previewGenerator = selected.createGenerator(this, date);
            m_retenciones = previewGenerator.getRetenciones();
        }

        @Override
        protected GeneratorRetenciones getGeneratorRetenciones() {
            // En emisión doPreProcesar inicializa el generador privado original de CORE.
            return previewGenerator != null ? previewGenerator : super.getGeneratorRetenciones();
        }
    }

    private List<Map<String, Object>> withholdingSchemas(UserInfo info, int orgId, VOrdenCobroModel model)
            throws AuthException, SQLException {
        MRole role = role(info);
        M_Table table = M_Table.get(info.getCtx(), "C_RetencionSchema");
        List<Map<String, Object>> result = new ArrayList<>();
        if (!role.isTableAccess(table.getAD_Table_ID(), true) || !role.isClientAccess(info.getClientID(), false))
            return result;
        String sql = "SELECT C_RetencionSchema_ID, Name FROM C_RetencionSchema WHERE IsActive='Y' AND AD_Client_ID=?"
                + " AND AD_Org_ID IN (" + (role.isOrgAccess(0, false) ? "0," : "") + "?) AND ("
                + model.getRetencionSqlValidation() + ") AND ("
                + RecordAccessFilter.where(role, table, "C_RetencionSchema") + ") ORDER BY Name, C_RetencionSchema_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            ps.setInt(2, orgId);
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

    private RetencionProcessor simulateWithholding(VOrdenCobroModel model, PaymentCatalog catalog, PaymentMedium item)
            throws ModelException {
        requireOption(catalog.withholdingSchemas, item.withholding_schema_id, "Esquema de retención no disponible");
        if (catalog.configurations.get(PaymentKind.WITHHOLDING).stream()
                .noneMatch(m -> Integer.valueOf(m.getID()).equals(item.payment_medium_id)))
            throw new ModelException("Seleccione un medio de cobro configurado para retenciones");
        String number = boundedText(item.reference, 60, "Número de retención");
        if (number.isEmpty()) throw new ModelException("Complete el número de retención");
        Timestamp date;
        try {
            date = Timestamp.valueOf(LocalDate.parse(item.date).atStartOfDay());
        } catch (RuntimeException e) {
            throw new ModelException("Fecha de retención inválida");
        }
        int previous = model.m_retenciones.size();
        try {
            // CORE crea el procesador de retención sufrida, no un MedioPago.
            model.addRetencion(item.withholding_schema_id, number, item.amount, date,
                    model.getProjectID(), model.getCampaignID());
            if (model.m_retenciones.size() != previous + 1)
                throw new ModelException("No se pudo incorporar la retención");
            RetencionProcessor processor = model.m_retenciones.get(previous);
            if (processor.getAmount() == null || processor.getAmount().compareTo(item.amount) != 0)
                throw new ModelException("CORE no aceptó el importe de la retención");
            return processor;
        } catch (Exception e) {
            throw new ModelException("Retención inválida: " + org.openXpertya.util.Msg.parseTranslation(model.getCtx(),
                    e.getMessage() == null ? "Verifique el esquema de retención" : e.getMessage()));
        }
    }

    private void selectReceiptDiscount(VOrdenCobroModel model, MDiscountSchema schema) throws ModelException {
        boolean applicable = schema != null && model.isPaymentMediumDiscountApplicable(schema.getDiscountContextType());
        model.updateGeneralDiscount(applicable ? schema : null);
        ((ReceiptPreviewModel) model).assumeDiscount(applicable);
    }

    private static class PaymentCatalog {
        Map<PaymentKind, List<MPOSPaymentMedium>> configurations;
        Map<String, PaymentKind> enabled;
        List<Map<String, Object>> cash, banks, credits, advances, cashAdvances, checks, checkBanks, thirdChecks;
        CardCatalog cards;
        List<Map<String, Object>> withholdingSchemas;
        Map<String, Object> options;
    }

    private List<Map<String, Object>> paymentCurrencies(UserInfo info, int orgId, VOrdenPagoModel model)
            throws SQLException, AuthException {
        List<Map<String, Object>> result = new ArrayList<>();
        Map<String, Object> company = new LinkedHashMap<>();
        company.put("id", model.C_Currency_ID);
        company.put("name", org.openXpertya.model.MCurrency.get(model.getCtx(), model.C_Currency_ID).getISO_Code());
        company.put("rate", "1");
        result.add(company);
        MRole role = role(info);
        M_Table table = M_Table.get(info.getCtx(), "C_Currency");
        if (!role.isTableAccess(table.getAD_Table_ID(), true)) return result;
        String sql = "SELECT C_Currency_ID, ISO_Code FROM C_Currency WHERE IsActive='Y' AND C_Currency_ID<>?"
                + " AND AD_Client_ID IN (0,?) AND AD_Org_ID IN (0,?) AND (" + model.getCurrencySqlValidation()
                + ") AND (" + RecordAccessFilter.where(role, table, "C_Currency") + ") ORDER BY ISO_Code";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, model.C_Currency_ID);
            ps.setInt(2, info.getClientID());
            ps.setInt(3, orgId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> option = new LinkedHashMap<>();
                    int id = rs.getInt(1);
                    option.put("id", id);
                    option.put("name", rs.getString(2));
                    BigDecimal rate = model.getTasaDelDia(id);
                    option.put("rate", rate == null ? null : rate.toPlainString());
                    result.add(option);
                }
            }
        }
        return result;
    }

    private PaymentCatalog paymentCatalog(UserInfo info, int orgId, Timestamp date, VOrdenPagoModel model, int currencyId)
            throws AuthException, SQLException {
        boolean receipt = model instanceof VOrdenCobroModel;
        String roleType = receipt ? null : role(info).getpaymentmedium();
        Map<PaymentKind, List<MPOSPaymentMedium>> configurations = new EnumMap<>(PaymentKind.class);
        Map<String, PaymentKind> enabled = new LinkedHashMap<>();
        for (PaymentKind kind : PaymentKind.values()) {
            if (receipt && kind == PaymentKind.THIRD_PARTY_CHECK) continue;
            if (!receipt && (kind == PaymentKind.CARD || kind == PaymentKind.WITHHOLDING)) continue;
            if (kind == PaymentKind.WITHHOLDING && currencyId != model.C_Currency_ID) continue;
            List<MPOSPaymentMedium> configured = receiptMedia(info, orgId, model, kind.tenderType, currencyId);
            configurations.put(kind, configured);
            if (kind.normalOnly && !model.isNormalPayment()) continue;
            if (receipt && configured.isEmpty()) continue;
            if (!receipt && roleType != null && !roleType.isEmpty() && !kind.roleType.equals(roleType)) continue;
            enabled.put(kind.key, kind);
        }
        List<Map<String, Object>> cash = paymentAccounts(info, orgId, model, date, true, currencyId);
        List<Map<String, Object>> banks = paymentAccounts(info, orgId, model, date, false, currencyId);
        List<Map<String, Object>> credits = enabled.containsKey("credit")
                ? creditSources(info, orgId, model, CreditSource.CREDIT, currencyId) : Collections.emptyList();
        List<Map<String, Object>> advances = enabled.containsKey("advance")
                ? creditSources(info, orgId, model, CreditSource.PAYMENT, currencyId) : Collections.emptyList();
        List<Map<String, Object>> cashAdvances = enabled.containsKey("advance") && currencyId == model.C_Currency_ID
                ? creditSources(info, orgId, model, CreditSource.CASH, currencyId) : Collections.emptyList();

        List<Map<String, Object>> checks = enabled.containsKey("check")
                ? checkAccounts(info, orgId, model, receipt, currencyId) : Collections.emptyList();
        List<Map<String, Object>> checkBanks = receipt && enabled.containsKey("check")
                ? checkBanks(info, orgId) : Collections.emptyList();
        List<Map<String, Object>> thirdChecks = enabled.containsKey("third_party_check")
                ? thirdPartyChecks(info, orgId, model, currencyId) : Collections.emptyList();
        CardCatalog cards = receipt && enabled.containsKey("card")
                ? cardCatalog(info, orgId, (VOrdenCobroModel) model, configurations.get(PaymentKind.CARD))
                : new CardCatalog();
        if (cards.media.isEmpty()) enabled.remove("card");
        List<Map<String, Object>> withholdingSchemas = enabled.containsKey("withholding")
                ? withholdingSchemas(info, orgId, (VOrdenCobroModel) model) : Collections.emptyList();
        if (withholdingSchemas.isEmpty()) enabled.remove("withholding");
        Map<String, Object> options = new LinkedHashMap<>();
        options.put("available_types", new ArrayList<>(enabled.keySet()));
        options.put("currency_id", currencyId);
        options.put("cash_accounts", cash);
        options.put("bank_accounts", banks);
        options.put("cash_media", mediumOptions(configurations.get(PaymentKind.CASH)));
        options.put("transfer_media", mediumOptions(configurations.get(PaymentKind.TRANSFER)));
        options.put("credit_media", mediumOptions(configurations.get(PaymentKind.CREDIT)));
        options.put("advance_media", mediumOptions(configurations.get(PaymentKind.ADVANCE)));
        options.put("credit_sources", credits);
        options.put("advance_payment_sources", advances);
        options.put("advance_cash_sources", cashAdvances);
        options.put("check_accounts", checks);
        options.put("check_banks", checkBanks);
        options.put("check_media", receipt ? checkMediaOptions((VOrdenCobroModel) model, configurations.get(PaymentKind.CHECK)) : Collections.emptyList());
        options.put("third_party_check_sources", thirdChecks);
        if (receipt) {
            options.put("card_media", cards.media);
            options.put("card_banks", cards.banks);
            options.put("withholding_media", mediumOptions(configurations.getOrDefault(PaymentKind.WITHHOLDING, Collections.emptyList())));
            options.put("withholding_schemas", withholdingSchemas);
        }
        PaymentCatalog catalog = new PaymentCatalog();
        catalog.enabled = enabled;
        catalog.configurations = configurations;
        catalog.cash = cash;
        catalog.banks = banks;
        catalog.credits = credits;
        catalog.advances = advances;
        catalog.cashAdvances = cashAdvances;
        catalog.checks = checks;
        catalog.checkBanks = checkBanks;
        catalog.thirdChecks = thirdChecks;
        catalog.cards = cards;
        catalog.withholdingSchemas = withholdingSchemas;
        catalog.options = options;
        return catalog;
    }

    private BigDecimal paymentRate(VOrdenPagoModel model, int currencyId, PaymentMedium item,
            PaymentKind kind, boolean receipt) throws ModelException {
        boolean manualAllowed = kind == PaymentKind.CASH || kind == PaymentKind.TRANSFER
                || (kind == PaymentKind.CHECK && !receipt);
        if (item.exchange_rate != null && (currencyId == model.C_Currency_ID || !manualAllowed
                || !validAmount(item.exchange_rate) || item.exchange_rate.signum() <= 0))
            throw new ModelException("Tasa manual no válida para el medio de pago seleccionado");
        if (currencyId == model.C_Currency_ID || kind == PaymentKind.ADVANCE) return null;
        BigDecimal rate = item.exchange_rate == null ? model.getTasaDelDia(currencyId) : item.exchange_rate;
        if (rate == null || rate.signum() <= 0)
            throw new ModelException("No hay tasa de cambio para la moneda del medio a la fecha de la operación");
        // Los demás tipos utilizan la conversión original del modelo (no modificar su tasa).
        return manualAllowed ? rate : null;
    }

    private void previewPayments(UserInfo info, int orgId, Timestamp date, VOrdenPagoModel model,
            List<PaymentMedium> media, Integer campaignId, Integer projectId, Integer requestedCurrency, Map<String, Object> result,
            boolean issuing, ExchangeResolution exchangeResolution, PaymentMedium suggestion)
            throws AuthException, SQLException, ModelException {
        boolean receipt = model instanceof VOrdenCobroModel;
        SelectedInvoices selectedInvoices = new SelectedInvoices(model);
        if (!issuing && receipt && model.getSumaTotalPagarFacturas().signum() > 0)
            ((ReceiptPreviewModel) model).prepare(selectedInvoices, date);
        // En RC Swing resuelve la diferencia antes de ingresar medios. En OP, con
        // anticipos, el cálculo definitivo se hace después de agregar los medios.
        if (receipt && model.isNormalPayment())
            configureExchange(info, model, exchangeResolution, result);
        GeneratorRetenciones automatic = !issuing && !receipt && model.isNormalPayment() && model.getSumaTotalPagarFacturas().signum() > 0
                ? selectedInvoices.createGenerator(model, date) : null;
        if (media.size() > 100) throw new ModelException("Demasiados medios de pago");
        if ((!media.isEmpty() || suggestion != null) && model.getSumaTotalPagarFacturas().signum() <= 0)
            throw new ModelException("Seleccione un importe a pagar o cobrar");
        Map<String, List<Map<String, Object>>> dimensions = paymentDimensions(info, orgId, model);
        model.setCampaignID(paymentDimensionId(dimensions, PaymentDimension.CAMPAIGN, campaignId));
        model.setProjectID(paymentDimensionId(dimensions, PaymentDimension.PROJECT, projectId));
        List<Map<String, Object>> currencies = paymentCurrencies(info, orgId, model);
        int selectedCurrency = requestedCurrency == null ? model.C_Currency_ID : requestedCurrency;
        requireOption(currencies, selectedCurrency, "Moneda de pago no disponible");
        // Consultar sólo la moneda del editor y las de medios ya presentes, preservando su orden.
        Set<Integer> currencyIds = new LinkedHashSet<>();
        currencyIds.add(selectedCurrency);
        for (PaymentMedium item : media) {
            if (item == null) throw new ModelException("Medio de pago inválido");
            int id = item.currency_id == null ? model.C_Currency_ID : item.currency_id;
            requireOption(currencies, id, "Moneda del medio de pago no disponible");
            currencyIds.add(id);
        }
        Map<Integer, PaymentCatalog> catalogs = new LinkedHashMap<>();
        for (int id : currencyIds) catalogs.put(id, paymentCatalog(info, orgId, date, model, id));
        Map<Integer, Integer> nextCheckNumbers = new HashMap<>();
        Set<String> usedCheckNumbers = new HashSet<>();
        Set<Integer> usedPayments = new HashSet<>();
        Set<Integer> usedCredits = new HashSet<>();
        Set<Integer> usedCashAdvances = new HashSet<>();
        Set<String> usedWithholdings = new HashSet<>();
        Map<Integer, RetencionProcessor> manualWithholdings = new HashMap<>();
        int inputIndex = -1;

        for (PaymentMedium item : media) {
            inputIndex++;
            if (item == null) throw new ModelException("Medio de pago inválido");
            int currencyId = item.currency_id == null ? model.C_Currency_ID : item.currency_id;
            PaymentCatalog catalog = catalogs.get(currencyId);
            if (catalog == null) throw new ModelException("Moneda del medio no disponible");
            PaymentKind kind = catalog.enabled.get(item.type);
            if (kind == null || !validAmount(item.amount) || item.amount.signum() <= 0)
                throw new ModelException("Medio de pago no habilitado o importe inválido");
            BigDecimal rate = paymentRate(model, currencyId, item, kind, receipt);
            if (receipt && kind != PaymentKind.CARD && kind != PaymentKind.WITHHOLDING) {
                VOrdenCobroModel rc = (VOrdenCobroModel) model;
                MPOSPaymentMedium configured = catalog.configurations.get(kind).stream()
                        .filter(m -> Integer.valueOf(m.getID()).equals(item.payment_medium_id)).findFirst().orElse(null);
                if (configured == null) throw new ModelException("Seleccione un medio de cobro configurado");
                selectReceiptDiscount(rc, rc.getDiscountFrom(configured));
            }
            VOrdenPagoModel.MedioPago payment;
            switch (kind) {
                case WITHHOLDING: {
                    if (!usedWithholdings.add(item.withholding_schema_id + ":" + (item.reference == null ? "" : item.reference.trim())))
                        throw new ModelException("Certificado de retención repetido");
                    selectReceiptDiscount((VOrdenCobroModel) model, null);
                    manualWithholdings.put(inputIndex, simulateWithholding((VOrdenCobroModel) model, catalog, item));
                    continue;
                }
                case CASH: {
                    requireOption(catalog.cash, item.account_id, "Caja no disponible");
                    VOrdenPagoModel.MedioPagoEfectivo value = model.getNuevoMedioPagoEfectivo();
                    value.libroCaja_ID = item.account_id;
                    value.importe = item.amount;
                    payment = value;
                    break;
                }
                case TRANSFER: {
                    requireOption(catalog.banks, item.account_id, "Cuenta bancaria no disponible");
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
                    break;
                }
                case CREDIT: {
                    if (!usedCredits.add(item.source_id)) throw new ModelException("Nota de crédito repetida; edite el medio existente");
                    Map<String, Object> source = option(catalog.credits, item.source_id, "Nota de crédito no disponible");
                    if (item.amount.compareTo((BigDecimal) source.get("available")) > 0)
                        throw new ModelException("Importe superior al saldo de la nota de crédito");
                    VOrdenPagoModel.MedioPagoCredito value = model.getNuevoMedioPagoCredito();
                    value.setMonedaOriginalID(currencyId);
                    value.setC_invoice_ID(item.source_id);
                    BigDecimal available = model.getCreditAvailableAmt(item.source_id);
                    if (available == null) throw new ModelException("No se pudo recuperar el saldo de la nota de crédito");
                    value.setAvailableAmt(available);
                    value.setImporte(item.amount);
                    try {
                        value.validate();
                    } catch (Exception e) {
                        throw new ModelException("Nota de crédito inválida: " + org.openXpertya.util.Msg.parseTranslation(model.getCtx(), e.getMessage() == null ? "No se pudo validar el medio" : e.getMessage()));
                    }
                    payment = value;
                    break;
                }
                case CHECK: {
                    simulateCheck(info, orgId, model, receipt, item, catalog.checks, catalog.checkBanks,
                            catalog.configurations.get(kind), nextCheckNumbers, usedCheckNumbers, currencyId, rate);
                    continue;
                }
                case CARD: {
                    simulateCard((VOrdenCobroModel) model, catalog.cards, item, currencyId);
                    continue; // CORE ya incorpora la tarjeta.
                }
                case THIRD_PARTY_CHECK: {
                    Map<String, Object> source = option(catalog.thirdChecks, item.source_id, "Cheque de tercero no disponible");
                    BigDecimal amount = (BigDecimal) source.get("available");
                    if (amount == null || amount.compareTo(item.amount) != 0)
                        throw new ModelException("El cheque de tercero debe aplicarse por su importe completo");
                    if (!usedPayments.add(item.source_id)) throw new ModelException("Pago o cheque repetido");
                    String description = boundedText(item.description, 255, "Descripción");
                    try {
                        model.addChequeTercero(item.source_id, amount, description, currencyId);
                    } catch (Exception e) {
                        throw new ModelException("Cheque de tercero inválido");
                    }
                    continue; // CORE ya agrega el cheque.
                }
                case ADVANCE: {
                    boolean isCash = "cash".equals(item.source_kind);
                    if (!isCash && !"payment".equals(item.source_kind))
                        throw new ModelException("Seleccione origen del anticipo");
                    Map<String, Object> source = option(isCash ? catalog.cashAdvances : catalog.advances, item.source_id, "Anticipo no disponible");
                    if (item.amount.compareTo((BigDecimal) source.get("available")) > 0)
                        throw new ModelException("Importe superior al saldo del anticipo");
                    if (isCash && !usedCashAdvances.add(item.source_id)) throw new ModelException("Anticipo de caja repetido; edite el medio existente");
                    if (!isCash && !usedPayments.add(item.source_id)) throw new ModelException("Pago o cheque repetido");
                    try {
                        payment = model.addPagoAdelantado(item.source_id, item.amount, isCash, currencyId);
                        if (currencyId != model.C_Currency_ID && (payment.exchangeRate == null || payment.exchangeRate.signum() <= 0))
                            throw new ModelException("No se pudo determinar la tasa histórica del anticipo");
                    } catch (Exception e) {
                        throw new ModelException("Anticipo inválido: " + org.openXpertya.util.Msg.parseTranslation(model.getCtx(), e.getMessage()));
                    }
                    break;
                }
                default: throw new ModelException("Medio de pago no implementado");
            }
            payment.setMonedaOriginalID(currencyId);
            if (kind != PaymentKind.ADVANCE && rate != null) payment.exchangeRate = rate;
            // Los anticipos y cheques de terceros son documentos preexistentes:
            // Swing no les cambia dimensiones individuales al aplicarlos.
            if (kind != PaymentKind.ADVANCE) {
                payment.setCampaign(model.getCampaignID());
                payment.setProject(model.getProjectID());
            }
            if (receipt) {
                MPOSPaymentMedium medium = catalog.configurations.get(kind).stream()
                        .filter(m -> Integer.valueOf(m.getID()).equals(item.payment_medium_id))
                        .findFirst().orElse(null);
                if (medium == null) throw new ModelException("Seleccione un medio de cobro configurado");
                payment.setPaymentMedium(medium);
                payment.setDiscountSchemaToApply(((VOrdenCobroModel) model).getCurrentGeneralDiscount());
            }
            if (payment.getImporte() == null) throw new ModelException("No se pudo convertir el medio de pago a la moneda de la compañía");
            model.addMedioPago(payment);
        }
        if (receipt && !media.isEmpty()) selectReceiptDiscount((VOrdenCobroModel) model, null);
        if (automatic != null) {
            // Igualmente que calculateRetencions de CORE, considerar todas las NC aplicadas.
            model.recalculateNetAmountNCFromCredits();
            automatic.evaluarRetencionPorLineaFC(model.getNetAmountNC());
            model.m_retenciones = automatic.getRetenciones();
        }
        if (issuing && !receipt && model.isNormalPayment() && !usedCredits.isEmpty())
            ((PaymentFormModel) model).recalculateWithholdings();
        if (!receipt && model.isNormalPayment())
            configureExchange(info, model, exchangeResolution, result);
        List<Map<String, Object>> automaticWithholdings = new ArrayList<>();
        if (!receipt) for (RetencionProcessor processor : model.m_retenciones) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("name", processor.getRetencionSchemaName());
            detail.put("amount", processor.getAmount());
            automaticWithholdings.add(detail);
        }
        result.put("automatic_withholdings", automaticWithholdings);
        result.put("withholding_total", model.getSumaRetenciones());
        Map<Integer, Map<String, Object>> optionsByCurrency = new LinkedHashMap<>();
        for (Map.Entry<Integer, PaymentCatalog> entry : catalogs.entrySet())
            optionsByCurrency.put(entry.getKey(), entry.getValue().options);
        Map<String, Object> options = catalogs.get(selectedCurrency).options;
        options.put("dimensions", dimensions);
        result.put("payment_options", options);
        result.put("payment_options_by_currency", optionsByCurrency);
        result.put("payment_currencies", currencies);
        List<Map<String, Object>> details = new ArrayList<>();
        int paymentIndex = 0;
        for (int i = 0; i < media.size(); i++) {
            RetencionProcessor withholding = manualWithholdings.get(i);
            if (withholding != null) {
                Map<String, Object> detail = new LinkedHashMap<>();
                detail.put("currency_id", model.C_Currency_ID);
                detail.put("company_amount", withholding.getAmount());
                detail.put("exchange_rate", null);
                details.add(detail);
                continue;
            }
            VOrdenPagoModel.MedioPago payment = model.getMedioPago(paymentIndex++);
            BigDecimal converted = payment.getImporte();
            if (converted == null) throw new ModelException("No se pudo convertir el medio a la moneda de la compañía");
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("currency_id", payment.getMonedaOriginalID());
            detail.put("company_amount", converted);
            BigDecimal rate = payment.exchangeRate;
            if (rate == null && payment.getMonedaOriginalID() != model.C_Currency_ID)
                rate = model.getTasaDelDia(payment.getMonedaOriginalID());
            detail.put("exchange_rate", rate == null ? null : rate.toPlainString());
            details.add(detail);
        }
        result.put("payment_details", details);
        result.put("payment_total", model.getSumaMediosPago());
        result.put("payment_balance", model.getSaldoMediosPago());
        if (receipt) {
            result.put("payment_discounts", ((VOrdenCobroModel) model).getSumaDescuentos());
            result.put("overdue_charge", ((VOrdenCobroModel) model).getOrgCharge());
        }
        if (suggestion != null)
            result.put("payment_suggestion", suggestAmount(model, catalogs.get(selectedCurrency), selectedCurrency,
                    suggestion, usedCredits, usedPayments, usedCashAdvances));
    }

    /**
     * Sólo sobre el modelo efímero de preview. La interfaz envía los medios ya
     * aceptados (sin el que se está editando). No agrega el candidato ni reserva
     * numeración; el preview normal vuelve a validar al guardarlo.
     */
    private Map<String, Object> suggestAmount(VOrdenPagoModel model, PaymentCatalog catalog, int currencyId,
            PaymentMedium candidate, Set<Integer> usedCredits, Set<Integer> usedPayments, Set<Integer> usedCashAdvances)
            throws ModelException {
        boolean receipt = model instanceof VOrdenCobroModel;
        PaymentKind kind = catalog.enabled.get(candidate.type);
        if (kind == null || kind == PaymentKind.THIRD_PARTY_CHECK || kind == PaymentKind.WITHHOLDING
                || (candidate.currency_id != null && candidate.currency_id != currencyId))
            throw new ModelException("El medio no admite una sugerencia de saldo");
        BigDecimal rate = paymentRate(model, currencyId, candidate, kind, receipt);
        BigDecimal available = null;
        if (kind == PaymentKind.CREDIT) {
            Map<String, Object> source = option(catalog.credits, candidate.source_id, "Seleccione una nota de crédito disponible");
            if (usedCredits.contains(candidate.source_id)) throw new ModelException("Nota de crédito ya aplicada");
            available = (BigDecimal) source.get("available");
        } else if (kind == PaymentKind.ADVANCE) {
            boolean cash = "cash".equals(candidate.source_kind);
            if (!cash && !"payment".equals(candidate.source_kind))
                throw new ModelException("Seleccione el origen del anticipo");
            Map<String, Object> source = option(cash ? catalog.cashAdvances : catalog.advances,
                    candidate.source_id, "Seleccione un anticipo disponible");
            if ((cash ? usedCashAdvances : usedPayments).contains(candidate.source_id))
                throw new ModelException("Anticipo ya aplicado");
            available = (BigDecimal) source.get("available");
            if (!cash && currencyId != model.C_Currency_ID)
                rate = model.getTasaAnticipo(candidate.source_id, currencyId);
        }
        if (receipt) {
            VOrdenCobroModel rc = (VOrdenCobroModel) model;
            MDiscountSchema schema;
            if (kind == PaymentKind.CARD) {
                MPOSPaymentMedium medium = catalog.cards.configured.get(candidate.payment_medium_id);
                MEntidadFinancieraPlan plan = medium == null ? null :
                        catalog.cards.plans.get(medium.getID()).get(candidate.plan_id);
                if (plan == null) throw new ModelException("Seleccione un medio de cobro y plan vigentes");
                schema = rc.getDiscountFrom(plan);
            } else {
                MPOSPaymentMedium medium = catalog.configurations.get(kind).stream()
                        .filter(m -> Integer.valueOf(m.getID()).equals(candidate.payment_medium_id)).findFirst().orElse(null);
                if (medium == null) throw new ModelException("Seleccione un medio de cobro configurado");
                schema = rc.getDiscountFrom(medium);
            }
            // Mismo criterio de Swing al cambiar el medio/plan: CORE decide
            // prioridades de descuento, no un porcentaje calculado por REST.
            selectReceiptDiscount(rc, schema);
        }
        BigDecimal balance = model.getSaldoMediosPago();
        if (receipt) {
            VOrdenCobroModel rc = (VOrdenCobroModel) model;
            MDiscountSchema applied = rc.getCurrentGeneralDiscount();
            if (applied != null && model.isNormalPayment())
                balance = rc.getToPayAmount(applied);
        }
        if (balance == null) throw new ModelException("No se pudo calcular el saldo");
        int precision = org.openXpertya.model.MCurrency.getStdPrecision(model.getCtx(), currencyId);
        if (precision < 0 || precision > 8) throw new ModelException("Precisión de moneda no soportada");
        BigDecimal amount = balance.max(BigDecimal.ZERO);
        if (currencyId != model.C_Currency_ID) {
            if (rate == null && kind != PaymentKind.ADVANCE) rate = model.getTasaDelDia(currencyId);
            if (rate == null || rate.signum() <= 0)
                throw new ModelException("No se pudo determinar la tasa aplicable al medio");
            amount = amount.divide(rate, precision, RoundingMode.HALF_UP);
        } else {
            amount = amount.setScale(precision, RoundingMode.HALF_UP);
        }
        if (available != null && amount.compareTo(available) > 0)
            amount = available.max(BigDecimal.ZERO).setScale(precision, RoundingMode.DOWN);
        if (!validAmount(amount)) throw new ModelException("Importe sugerido fuera de rango");
        Map<String, Object> suggestion = new LinkedHashMap<>();
        suggestion.put("currency_id", currencyId);
        suggestion.put("amount", amount.toPlainString());
        suggestion.put("exchange_rate", rate == null ? null : rate.toPlainString());
        return suggestion;
    }

    private void applyDocumentExchangeRate(VOrdenPagoModel model, DocumentExchangeRate requested)
            throws ModelException {
        // actualizarFacturas ya propone la tasa del día y determina la moneda aplicable.
        if (requested == null) return;
        if (requested.currency_id == null || requested.currency_id <= 0
                || requested.currency_id != model.getExchangeRateCurrencyID()
                || requested.currency_id == model.C_Currency_ID)
            throw new ModelException("La tasa indicada no corresponde a la moneda del comprobante");
        if (!validAmount(requested.rate) || requested.rate.signum() <= 0)
            throw new ModelException("La tasa de cambio debe ser positiva");
        model.setExchangeRateComprobante(requested.rate);
        model.setExchangeRateManual(true);
        // Los importes se aplican posteriormente por los métodos de selección de CORE.
    }

    private Map<String, Object> documentExchangeRate(VOrdenPagoModel model) {
        int currency = model.getExchangeRateCurrencyID();
        if (currency <= 0 || currency == model.C_Currency_ID) return null;
        Map<String, Object> rate = new LinkedHashMap<>();
        rate.put("currency_id", currency);
        rate.put("currency", org.openXpertya.model.MCurrency.get(model.getCtx(), currency).getISO_Code());
        rate.put("rate", model.getExchangeRateComprobante() == null ? null : model.getExchangeRateComprobante().toPlainString());
        rate.put("manual", model.isExchangeRateManual());
        return rate;
    }

    /**
     * Equivalente a la decisión Emitir/Incluir de Swing. No genera documentos
     * durante la simulación: sólo configura el modelo y su POCRGenerator.
     */
    private void configureExchange(UserInfo info, VOrdenPagoModel model, ExchangeResolution resolution,
            Map<String, Object> result) throws AuthException, ModelException {
        boolean receipt = model.isSOTrx();
        if (receipt) model.calculateExchangeDifferenceValues();
        else model.calculateExchangeDifferenceValuesPurchases();
        BigDecimal difference = model.getExchangeDifference();
        if (difference == null) difference = BigDecimal.ZERO;
        result.put("exchange_difference", difference);
        boolean required = difference.signum() != 0 && (!receipt || model.isAdjustmentClause());
        Map<String, Object> options = new LinkedHashMap<>();
        options.put("required", required);
        options.put("amount", difference);
        options.put("percent", model.getExchangeDifferencePercent());
        options.put("amount_limit", model.getExchangeDifferenceLimit());
        options.put("percent_limit", model.getExchangeDifferencePercentLimit());
        options.put("suggested_emit", required && (receipt ? model.shouldEmit() : model.shouldEmitPurchases()));
        List<Map<String, Object>> types = new ArrayList<>();
        if (required && receipt) {
            for (KeyNamePair pair : AllocationGenerator.getExchangeDifDocTypes(model.getCtx(), difference.signum() < 0,
                    model.getBPartner())) {
                MDocType type = MDocType.get(model.getCtx(), pair.getKey());
                if (type == null || type.getID() != pair.getKey()) continue;
                try {
                    ClientOrgAuth.validate(info, type);
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", pair.getKey());
                    item.put("name", pair.getName());
                    types.add(item);
                } catch (AuthException ignored) {
                    // No ofrecer tipos de documento no autorizados.
                }
            }
        }
        options.put("document_types", types);
        boolean confirmed = !required || (resolution != null && resolution.amount != null
                && resolution.amount.compareTo(difference) == 0 && resolution.emit != null && resolution.include != null);
        boolean emit = false, include = false;
        int typeId = 0;
        if (required && confirmed) {
            emit = Boolean.TRUE.equals(resolution.emit);
            include = Boolean.TRUE.equals(resolution.include);
            if (include && !emit) throw new ModelException("Para incluir la diferencia de cambio es necesario emitirla");
            typeId = resolution.document_type_id == null ? 0 : resolution.document_type_id;
            if (typeId != 0 && (!receipt || !emit))
                throw new ModelException("El tipo de documento de diferencia de cambio sólo se admite al emitir en RC");
            if (typeId != 0) requireOption(types, typeId, "Tipo de documento de diferencia de cambio no disponible");
        }
        model.setCintoloEmit(emit);
        model.setCintoloInclude(include);
        model.setCintoloExchangeDifDocTypeID(typeId);
        options.put("confirmed", confirmed);
        options.put("emit", emit);
        options.put("include", include);
        options.put("document_type_id", typeId);
        result.put("exchange_options", options);
    }

    /**
     * Reproduce sólo el umbral de admisibilidad previo a reservar numeración;
     * la creación del ajuste y la validación definitiva quedan en doPostProcesar.
     */
    private BigDecimal permittedBalance(UserInfo info, int orgId, VOrdenPagoModel model, BigDecimal balance)
            throws AuthException {
        BigDecimal limit = BigDecimal.ZERO;
        try {
            String value = MPreference.GetCustomPreferenceValue("AllowExchangeDifference");
            if (value != null) limit = new BigDecimal(value).max(BigDecimal.ZERO);
        } catch (NumberFormatException ignored) {
            // Configuración inválida: no conceder tolerancia.
        }
        if (model.isSOTrx() && model.isNormalPayment()) {
            // CORE utiliza el primer esquema activo; no autorizar un ajuste de otra compañía/organización.
            int id = DB.getSQLValue((String) null,
                    "SELECT C_Cintolo_Exchange_Dif_Settings_ID FROM C_Cintolo_Exchange_Dif_Settings WHERE IsActive='Y'");
            if (id > 0) {
                MCintoloExchangeDifSettings settings = new MCintoloExchangeDifSettings(model.getCtx(), id, null);
                if (settings.getUmbral_Ajuste_Aut() == null || balance.compareTo(settings.getUmbral_Ajuste_Aut()) > 0)
                    return limit;
                // CORE ajustará automáticamente incluso cuando la tolerancia general alcance.
                if (!canWriteTable(info, orgId, "C_Payment")) return BigDecimal.valueOf(-1);
                if ((settings.getAD_Client_ID() == 0 || settings.getAD_Client_ID() == info.getClientID())
                        && (settings.getAD_Org_ID() == 0 || settings.getAD_Org_ID() == orgId)
                        && settings.getUmbral_Ajuste_Aut() != null && settings.getC_BankAccount_Ajuste_ID() > 0) {
                    org.openXpertya.model.MBankAccount account = new org.openXpertya.model.MBankAccount(
                            model.getCtx(), settings.getC_BankAccount_Ajuste_ID(), null);
                    if (account.getID() == settings.getC_BankAccount_Ajuste_ID() && account.isActive()
                            && account.getAD_Client_ID() == info.getClientID()
                            && (account.getAD_Org_ID() == 0 || account.getAD_Org_ID() == orgId)
                            && account.getC_Currency_ID() == model.C_Currency_ID) {
                        try {
                            ClientOrgAuth.validate(info, account);
                            return limit.max(settings.getUmbral_Ajuste_Aut());
                        } catch (AuthException ignored) {
                            // No ofrecer ajustes automáticos en cuentas fuera del perfil.
                        }
                    }
                }
                return BigDecimal.valueOf(-1);
            }
        }
        return limit;
    }

    private static final ObjectMapper ISSUE_JSON = new ObjectMapper();

    private String fingerprint(UserInfo info, int formId, int orgId, PreviewRequest request,
            String documentNo, Map<String, Object> result, List<Map<String, Object>> rows,
            Map<String, Object> authorization) throws ModelException {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("form", formId);
        snapshot.put("client", info.getClientID());
        snapshot.put("org", orgId);
        snapshot.put("role", info.getRoleID());
        snapshot.put("user", info.getUserID());
        snapshot.put("number", documentNo);
        snapshot.put("partner", request.partner_id);
        snapshot.put("date", request.date);
        snapshot.put("due_date", request.due_date);
        snapshot.put("document_type", request.document_type_id);
        snapshot.put("rule", request.payment_rule);
        snapshot.put("campaign", request.campaign_id);
        snapshot.put("project", request.project_id);
        snapshot.put("media", request.payment_media);
        snapshot.put("advance", request.advance);
        snapshot.put("advance_amount", request.advance_amount);
        snapshot.put("exchange_resolution", request.exchange_resolution);
        if (result.containsKey("receipt_pos")) snapshot.put("receipt_pos", result.get("receipt_pos"));
        // No alterar la huella de los consumidores anteriores.
        if (request.grouping != null) snapshot.put("grouping", request.grouping);
        if (authorization != null) snapshot.put("authorization", authorization);
        List<Map<String, Object>> selected = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (positiveDecimal(row.get("company_amount"))) selected.add(row);
        }
        selected.sort(Comparator.comparingInt((Map<String, Object> row) -> (Integer) row.get("invoice_id"))
                .thenComparingInt(row -> (Integer) row.get("schedule_id")));
        snapshot.put("selected", selected);
        for (String field : Arrays.asList("currency_id", "total", "payment_total", "payment_balance",
                "withholding_total", "automatic_withholdings", "payment_discounts", "overdue_charge",
                "payment_details", "exchange_difference", "exchange_options")) {
            snapshot.put(field, result.get(field));
        }
        try {
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(ISSUE_JSON.writeValueAsBytes(snapshot)));
        } catch (Exception e) {
            throw new ModelException("No se pudo preparar la confirmación de emisión");
        }
    }

    private boolean positiveDecimal(Object value) {
        return value instanceof BigDecimal && ((BigDecimal) value).signum() > 0;
    }

    private boolean nonzeroDecimal(Object value) {
        return value instanceof BigDecimal && ((BigDecimal) value).signum() != 0;
    }

    private boolean canWriteTable(UserInfo info, int orgId, String tableName) throws AuthException {
        MRole role = role(info);
        M_Table table = M_Table.get(info.getCtx(), tableName);
        return table != null && role.isTableAccess(table.getAD_Table_ID(), false)
                && role.isClientAccess(info.getClientID(), false) && role.isOrgAccess(orgId, false);
    }

    private String issueRestriction(UserInfo info, int orgId, VOrdenPagoModel model, PreviewRequest body,
            Map<String, Object> result, List<Map<String, Object>> rows) throws AuthException {
        if (!DB.isPostgreSQL()) return "La emisión requiere PostgreSQL";
        if (body.document_type_id == null || body.document_type_id <= 0)
            return "Seleccione el tipo de documento";
        MDocType type = MDocType.get(model.getCtx(), body.document_type_id);
        if (type == null || !type.isDocNoControlled() || type.getDocNoSequence_ID() <= 0)
            return "La emisión requiere una secuencia automática de documentos";
        if (model.getBPartner().ispaymentblocked())
            return "La entidad comercial tiene el pago bloqueado";
        if (body.payment_media == null || !positiveDecimal(result.get("total"))
                || (body.payment_media.isEmpty() && model.getSumaRetenciones().signum() <= 0))
            return "Agregue medios de pago e importe a imputar";
        if (!(result.get("payment_balance") instanceof BigDecimal))
            return "No se pudo determinar el saldo";
        BigDecimal balance = (BigDecimal) result.get("payment_balance");
        if (balance.signum() != 0 && balance.abs().compareTo(permittedBalance(info, orgId, model, balance.abs())) > 0)
            return "El saldo supera la tolerancia configurada para emitir";
        Map<?, ?> exchange = (Map<?, ?>) result.get("exchange_options");
        if (exchange != null && Boolean.TRUE.equals(exchange.get("required"))
                && !Boolean.TRUE.equals(exchange.get("confirmed")))
            return "Confirme el tratamiento de la diferencia de cambio";
        boolean selected = rows.stream().anyMatch(row -> positiveDecimal(row.get("company_amount")));
        if (model.isNormalPayment() && !selected) return "Seleccione comprobantes a imputar";
        if (!model.isNormalPayment() && body.selections != null && !body.selections.isEmpty())
            return "Un pago adelantado no puede seleccionar comprobantes";
        boolean cash = false, bank = false;
        for (PaymentMedium item : body.payment_media) {
            if (model.isSOTrx() && exchange != null && nonzeroDecimal(exchange.get("amount"))
                    && !Boolean.TRUE.equals(exchange.get("include"))
                    && item.currency_id != null && item.currency_id != model.C_Currency_ID)
                return "En RC sin incluir la diferencia de cambio, utilice medios en moneda de compañía";
            switch (item.type) {
                case "cash": cash = true; break;
                case "transfer": case "check": case "third_party_check": case "card": bank = true; break;
                case "advance":
                    if ("cash".equals(item.source_kind)) cash = true;
                    else bank = true;
                    break;
                case "credit": case "withholding": break;
                default: return "Medio de pago no implementado";
            }
        }
        if (!canWriteTable(info, orgId, "C_AllocationHdr") || !canWriteTable(info, orgId, "C_AllocationLine")
                || (cash && !canWriteTable(info, orgId, "C_CashLine"))
                || (bank && !canWriteTable(info, orgId, "C_Payment")))
            return "El perfil no tiene permisos de escritura para emitir esta operación";

        BigDecimal limit = role(info).getpaymentmediumlimit();
        if (limit != null && limit.signum() > 0 && model.getSumaMediosPago().compareTo(limit) > 0)
            return "Se supera el importe máximo de pago del perfil";
        return null;
    }

    private Map<String, Object> issueReadiness(UserInfo info, int formId, int orgId, VOrdenPagoModel model,
            PreviewRequest body, Map<String, Object> result, List<Map<String, Object>> rows, String reservedNumber)
            throws AuthException, ModelException {
        Map<String, Object> readiness = new LinkedHashMap<>();
        String reason = issueRestriction(info, orgId, model, body, result, rows);
        String number = reservedNumber;
        if (reason == null && number == null) {
            MDocType type = MDocType.get(model.getCtx(), body.document_type_id);
            MSequence seq = new MSequence(model.getCtx(), type.getDocNoSequence_ID(), null);
            if (seq.getIncrementNo() <= 0) reason = "La secuencia no tiene incremento positivo";
            else number = nextDocumentNoPreview(info, model.getCtx(), body.document_type_id);
            if (number == null && reason == null) reason = "No hay una numeración automática disponible";
        }
        readiness.put("eligible", reason == null);
        readiness.put("reason", reason);
        if (reason == null) {
            readiness.put("document_no", number);
            readiness.put("partial_payment", model.getPartialPayment());
            readiness.put("bank_warning", model.nonBlockingValidations() == VOrdenPagoModel.PROCERROR_PARTNER_WITHOUT_BANKLIST);
            readiness.put("balance_difference", nonzeroDecimal(result.get("payment_balance")));
            Map<String, Object> authorization = authorizationRequirement(info, model, body);
            if (authorization != null) readiness.put("authorization", authorization);
            readiness.put("fingerprint", fingerprint(info, formId, orgId, body, number, result, rows, authorization));
        }
        return readiness;
    }

    private Map<String, Object> authorizationRequirement(UserInfo info, VOrdenPagoModel model, PreviewRequest body) {
        // Mismo criterio que VOrdenPago.validateDebitNote: OP normal,
        // configuración organizacional activa y medios pendientes sin aplicar.
        if (!model.isNormalPayment() || model.isSOTrx() || !model.isAuthorizations()
                || !model.buscarPagos(body.partner_id)
                || model.getPaymentAmount() <= model.getAmountAdvancedPayment()) return null;
        Map<String, Object> requirement = new LinkedHashMap<>();
        requirement.put("mode", additionalAuthorization.mode(model.getCtx(), info.getClientID()));
        requirement.put("reason", "Existen anticipos o créditos pendientes de imputar");
        requirement.put("pending_count", model.getPaymentAmount());
        requirement.put("applied_count", model.getAmountAdvancedPayment());
        return requirement;
    }

    private void authorizeIssue(UserInfo info, int orgId, VOrdenPagoModel model,
            IssueRequest issue, Map<String, Object> readiness, Map<String, Object> result,
            boolean record) throws ModelException {
        Map<?, ?> requirement = (Map<?, ?>) readiness.get("authorization");
        if (requirement == null) return;
        String mode = String.valueOf(requirement.get("mode"));
        String audit = "Autorización de OP " + issue.expected_document_no + " (EC " + issue.partner_id + ")";
        additionalAuthorization.authorize(info, model.getCtx(), orgId, UserAuthConstants.ADVANCED_OP_RC_UID,
                issue.authorization, mode, audit, (BigDecimal) result.get("total"), record);
    }

    private void verifyConfirmation(IssueRequest request, Map<String, Object> readiness) throws ModelException {
        if (!Boolean.TRUE.equals(readiness.get("eligible")))
            throw new ModelException(String.valueOf(readiness.get("reason")));
        if (!Objects.equals(request.expected_document_no, readiness.get("document_no"))
                || !Objects.equals(request.expected_fingerprint, readiness.get("fingerprint")))
            throw new ModelException("La numeración o los importes cambiaron desde la confirmación. Vuelva a simular antes de emitir");
        if (Boolean.TRUE.equals(readiness.get("partial_payment")) && !Boolean.TRUE.equals(request.confirm_partial))
            throw new ModelException("Confirme el pago parcial de los comprobantes");
        if (Boolean.TRUE.equals(readiness.get("bank_warning")) && !Boolean.TRUE.equals(request.confirm_bank_warning))
            throw new ModelException("Confirme que el proveedor no tiene sucursal de pago electrónico");
        if (Boolean.TRUE.equals(readiness.get("balance_difference")) && !Boolean.TRUE.equals(request.confirm_balance_difference))
            throw new ModelException("Confirme el saldo dentro de la tolerancia configurada");
    }

    private ModelException coreError(VOrdenPagoModel model, int status) {
        switch (status) {
            case VOrdenPagoModel.PROCERROR_INSUFFICIENT_INVOICES: return new ModelException("Importe de comprobantes insuficiente");
            case VOrdenPagoModel.PROCERROR_NOT_SELECTED_BPARTNER: return new ModelException("Seleccione la entidad comercial");
            case VOrdenPagoModel.PROCERROR_DOCUMENTNO_NOT_SET: return new ModelException("No se pudo obtener el número de documento");
            case VOrdenPagoModel.PROCERROR_DOCUMENTNO_ALREADY_EXISTS:
            case VOrdenPagoModel.PROCERROR_DOCUMENTNO_ALREADY_EXISTS_IN_OTHER_PERIOD: return new ModelException("El número de documento ya existe");
            case VOrdenPagoModel.PROCERROR_DOCUMENTTYPE_NOT_SET: return new ModelException("Seleccione el tipo de documento");
            case VOrdenPagoModel.PROCERROR_DOCUMENTNO_INVALID: return new ModelException("Número de documento inválido para la secuencia");
            case VOrdenPagoModel.PROCERROR_BOTH_EXCHANGE_INVOICES: return new ModelException(Msg.parseTranslation(model.getCtx(), "@BothExchangeInvoices@"));
            case VOrdenPagoModel.PROCERROR_PAYMENTS_AMT_MAX_ALLOWED: return new ModelException("Importe máximo de pago del perfil excedido");
            case VOrdenPagoModel.PROCERROR_PAYMENTS_AMT_MATCH: return new ModelException("Los importes de pago no coinciden");
            case VOrdenPagoModel.PROCERROR_PARTNER_WITHOUT_BANKLIST: return new ModelException("El proveedor no tiene sucursal de pago electrónico");
            default:
                String message = model.getMsgAMostrar();
                return new ModelException("CORE rechazó la generación del comprobante"
                        + (message == null || message.trim().isEmpty() ? "" : ": " + Msg.parseTranslation(model.getCtx(), message)));
        }
    }

    public Map<String, Object> preview(UserInfo info, int formId, PreviewRequest body)
            throws AuthException, SQLException, ModelException {
        return evaluate(info, formId, body, null);
    }

    public Map<String, Object> issue(UserInfo info, int formId, IssueRequest body)
            throws AuthException, SQLException, ModelException {
        receipt(info, formId);
        if (body == null || body.suggest_payment != null || body.expected_document_no == null || body.expected_document_no.length() > 120
                || body.expected_fingerprint == null || !body.expected_fingerprint.matches("[A-Za-z0-9_-]{43}"))
            throw new ModelException("Se requiere una simulación confirmada antes de emitir");
        if (!DB.isPostgreSQL()) throw new ModelException("La emisión inicial requiere PostgreSQL");
        // No se bloquean filas de negocio desde otra conexión: CORE posee su trx de emisión.
        // El lock de aplicación serializa emisiones REST de la misma compañía entre instancias.
        Trx guard = Trx.get("REST-OPRC-" + UUID.randomUUID(), true);
        try {
            if (!guard.start()) throw new ModelException("No se pudo iniciar el control de emisión");
            try (PreparedStatement ps = DB.prepareStatement("SELECT pg_try_advisory_xact_lock(?, ?)", guard.getTrxName())) {
                ps.setInt(1, 0x4f505243);
                ps.setInt(2, info.getClientID());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !rs.getBoolean(1)) throw new ModelException("Hay otra emisión en curso para la compañía; vuelva a simular");
                }
            }
            // Primero comprobar con modelos de simulación, sin consumir secuencia.
            Map<String, Object> preview = evaluate(info, formId, body, null);
            @SuppressWarnings("unchecked")
            Map<String, Object> readiness = (Map<String, Object>) preview.get("issuance");
            if (readiness == null) throw new ModelException("Complete la simulación de medios de pago");
            verifyConfirmation(body, readiness);
            // Modelo nuevo y generador privado original de CORE para guardar.
            return evaluate(info, formId, body, body);
        } finally {
            if (body.authorization != null) {
                body.authorization.password = null;
                body.authorization.username = null;
                body.authorization = null;
            }
            guard.rollback();
            guard.close(false);
        }
    }

    private Map<String, Object> evaluate(UserInfo info, int formId, PreviewRequest body, IssueRequest issuing)
            throws AuthException, SQLException, ModelException {
        boolean receipt = receipt(info, formId);
        if (body == null || body.partner_id == null || body.partner_id <= 0 || body.date == null)
            throw new ModelException("Complete la entidad comercial y la fecha");
        if (body.suggest_payment != null && body.payment_media == null)
            throw new ModelException("La sugerencia requiere una lista de medios de pago");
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
        if (receipt && !advance && body.grouping == null && Boolean.FALSE.equals(body.all_invoices) && !date.equals(dueDate))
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
            GroupingRequest grouping = body.grouping;
            if (grouping != null) {
                if (!receipt || advance || !pending.isEmpty()
                        || !Arrays.asList("default", "amount", "all").contains(grouping.mode)
                        || ("amount".equals(grouping.mode) ? !validAmount(grouping.amount) : grouping.amount != null))
                    throw new ModelException("Selección por agrupación inválida");
                if (!partner.isGroupInvoices()) {
                    // El frontend puede consultar el modo default al seleccionar
                    // un cliente desconocido. No cambiar el preview convencional.
                    if (!"default".equals(grouping.mode) || body.payment_media != null || body instanceof IssueRequest)
                        throw new ModelException("La entidad comercial no está configurada para agrupar comprobantes");
                    grouping = null;
                }
            }
            if (receipt && !advance && grouping == null && Boolean.FALSE.equals(body.all_invoices) && !date.equals(dueDate))
                throw new ModelException("En recibos de cliente, CORE utiliza la fecha de operación como fecha de corte");
            VOrdenPagoModel model = receipt ? new ReceiptPreviewModel() : new PaymentFormModel();
            try {
                model.setActualizarFacturasAuto(false);
                model.setFechaOP(date);
                model.setFechaTablaFacturas(grouping == null ? dueDate : date,
                        grouping != null || !Boolean.FALSE.equals(body.all_invoices));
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
                Map<String, Object> receiptPos = null;
                if (model instanceof ReceiptPreviewModel && ((ReceiptPreviewModel) model).LOCALE_AR_ACTIVE) {
                    ReceiptPreviewModel rcModel = (ReceiptPreviewModel) model;
                    Integer automatic = rcModel.getPOS();
                    boolean hasAutomatic = automatic != null && automatic > 0;
                    if (body.receipt_pos != null) {
                        if (body.receipt_pos <= 0)
                            throw new ModelException("Ingrese un número de punto de venta válido");
                        if (hasAutomatic && !automatic.equals(body.receipt_pos))
                            throw new ModelException("El punto de venta fue determinado automáticamente por CORE");
                        if (!hasAutomatic) {
                            rcModel.setPOS(body.receipt_pos);
                            rcModel.manualPosUser = info;
                        }
                    }
                    receiptPos = new LinkedHashMap<>();
                    receiptPos.put("number", hasAutomatic ? automatic : body.receipt_pos);
                    receiptPos.put("automatic", hasAutomatic);
                } else if (body.receipt_pos != null) {
                    throw new ModelException("El punto de venta manual sólo corresponde a recibos de cliente con configuración fiscal activa");
                }
                model.updateBPartner(body.partner_id);
                model.setActualizarFacturasAuto(true);
                model.actualizarFacturas();
                applyDocumentExchangeRate(model, body.document_exchange_rate);

                List<Map<String, Object>> rows = new ArrayList<>();
                Set<String> identities = new HashSet<>();
                boolean exchangeRelevant = false;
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
                        exchangeRelevant |= currency != model.C_Currency_ID || (receipt && row.getExchangeRate() != null
                                && row.getExchangeRate().signum() > 0);
                        String conversionError = model.getErrorConversionMoneda();
                        if (conversionError != null) throw new ModelException(conversionError);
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
                Map<String, Object> groupingInfo = null;
                if (grouping != null) {
                    // Todas las filas ya fueron autorizadas. CORE conserva el
                    // orden de vencimiento y distribuye el importe, sin repetir su lógica.
                    VOrdenCobroModel grouped = (VOrdenCobroModel) model;
                    BigDecimal groupingAmount;
                    if ("all".equals(grouping.mode)) {
                        groupingAmount = grouped.updatePayAllInvoices(true, false);
                    } else {
                        groupingAmount = "default".equals(grouping.mode)
                                ? grouped.getDefaultGroupingValue() : grouping.amount;
                        grouped.updateGroupingAmtInvoices(groupingAmount);
                    }
                    String conversionError = model.getErrorConversionMoneda();
                    if (conversionError != null) {
                        // En la carga inicial mostrar la tasa y el monto sugerido,
                        // pero nunca habilitar medios con una conversión incompleta.
                        if (!"default".equals(grouping.mode) || body.payment_media != null || body instanceof IssueRequest)
                            throw new ModelException(conversionError);
                        for (Object entry : model.m_facturas) {
                            VOrdenPagoModel.ResultItemFactura row = (VOrdenPagoModel.ResultItemFactura) entry;
                            row.setManualAmount(BigDecimal.ZERO);
                            row.setManualAmtClientCurrency(BigDecimal.ZERO);
                        }
                    }
                    // Los importes finales y la relevancia cambiaria se obtienen
                    // de las filas calculadas, no de la solicitud de agrupación.
                    for (int i = 0; i < rows.size(); i++) {
                        VOrdenPagoModel.ResultItemFactura row = (VOrdenPagoModel.ResultItemFactura) model.m_facturas.get(i);
                        if (row.getManualAmtClientCurrency() != null && row.getManualAmtClientCurrency().signum() > 0) {
                            int currency = (Integer) rows.get(i).get("currency_id");
                            exchangeRelevant |= currency != model.C_Currency_ID
                                    || (row.getExchangeRate() != null && row.getExchangeRate().signum() > 0);
                        }
                        rows.get(i).put("amount", row.getManualAmount());
                        rows.get(i).put("company_amount", row.getManualAmtClientCurrency());
                    }
                    groupingInfo = new LinkedHashMap<>();
                    groupingInfo.put("mode", grouping.mode);
                    groupingInfo.put("amount", groupingAmount.toPlainString());
                    if (conversionError != null) groupingInfo.put("error", conversionError);
                }
                if (receipt) ((VOrdenCobroModel) model).updateOverdueInvoicesCharge();
                if (issuing != null) {
                    // Consumir numeración solamente después de la primera validación completa.
                    // No aceptar otro número si Swing u otro consumidor avanzó la secuencia.
                    if (!Objects.equals(issuing.expected_document_no,
                            nextDocumentNoPreview(info, model.getCtx(), body.document_type_id)))
                        throw new ModelException("Cambió el número de documento. Vuelva a simular");
                    String number;
                    try {
                        number = model.nextDocumentNo();
                    } catch (Exception e) {
                        throw new ModelException("No se pudo reservar el número de documento: "
                                + (e.getMessage() == null ? "verifique la secuencia" : e.getMessage()));
                    }
                    if (!Objects.equals(number, issuing.expected_document_no))
                        throw new ModelException("Cambió el número al reservarlo; no se emitió el comprobante. Vuelva a simular");
                    model.setDocumentNo(number);
                    int status = model.doPreProcesar();
                    if (status != VOrdenPagoModel.PROCERROR_OK) throw coreError(model, status);
                }
                Map<String, Object> result = new LinkedHashMap<>();
                if (receiptPos != null) result.put("receipt_pos", receiptPos);
                if (groupingInfo != null) {
                    result.put("grouping", groupingInfo);
                    result.put("overdue_charge", ((VOrdenCobroModel) model).getOrgCharge());
                }
                result.put("currency_id", model.C_Currency_ID);
                result.put("currency", org.openXpertya.model.MCurrency.get(info.getCtx(), model.C_Currency_ID).getISO_Code());
                if (body.payment_media != null) previewPayments(info, orgId, date, model, body.payment_media,
                        body.campaign_id, body.project_id, body.payment_currency_id, result, issuing != null, body.exchange_resolution, body.suggest_payment);
                else if ((body.campaign_id != null && body.campaign_id != 0)
                        || (body.project_id != null && body.project_id != 0))
                    throw new ModelException("Las dimensiones corresponden a la etapa de medios de pago");
                // CORE puede ajustar importes de las facturas al incorporar medios de pago.
                // Devolver los valores finales, no los anteriores a la simulación.
                for (int i = 0; i < rows.size(); i++) {
                    VOrdenPagoModel.ResultItemFactura row = (VOrdenPagoModel.ResultItemFactura) model.m_facturas.get(i);
                    rows.get(i).put("amount", row.getManualAmount());
                    rows.get(i).put("company_amount", row.getManualAmtClientCurrency());
                }
                Map<String, Object> rate = documentExchangeRate(model);
                if (rate != null) result.put("document_exchange_rate", rate);
                // En selección, sólo información; en medios configureExchange ya preparó el generador.
                if (!advance && body.payment_media == null && (exchangeRelevant || (receipt && model.isAdjustmentClause())))
                    configureExchange(info, model, null, result);
                result.put("total", model.getSumaTotalPagarFacturas());
                result.put("rows", rows);
                if (body.payment_media != null && body.suggest_payment == null) {
                    Map<String, Object> readiness = issueReadiness(info, formId, orgId, model, body,
                            result, rows, issuing == null ? null : model.getDocumentNo());
                    result.put("issuance", readiness);
                    // Primer control antes de reservar numeración; nunca se
                    // registra una autorización durante el preview público.
                    if (issuing == null && body instanceof IssueRequest) {
                        IssueRequest confirmation = (IssueRequest) body;
                        verifyConfirmation(confirmation, readiness);
                        authorizeIssue(info, orgId, model, confirmation, readiness, result, false);
                    }
                    if (issuing != null) {
                        verifyConfirmation(issuing, readiness);
                        int validation = model.nonBlockingValidations();
                        if (validation != VOrdenPagoModel.PROCERROR_OK
                                && !(validation == VOrdenPagoModel.PROCERROR_PARTNER_WITHOUT_BANKLIST
                                && Boolean.TRUE.equals(issuing.confirm_bank_warning))) throw coreError(model, validation);
                        // Revalidar credenciales y alcance y auditar la concesión
                        // antes de llamar al procesamiento transaccional de CORE.
                        authorizeIssue(info, orgId, model, issuing, readiness, result, true);
                        // CORE genera documentos, imputaciones y retenciones y confirma o revierte.
                        // No se invoca mostrarInforme (es una vista Swing).
                        int status;
                        try {
                            status = model.doPostProcesar(role(info).getpaymentmediumlimit());
                        } catch (RuntimeException e) {
                            throw new IssueOutcomeUnknownException(issuing.expected_document_no);
                        }
                        if (status != VOrdenPagoModel.PROCERROR_OK) throw coreError(model, status);
                        int id = model.m_newlyCreatedC_AllocationHeader_ID;
                        if (id <= 0) throw new IssueOutcomeUnknownException(issuing.expected_document_no);
                        MAllocationHdr hdr;
                        try {
                            hdr = new MAllocationHdr(model.getCtx(), id, null);
                            if (hdr.getID() != id || hdr.getAD_Client_ID() != info.getClientID()
                                    || hdr.getAD_Org_ID() != orgId
                                    || !issuing.expected_document_no.equals(hdr.getDocumentNo())
                                    || !Arrays.asList("CO", "CL").contains(hdr.getDocStatus()))
                                throw new IssueOutcomeUnknownException(issuing.expected_document_no);
                        } catch (RuntimeException e) {
                            throw new IssueOutcomeUnknownException(issuing.expected_document_no);
                        }
                        Map<String, Object> issued = new LinkedHashMap<>();
                        issued.put("allocation_id", id);
                        issued.put("document_no", hdr.getDocumentNo());
                        issued.put("doc_status", hdr.getDocStatus());
                        if (model instanceof ReceiptPreviewModel) {
                            // La emisión ya terminó. Un fallo de lectura del dato
                            // adicional jamás debe convertirla en una emisión fallida.
                            List<Map<String, Object>> additional = new ArrayList<>();
                            ReceiptPreviewModel receiptModel = (ReceiptPreviewModel) model;
                            for (MInvoice created : receiptModel.additionalInvoices) {
                                try {
                                    MInvoice invoice = receiptInvoice(info, hdr, created.getID());
                                    Map<String, Object> item = new LinkedHashMap<>();
                                    item.put("invoice_id", invoice.getID());
                                    item.put("document_no", invoice.getDocumentNo());
                                    item.put("kind", invoice.isCreditMemo() ? "credit" : "debit");
                                    item.put("printable", !(receiptModel.LOCALE_AR_ACTIVE
                                            && MDocType.isFiscalDocType(invoice.getC_DocTypeTarget_ID())));
                                    additional.add(item);
                                } catch (Exception | LinkageError e) {
                                    log.warn("No se pudo recuperar un comprobante adicional del recibo {}", id, e);
                                    issued.put("additional_documents_warning", "No se pudieron recuperar todos los comprobantes adicionales. Consulte el recibo en Libertya.");
                                }
                            }
                            issued.put("additional_documents", additional);
                        }
                        return issued;
                    }
                }
                return result;
            } finally {
                // Nunca permitir que dispose cierre con commit una trx excepcionalmente abierta.
                if (issuing != null && model.getTrxName() != null) {
                    Trx unfinished = Trx.get(model.getTrxName(), false);
                    if (unfinished != null) {
                        unfinished.rollback();
                        unfinished.close(false);
                    }
                }
                model.dispose();
            }
        }
    }
}
