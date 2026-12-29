package org.libertya.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.libertya.api.common.ScopedCoreContext;
import org.libertya.api.common.UserInfo;
import org.libertya.api.security.ClientOrgAuth;
import org.libertya.api.security.JWTUtils;
import org.libertya.api.service.OprcSelectionService;
import org.libertya.api.exception.ModelException;
import org.openXpertya.apps.form.VOrdenCobroModel;
import org.openXpertya.apps.form.VOrdenPagoModel;
import org.openXpertya.model.MBPartner;
import org.openXpertya.model.MInvoice;
import org.openXpertya.util.Env;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.Properties;
import java.util.Map;
import java.util.List;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba exploratoria de los modelos OP/RC fuera de Swing y ZK.
 * No expone endpoints ni emite documentos. Requiere datos existentes en una base de pruebas.
 * Ver docs/planes/poc-oprc.md para los parametros de ejecucion.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "OPRC_POC", matches = "true")
class OprcModelIntegrationTests {

    @Autowired
    private JWTUtils jwtUtils;

    @Autowired
    private OprcSelectionService oprc;

    @Test
    void ordenPagoRecuperaYSeleccionaComprobantePendiente() throws Exception {
        probar(false, requiredId("OPRC_POC_SUPPLIER_ID"));
    }

    @Test
    void reciboClienteRecuperaYSeleccionaComprobantePendiente() throws Exception {
        probar(true, requiredId("OPRC_POC_CUSTOMER_ID"));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "OPRC_POC_GROUPED_CUSTOMER_ID", matches = "[0-9]+")
    void reciboAgrupadoReutilizaSeleccionDeCore() throws Exception {
        UserInfo info = contextualUser();
        int partnerId = requiredId("OPRC_POC_GROUPED_CUSTOMER_ID");
        int formId = requiredId("OPRC_POC_RECEIPT_FORM_ID");
        LocalDate day = LocalDate.now();
        for (String mode : new String[]{"default", "amount", "all"}) {
            OprcSelectionService.PreviewRequest request = new OprcSelectionService.PreviewRequest();
            request.partner_id = partnerId;
            request.date = day.toString();
            request.all_invoices = true;
            request.grouping = new OprcSelectionService.GroupingRequest();
            request.grouping.mode = mode;
            // Caso parcial configurable, en moneda compañía.
            if ("amount".equals(mode))
                request.grouping.amount = new BigDecimal(System.getenv().getOrDefault("OPRC_POC_GROUPING_AMOUNT", "100"));
            Map<String, Object> preview = oprc.preview(info, formId, request);
            Map<?, ?> grouping = (Map<?, ?>) preview.get("grouping");
            assertNotNull(grouping, "El cliente debe estar configurado para agrupar");
            assertNull(grouping.get("error"), "Se requieren tasas válidas en los datos de prueba");
            assertEquals(mode, grouping.get("mode"));
            assertNull(preview.get("issuance"));
            try (ScopedCoreContext.Scope ignored = ScopedCoreContext.open(info.getCtx())) {
                VOrdenCobroModel core = new VOrdenCobroModel();
                try {
                    Timestamp date = Timestamp.valueOf(day.atStartOfDay());
                    core.setActualizarFacturasAuto(false);
                    core.setFechaOP(date);
                    core.setFechaTablaFacturas(date, true);
                    core.setPagoNormal(true, BigDecimal.ZERO);
                    core.setPaymentRule(core.getDefaultPaymentRule());
                    core.updateOrg(info.getOrgID());
                    core.updateBPartner(partnerId);
                    core.setActualizarFacturasAuto(true);
                    core.actualizarFacturas();
                    assertTrue(core.getBPartner().isGroupInvoices());
                    assertFalse(core.m_facturas.isEmpty(), "Se requieren comprobantes pendientes");
                    BigDecimal amount;
                    if ("all".equals(mode)) {
                        amount = core.updatePayAllInvoices(true, false);
                    } else {
                        amount = "default".equals(mode) ? core.getDefaultGroupingValue() : request.grouping.amount;
                        core.updateGroupingAmtInvoices(amount);
                    }
                    assertNull(core.getErrorConversionMoneda());
                    core.updateOverdueInvoicesCharge();
                    assertEquals(0, amount.compareTo(new BigDecimal(grouping.get("amount").toString())));
                    assertEquals(0, core.getSumaTotalPagarFacturas().compareTo((BigDecimal) preview.get("total")));
                    List<?> rows = (List<?>) preview.get("rows");
                    assertEquals(core.m_facturas.size(), rows.size());
                    for (int i = 0; i < rows.size(); i++) {
                        VOrdenPagoModel.ResultItemFactura row = (VOrdenPagoModel.ResultItemFactura) core.m_facturas.get(i);
                        Map<?, ?> actual = (Map<?, ?>) rows.get(i);
                        assertEquals(row.getItem(core.m_facturasTableModel.getIdColIdx()), actual.get("invoice_id"));
                        Object schedule = row.getItem(core.m_facturasTableModel.getInvoicePayScheduleColIdx());
                        assertEquals(schedule == null ? 0 : ((Number) schedule).intValue(), actual.get("schedule_id"));
                        assertEquals(0, row.getManualAmtClientCurrency().compareTo((BigDecimal) actual.get("company_amount")));
                    }
                    assertNull(core.getTrxName());
                    assertTrue(core.m_newlyCreatedC_AllocationHeader_ID <= 0);
                } finally {
                    core.dispose();
                }
            }
            OprcSelectionService.Selection selection = new OprcSelectionService.Selection();
            selection.invoice_id = 1;
            selection.schedule_id = 0;
            request.selections = Collections.singletonList(selection);
            assertThrows(ModelException.class, () -> oprc.preview(info, formId, request));
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "OPRC_POC_RECEIPT_FORM_ID", matches = "[0-9]+")
    void reciboRespetaPuntoDeVentaDeCore() throws Exception {
        UserInfo info = contextualUser();
        int formId = requiredId("OPRC_POC_RECEIPT_FORM_ID");
        OprcSelectionService.PreviewRequest request = new OprcSelectionService.PreviewRequest();
        request.partner_id = requiredId("OPRC_POC_CUSTOMER_ID");
        request.date = LocalDate.now().toString();
        request.all_invoices = true;
        Integer expected;
        boolean fiscal;
        try (ScopedCoreContext.Scope ignored = ScopedCoreContext.open(info.getCtx())) {
            VOrdenCobroModel core = new VOrdenCobroModel();
            try {
                core.setActualizarFacturasAuto(false);
                core.updateOrg(info.getOrgID());
                expected = core.getPOS();
                fiscal = core.LOCALE_AR_ACTIVE;
            } finally {
                core.dispose();
            }
        }
        Map<String, Object> result = oprc.preview(info, formId, request);
        if (!fiscal) {
            assertFalse(result.containsKey("receipt_pos"));
            request.receipt_pos = 1;
            assertThrows(ModelException.class, () -> oprc.preview(info, formId, request));
            return;
        }
        Map<?, ?> pos = (Map<?, ?>) result.get("receipt_pos");
        assertNotNull(pos);
        boolean automatic = expected != null && expected > 0;
        assertEquals(automatic, pos.get("automatic"));
        assertEquals(automatic ? expected : null, pos.get("number"));
        if (automatic) {
            request.receipt_pos = expected == 1 ? 2 : 1;
            assertThrows(ModelException.class, () -> oprc.preview(info, formId, request));
        } else {
            request.receipt_pos = 1;
            Map<?, ?> manual = (Map<?, ?>) oprc.preview(info, formId, request).get("receipt_pos");
            assertEquals(1, manual.get("number"));
            assertEquals(false, manual.get("automatic"));
        }
        request.receipt_pos = 0;
        assertThrows(ModelException.class, () -> oprc.preview(info, formId, request));
    }

    private void probar(boolean cobro, int partnerId) throws Exception {
        UserInfo info = contextualUser();
        Properties previous = Env.getCtx();

        try (ScopedCoreContext.Scope scope = ScopedCoreContext.open(info.getCtx())) {
            Properties ctx = Env.getCtx();
            assertEquals(info.getClientID(), Env.getAD_Client_ID(ctx));
            assertEquals(info.getOrgID(), Env.getAD_Org_ID(ctx));
            assertEquals(info.getRoleID().intValue(), Env.getAD_Role_ID(ctx));
            assertEquals(info.getUserID(), Env.getAD_User_ID(ctx));

            MBPartner partner = new MBPartner(ctx, partnerId, null);
            assertEquals(partnerId, partner.getID(), "Entidad comercial inexistente");
            assertTrue(partner.isActive(), "La entidad comercial debe estar activa");
            assertEquals(info.getClientID(), partner.getAD_Client_ID());
            ClientOrgAuth.validate(info, partner);

            VOrdenPagoModel model = cobro ? new VOrdenCobroModel() : new VOrdenPagoModel();
            try {
                assertSame(ctx, model.getCtx());
                assertEquals(cobro, model.isSOTrx());
                assertTrue(model.C_Currency_ID > 0, "Moneda de la compania no inicializada");
                assertEquals(Env.getContextAsInt(ctx, "$C_Currency_ID"), model.C_Currency_ID);
                assertNull(model.getTrxName());

                // Preparar todos los parametros antes de cargar la grilla, como hace la vista.
                Timestamp date = Timestamp.valueOf(LocalDate.now().atStartOfDay());
                model.setActualizarFacturasAuto(false);
                model.setFechaOP(date);
                model.setFechaTablaFacturas(date, true);
                model.setPagoNormal(true, BigDecimal.ZERO);
                model.setPaymentRule(model.getDefaultPaymentRule());
                model.updateOrg(info.getOrgID());
                model.updateBPartner(partnerId);
                model.setActualizarFacturasAuto(true);
                model.actualizarFacturas();

                assertNotNull(model.m_facturas);
                assertFalse(model.m_facturas.isEmpty(),
                        "No se recuperaron comprobantes: revisar datos, condicion de pago y log de CORE");
                assertEquals(model.m_facturas.size(), model.m_facturasTableModel.getRowCount());

                int selectedRow = -1;
                for (int i = 0; i < model.m_facturas.size(); i++) {
                    VOrdenPagoModel.ResultItemFactura row =
                            (VOrdenPagoModel.ResultItemFactura) model.m_facturas.get(i);
                    int invoiceId = (Integer) row.getItem(model.m_facturasTableModel.getIdColIdx());
                    MInvoice invoice = new MInvoice(ctx, invoiceId, null);

                    // Los SQL internos del modelo no sustituyen los controles de acceso REST.
                    assertEquals(invoiceId, invoice.getID(), "Comprobante inexistente");
                    assertEquals(info.getClientID(), invoice.getAD_Client_ID());
                    assertEquals(info.getOrgID(), invoice.getAD_Org_ID());
                    assertEquals(partnerId, invoice.getC_BPartner_ID());
                    ClientOrgAuth.validate(info, invoice);

                    BigDecimal open = (BigDecimal) row.getItem(model.m_facturasTableModel.getOpenAmtColIdx());
                    BigDecimal openCompany = (BigDecimal) row.getItem(model.m_facturasTableModel.getOpenCurrentAmtColIdx());
                    int currency = (Integer) row.getItem(model.m_facturasTableModel.getCurrencyColIdx());
                    Object schedule = row.getItem(model.m_facturasTableModel.getInvoicePayScheduleColIdx());
                    assertNotNull(open);
                    assertNotNull(openCompany);
                    System.out.printf("%s factura=%d cuota=%s documento=%s moneda=%d saldo=%s saldoCompania=%s%n",
                            cobro ? "RC" : "OP", invoiceId, schedule, invoice.getDocumentNo(), currency, open, openCompany);

                    // Caso inicial acotado: elegir una fila en moneda de la compania.
                    if (selectedRow < 0 && currency == model.C_Currency_ID && open.signum() > 0
                            && row.getToPayAmt().signum() > 0) {
                        selectedRow = i;
                    }
                }

                assertTrue(selectedRow >= 0, "Se requiere una factura pendiente en moneda de la compania");
                assertEquals(0, model.getSumaTotalPagarFacturas().signum());
                VOrdenPagoModel.ResultItemFactura selected =
                        (VOrdenPagoModel.ResultItemFactura) model.m_facturas.get(selectedRow);
                model.updatePayInvoice(true, selectedRow, false);

                assertNotNull(selected.getManualAmount());
                assertNotNull(selected.getManualAmtClientCurrency());
                assertTrue(selected.getManualAmount().signum() > 0, "CORE no selecciono un importe positivo");
                assertTrue(selected.getManualAmtClientCurrency().signum() > 0);
                BigDecimal total = model.getSumaTotalPagarFacturas();
                BigDecimal saldo = model.getSaldoMediosPago();
                assertTrue(total.signum() > 0);
                assertEquals(0, total.compareTo(selected.getManualAmtClientCurrency()),
                        "El total debe reflejar la unica fila seleccionada en este caso simple");
                assertEquals(0, model.getSumaMediosPago().signum());
                assertEquals(0, model.getSumaRetenciones().signum());
                assertNotNull(saldo);
                System.out.printf("%s seleccionado factura=%s cuota=%s monto=%s montoCompania=%s total=%s saldo=%s%n",
                        cobro ? "RC" : "OP",
                        selected.getItem(model.m_facturasTableModel.getIdColIdx()),
                        selected.getItem(model.m_facturasTableModel.getInvoicePayScheduleColIdx()),
                        selected.getManualAmount(), selected.getManualAmtClientCurrency(), total, saldo);

                model.updatePayInvoice(false, selectedRow, false);
                assertEquals(0, selected.getManualAmtClientCurrency().signum(), "No se limpio la seleccion");
                assertEquals(0, model.getSumaTotalPagarFacturas().signum());

                // No invocar doPreProcesar, doPostProcesar, generateLines ni numeracion.
                assertNull(model.getTrxName());
                assertTrue(model.m_newlyCreatedC_AllocationHeader_ID <= 0);
            } finally {
                model.dispose();
            }
        }
        assertSame(previous, Env.getCtx(), "El contexto del test no debe quedar instalado");
    }

    private UserInfo contextualUser() throws Exception {
        String token = System.getenv("OPRC_POC_TOKEN");
        assertNotNull(token, "Configurar OPRC_POC_TOKEN con un JWT contextual vigente");
        assertFalse(token.trim().isEmpty(), "OPRC_POC_TOKEN vacio");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", token.startsWith("Bearer ") ? token : "Bearer " + token);
        UserInfo info = jwtUtils.infoOf(request);
        assertTrue(info.hasRole(), "Se requiere un token contextual con rol seleccionado");
        assertTrue(info.getClientID() > 0 && info.getOrgID() > 0,
                "Para la PoC seleccionar una compania y organizacion concretas");
        return info;
    }

    private int requiredId(String name) {
        String value = System.getenv(name);
        assertNotNull(value, "Configurar " + name + " con un ID existente");
        int id = Integer.parseInt(value);
        assertTrue(id > 0, name + " debe ser mayor a cero");
        return id;
    }
}
