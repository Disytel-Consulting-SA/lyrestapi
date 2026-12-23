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

/** Primera etapa de OP/RC: selección de deuda, sin transacciones ni emisión. */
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
    }

    public static class PreviewRequest {
        public Integer partner_id;
        public String date;
        public Boolean all_invoices;
        public List<Selection> selections;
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

    public List<Map<String, Object>> partners(UserInfo info, int formId, String term)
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
                + " AND (lower(Name) LIKE ? OR lower(Value) LIKE ?) ORDER BY Name, C_BPartner_ID LIMIT 50";
        String search = "%" + (term == null ? "" : term.trim().toLowerCase(Locale.ROOT)) + "%";
        List<Map<String, Object>> result = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, info.getClientID());
            ps.setString(2, search);
            ps.setString(3, search);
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

    private static String key(int invoice, int schedule) {
        return invoice + ":" + schedule;
    }

    public Map<String, Object> preview(UserInfo info, int formId, PreviewRequest body)
            throws AuthException, SQLException, ModelException {
        boolean receipt = receipt(info, formId);
        if (body == null || body.partner_id == null || body.partner_id <= 0 || body.date == null)
            throw new ModelException("Complete la entidad comercial y la fecha");
        final Timestamp date;
        try {
            date = Timestamp.valueOf(LocalDate.parse(body.date).atStartOfDay());
        } catch (RuntimeException e) {
            throw new ModelException("Fecha inválida");
        }
        Map<String, Selection> pending = new HashMap<>();
        if (body.selections != null) {
            for (Selection selection : body.selections) {
                if (selection == null || selection.invoice_id == null || selection.invoice_id <= 0
                        || selection.schedule_id == null || selection.schedule_id < 0
                        || (selection.amount != null && (selection.amount.signum() < 0 || selection.amount.precision() > 20
                        || Math.abs((long) selection.amount.scale()) > 8)))
                    throw new ModelException("Selección de comprobante inválida");
                if (pending.put(key(selection.invoice_id, selection.schedule_id), selection) != null)
                    throw new ModelException("Comprobante seleccionado más de una vez");
            }
        }
        try (ScopedCoreContext.Scope ignored = ScopedCoreContext.open(info.getCtx())) {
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
                model.setFechaTablaFacturas(date, !Boolean.FALSE.equals(body.all_invoices));
                model.setPagoNormal(true, BigDecimal.ZERO);
                model.setPaymentRule(model.getDefaultPaymentRule());
                model.updateOrg(info.getOrgID());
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
                            || invoice.getAD_Org_ID() != info.getOrgID() || invoice.getC_BPartner_ID() != body.partner_id)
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
                result.put("total", model.getSumaTotalPagarFacturas());
                result.put("rows", rows);
                return result;
            } finally {
                model.dispose();
            }
        }
    }
}
