package org.libertya.api;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openXpertya.model.MBPartner;
import org.openXpertya.model.MBPartnerLocation;
import org.openXpertya.model.MLocation;
import org.openXpertya.model.MPOSJournal;
import org.openXpertya.process.DocAction;
import org.openXpertya.util.DB;
import org.openXpertya.util.Env;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Ventas ya emitidas en otro sistema (POST /v1.0/sales). Ver docs/referencia/ventas-api.md.
 *
 * Todo se elige por SQL: un TPV con lista sin impuesto incluido y pedido estandar, un tipo de factura Fiscal (SF), un
 * cliente cuya categoria de IVA acepta la letra de ese tipo, y dos articulos con el mismo IVA. El numero de factura es
 * el siguiente libre del tipo. Si la base no tiene alguno de esos datos, los tests se saltean (assumeTrue).
 *
 * El test de caja diaria cambia AD_ClientInfo.POSJournalApplication durante la prueba y lo restaura al terminar.
 */
public class SaleIntegrationTests extends CommonIntegrationTests {

    private static final int CLIENT_ID = 1010016;

    private final ObjectMapper mapper = new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    /** Marca de esta corrida: externalsource:externalid de cada venta */
    private final String runID = UUID.randomUUID().toString();

    private int posID;
    private int posOrgID;
    private int warehouseID;
    private int docTypeID;
    private String letter;
    private int posNumber;
    private int nextNumber;
    private int customerID;
    private int otherCustomerID;
    private int productID1;
    private int productID2;
    private int taxID;
    private BigDecimal taxRate;

    /** Resultado de la venta principal (test 10), que usan los siguientes */
    private int invoiceID;
    private int orderID;
    private int inOutID;
    private Map<String, Object> mainSale;

    // =====================================================================================================
    // Datos
    // =====================================================================================================

    @BeforeAll
    void resolveData() throws SQLException {
        posID = DB.getSQLValue(null,
                "SELECT p.C_POS_ID FROM C_POS p " +
                " JOIN M_PriceList pl ON pl.M_PriceList_ID = p.M_PriceList_ID AND pl.IsTaxIncluded = 'N' " +
                " JOIN C_DocType od ON od.C_DocType_ID = p.C_OrderDocType_ID AND od.DocBaseType = 'SOO' " +
                "      AND od.DocSubTypeSO = 'SO' AND od.C_DocTypeShipment_ID IS NOT NULL " +
                " WHERE p.AD_Client_ID = ? AND p.IsActive = 'Y' AND p.SalesRep_ID IS NOT NULL ORDER BY p.C_POS_ID LIMIT 1", CLIENT_ID);
        posOrgID = DB.getSQLValue(null, "SELECT AD_Org_ID FROM C_POS WHERE C_POS_ID = ?", posID);
        warehouseID = DB.getSQLValue(null,
                "SELECT M_Warehouse_ID FROM M_Warehouse WHERE AD_Client_ID = ? AND IsActive = 'Y' AND AD_Org_ID > 0 ORDER BY M_Warehouse_ID LIMIT 1", CLIENT_ID);
        int warehouseOrgID = DB.getSQLValue(null, "SELECT AD_Org_ID FROM M_Warehouse WHERE M_Warehouse_ID = ?", warehouseID);
        int companyIVA = DB.getSQLValue(null, "SELECT C_Categoria_Iva_ID FROM AD_OrgInfo WHERE AD_Org_ID = ?", warehouseOrgID);

        // Tipo de factura SF con letra y punto de venta en su secuencia, y un cliente que acepte esa letra
        String sql = "SELECT d.C_DocType_ID, substr(s.Prefix, 1, 1), CAST(substr(s.Prefix || s.CurrentNext, 2, 4) AS integer) " +
                " FROM C_DocType d JOIN AD_Sequence s ON s.AD_Sequence_ID = d.DocNoSequence_ID " +
                " WHERE d.AD_Client_ID = ? AND d.DocBaseType = 'ARI' AND d.IsSOTrx = 'Y' AND d.IsActive = 'Y' " +
                "   AND d.docsubtypeinv = 'SF' AND d.iselectronic = 'N' AND d.IsFiscal = 'N' AND d.C_Controlador_Fiscal_ID IS NULL " +
                "   AND d.DocTypeKey ~ '^CI[A-Z][0-9]{4}' AND length(s.Prefix || s.CurrentNext) = 13 " +
                " ORDER BY d.C_DocType_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, CLIENT_ID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next() && customerID <= 0) {
                    int candidate = findCustomer(rs.getString(2), companyIVA, true);
                    if (candidate > 0) {
                        docTypeID = rs.getInt(1);
                        letter = rs.getString(2);
                        posNumber = rs.getInt(3);
                        customerID = candidate;
                    }
                }
            }
        }
        if (customerID > 0) {
            otherCustomerID = findCustomer(letter, companyIVA, false);
            int maxUsed = DB.getSQLValue(null, "SELECT COALESCE(MAX(NumeroComprobante), 0) FROM C_Invoice WHERE C_DocTypeTarget_ID = ?", docTypeID);
            int sequenceNext = DB.getSQLValue(null,
                    "SELECT CAST(s.CurrentNext AS bigint) % 100000000 FROM C_DocType d JOIN AD_Sequence s ON s.AD_Sequence_ID = d.DocNoSequence_ID WHERE d.C_DocType_ID = ?", docTypeID);
            nextNumber = Math.max(maxUsed + 1, sequenceNext);
        }

        // Dos articulos de stock con el mismo IVA (impuesto por defecto de su categoria)
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT p.M_Product_ID, t.C_Tax_ID, t.Rate FROM M_Product p " +
                " JOIN C_Tax t ON t.C_TaxCategory_ID = p.C_TaxCategory_ID AND t.IsDefault = 'Y' AND t.IsActive = 'Y' AND t.Rate > 0 AND t.IsPercepcion = 'N' " +
                " WHERE p.AD_Client_ID = ? AND p.IsActive = 'Y' AND p.IsSold = 'Y' AND p.ProductType = 'I' AND p.IsStocked = 'Y' " +
                "   AND COALESCE(p.M_AttributeSet_ID, 0) = 0 ORDER BY t.C_Tax_ID, p.M_Product_ID DESC", null)) {
            ps.setInt(1, CLIENT_ID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next() && productID2 <= 0) {
                    if (productID1 > 0 && rs.getInt(2) == taxID) {
                        productID2 = rs.getInt(1);
                    } else {
                        productID1 = rs.getInt(1);
                        taxID = rs.getInt(2);
                        taxRate = rs.getBigDecimal(3);
                    }
                }
            }
        }
    }

    /**
     * Cliente activo, con direccion y CUIT, cuya categoria de IVA acepta (o no) la letra frente a la de la compania.
     * Todas sus direcciones activas tienen provincia: el endpoint la exige (ver customerAddressWithoutRegionShouldBeRejected)
     */
    private int findCustomer(String letra, int companyIVA, boolean accepted) throws SQLException {
        String accepts = "EXISTS (SELECT 1 FROM C_Letra_Acepta_IVA la JOIN C_Letra_Comprobante lc ON lc.C_Letra_Comprobante_ID = la.C_Letra_Comprobante_ID " +
                " WHERE la.IsActive = 'Y' AND la.Categoria_Vendor = ? AND la.Categoria_Customer = bp.C_Categoria_Iva_ID AND lc.Letra = ?)";
        String sql = "SELECT bp.C_BPartner_ID FROM C_BPartner bp " +
                " WHERE bp.AD_Client_ID = ? AND bp.IsActive = 'Y' AND bp.TrxEnabled = 'Y' AND bp.C_Categoria_Iva_ID IS NOT NULL " +
                "   AND EXISTS (SELECT 1 FROM C_BPartner_Location l WHERE l.C_BPartner_ID = bp.C_BPartner_ID AND l.IsActive = 'Y') " +
                "   AND NOT EXISTS (SELECT 1 FROM C_BPartner_Location l JOIN C_Location lo ON lo.C_Location_ID = l.C_Location_ID " +
                "        WHERE l.C_BPartner_ID = bp.C_BPartner_ID AND l.IsActive = 'Y' AND lo.C_Region_ID IS NULL) " +
                (accepted
                        ? " AND " + accepts + " AND length(regexp_replace(COALESCE(bp.TaxID, ''), '[^0-9]', '', 'g')) = 11 "
                        // Para el rollback: consumidor final, que no acepta la letra. Su IVA sale del articulo, asi que la
                        // venta pasa las validaciones y falla recien al guardar la factura, con el pedido ya creado
                        : " AND NOT " + accepts + " AND bp.C_Categoria_Iva_ID IN (SELECT C_Categoria_Iva_ID FROM C_Categoria_Iva WHERE Codigo = 1) ") +
                " ORDER BY bp.C_BPartner_ID DESC LIMIT 1";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, CLIENT_ID);
            ps.setInt(2, companyIVA);
            ps.setString(3, letra);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private void assumeData() {
        assumeTrue(posID > 0, "No hay un TPV con lista sin impuesto incluido y pedido estandar con tipo de remito");
        assumeTrue(warehouseID > 0, "No hay almacen");
        assumeTrue(customerID > 0, "No hay un tipo de factura SF con un cliente que acepte su letra");
        assumeTrue(productID1 > 0 && productID2 > 0, "No hay dos articulos de stock con el mismo IVA");
    }

    private String documentNo(int number) {
        return letter + String.format("%04d%08d", posNumber, number);
    }

    private BigDecimal tax(BigDecimal net) {
        return net.multiply(taxRate).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
    }

    /**
     * Venta con dos lineas y un descuento de cabecera: 2 x 100,00 + 3 x 33,33 = 299,99; menos 10,00 = 289,99 de neto.
     */
    private Map<String, Object> sale(String externalID, int customer, int number) {
        BigDecimal net = new BigDecimal("289.99");
        BigDecimal iva = tax(net);
        Map<String, Object> invoice = new LinkedHashMap<>();
        invoice.put("c_doctype_id", docTypeID);
        invoice.put("documentno", documentNo(number));
        invoice.put("cae", "76123456789012");
        invoice.put("vtocae", "2023-06-11");
        invoice.put("netamount", net);
        invoice.put("taxamount", iva);
        invoice.put("perceptionamount", BigDecimal.ZERO);
        invoice.put("grandtotal", net.add(iva));

        Map<String, Object> sale = new LinkedHashMap<>();
        sale.put("externalsource", "lyrestapi-tests");
        sale.put("externalid", runID + "-" + externalID);
        sale.put("c_pos_id", posID);
        sale.put("m_warehouse_id", warehouseID);
        sale.put("dateinvoiced", TEST_DATE);
        sale.put("c_bpartner_id", customer);
        sale.put("invoice", invoice);
        sale.put("lines", Arrays.asList(
                line(productID1, "2", "100.00", "200.00"),
                line(productID2, "3", "33.33", "99.99")));
        Map<String, Object> discount = new LinkedHashMap<>();
        discount.put("kind", "customer");
        discount.put("amount", new BigDecimal("10.00"));
        sale.put("headerdiscounts", Collections.singletonList(discount));
        Map<String, Object> tax = new LinkedHashMap<>();
        tax.put("c_tax_id", taxID);
        tax.put("taxbaseamt", net);
        tax.put("taxamt", iva);
        sale.put("taxes", Collections.singletonList(tax));
        return sale;
    }

    private Map<String, Object> line(int product, String qty, String price, String net) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("m_product_id", product);
        line.put("qty", new BigDecimal(qty));
        line.put("priceactual", new BigDecimal(price));
        line.put("linediscountamt", BigDecimal.ZERO);
        line.put("linenetamt", new BigDecimal(net));
        return line;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> invoiceOf(Map<String, Object> sale) {
        return (Map<String, Object>) sale.get("invoice");
    }

    private String marker(Map<String, Object> sale) {
        return sale.get("externalsource") + ":" + sale.get("externalid");
    }

    private ResponseEntity<String> post(Map<String, Object> sale) throws Exception {
        return restTemplate.exchange(getBaseURL("sales"), HttpMethod.POST,
                new HttpEntity<>(mapper.writeValueAsString(sale), getAuthHeaders()), String.class);
    }

    private BigDecimal onHand(int product) {
        BigDecimal qty = bd(
                "SELECT COALESCE(SUM(s.QtyOnHand), 0) FROM M_Storage s JOIN M_Locator l ON l.M_Locator_ID = s.M_Locator_ID " +
                " WHERE s.M_Product_ID = ? AND l.M_Warehouse_ID = ?", product, warehouseID);
        return qty == null ? BigDecimal.ZERO : qty;
    }

    private int count(String sql, Object... params) {
        BigDecimal value = bd(sql, params);
        return value == null ? 0 : value.intValue();
    }

    /** Primer valor numerico de una consulta con parametros (DB.getSQLValueBD solo acepta uno) */
    private BigDecimal bd(String sql, Object... params) {
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            for (int i = 0; i < params.length; i++)
                ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private void assertNothingCreated(Map<String, Object> sale) {
        String marker = marker(sale);
        assertThat(count("SELECT COUNT(*) FROM C_Order WHERE Description = ?", marker)).isZero();
        assertThat(count("SELECT COUNT(*) FROM C_Invoice WHERE Description = ?", marker)).isZero();
        assertThat(count("SELECT COUNT(*) FROM M_InOut WHERE Description = ?", marker)).isZero();
    }

    // =====================================================================================================
    // Tests
    // =====================================================================================================

    @Test
    @Order(10)
    void saleShouldCreateOrderInvoiceAndShipment() throws Exception {
        assumeData();
        mainSale = sale("principal", customerID, nextNumber);
        BigDecimal stock1 = onHand(productID1);
        BigDecimal stock2 = onHand(productID2);

        ResponseEntity<String> response = post(mainSale);
        assertThat(response.getStatusCode().value()).as(response.getBody()).isEqualTo(200);
        JsonNode body = mapper.readTree(response.getBody());
        assertThat(body.get("created").asBoolean()).isTrue();
        invoiceID = body.get("c_invoice_id").asInt();
        orderID = body.get("c_order_id").asInt();
        inOutID = body.get("m_inout_id").asInt();

        // Factura: el numero, el CAE y los montos autorizados, sin recalcular
        Map<String, Object> invoice = invoiceOf(mainSale);
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT DocumentNo, DocStatus, ManualDocumentNo, cae, PaymentRule, CreateCashLine, NetAmount, GrandTotal, " +
                " ChargeAmt, C_Charge_ID, C_Order_ID, Description, InitialCurrentAccountAmt FROM C_Invoice WHERE C_Invoice_ID = ?", null)) {
            ps.setInt(1, invoiceID);
            try (ResultSet rs = ps.executeQuery()) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getString(1)).isEqualTo(invoice.get("documentno"));
                assertThat(rs.getString(2)).isEqualTo("CO");
                assertThat(rs.getString(3)).isEqualTo("Y");
                assertThat(rs.getString(4)).isEqualTo("76123456789012");
                assertThat(rs.getString(5)).isEqualTo("B");
                assertThat(rs.getString(6)).isEqualTo("N");
                assertThat(rs.getBigDecimal(7)).isEqualByComparingTo((BigDecimal) invoice.get("netamount"));
                assertThat(rs.getBigDecimal(8)).isEqualByComparingTo((BigDecimal) invoice.get("grandtotal"));
                assertThat(rs.getBigDecimal(9)).isEqualByComparingTo("-10.00");
                assertThat(rs.getInt(10)).isPositive();
                assertThat(rs.getInt(11)).isEqualTo(orderID);
                assertThat(rs.getString(12)).isEqualTo(marker(mainSale));
                assertThat(rs.getBigDecimal(13)).isEqualByComparingTo((BigDecimal) invoice.get("grandtotal"));
            }
        }
        assertThat(bd("SELECT TaxBaseAmt FROM C_InvoiceTax WHERE C_Invoice_ID = ? AND C_Tax_ID = ?", invoiceID, taxID))
                .isEqualByComparingTo((BigDecimal) invoice.get("netamount"));
        assertThat(bd("SELECT TaxAmt FROM C_InvoiceTax WHERE C_Invoice_ID = ? AND C_Tax_ID = ?", invoiceID, taxID))
                .isEqualByComparingTo((BigDecimal) invoice.get("taxamount"));
        // El descuento de cabecera repartido en las lineas, al centavo
        assertThat(DB.getSQLValueBD(null, "SELECT SUM(DocumentDiscountAmt) FROM C_InvoiceLine WHERE C_Invoice_ID = ?", invoiceID))
                .isEqualByComparingTo("10.00");
        assertThat(DB.getSQLValueBD(null, "SELECT SUM(LineNetAmt) FROM C_InvoiceLine WHERE C_Invoice_ID = ?", invoiceID))
                .isEqualByComparingTo("299.99");

        // Pedido completo, con entrega forzada y sin reservas pendientes
        assertThat(DB.getSQLValueString(null, "SELECT DocStatus || DeliveryRule FROM C_Order WHERE C_Order_ID = ?", orderID)).isEqualTo("COF");
        assertThat(DB.getSQLValueBD(null, "SELECT SUM(QtyReserved) FROM C_OrderLine WHERE C_Order_ID = ?", orderID)).isEqualByComparingTo("0");
        assertThat(DB.getSQLValueBD(null, "SELECT SUM(QtyInvoiced) FROM C_OrderLine WHERE C_Order_ID = ?", orderID)).isEqualByComparingTo("5");

        // Remito completo en el almacen pedido, y el stock bajo (aunque quede negativo)
        assertThat(DB.getSQLValueString(null, "SELECT DocStatus FROM M_InOut WHERE M_InOut_ID = ?", inOutID)).isEqualTo("CO");
        assertThat(DB.getSQLValue(null, "SELECT M_Warehouse_ID FROM M_InOut WHERE M_InOut_ID = ?", inOutID)).isEqualTo(warehouseID);
        assertThat(onHand(productID1)).isEqualByComparingTo(stock1.subtract(new BigDecimal("2")));
        assertThat(onHand(productID2)).isEqualByComparingTo(stock2.subtract(new BigDecimal("3")));
    }

    @Test
    @Order(20)
    void retryShouldReturnTheSameDocumentsWithoutCreatingAnything() throws Exception {
        assumeTrue(invoiceID > 0, "Depende de la venta principal");
        ResponseEntity<String> response = post(mainSale);
        assertThat(response.getStatusCode().value()).as(response.getBody()).isEqualTo(200);
        JsonNode body = mapper.readTree(response.getBody());
        assertThat(body.get("created").asBoolean()).isFalse();
        assertThat(body.get("c_invoice_id").asInt()).isEqualTo(invoiceID);
        assertThat(body.get("c_order_id").asInt()).isEqualTo(orderID);
        assertThat(body.get("m_inout_id").asInt()).isEqualTo(inOutID);
        assertThat(count("SELECT COUNT(*) FROM C_Order WHERE Description = ?", marker(mainSale))).isEqualTo(1);
    }

    @Test
    @Order(25)
    void retryWithOtherDataShouldBeRejected() throws Exception {
        assumeTrue(invoiceID > 0, "Depende de la venta principal");
        BigDecimal grandTotal = (BigDecimal) invoiceOf(mainSale).get("grandtotal");

        // El mismo comprobante con otro total: no es un reintento, el sistema emisor tiene otra venta
        Map<String, Object> otherTotal = new LinkedHashMap<>(mainSale);
        Map<String, Object> invoice = new LinkedHashMap<>(invoiceOf(mainSale));
        invoice.put("grandtotal", grandTotal.add(new BigDecimal("0.01")));
        otherTotal.put("invoice", invoice);
        ResponseEntity<String> response = post(otherTotal);
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody()).contains("ya esta registrado").contains("C_Invoice_ID=" + invoiceID)
                .contains("invoice.grandtotal " + grandTotal.toPlainString() + " en Libertya");

        // El mismo comprobante a otro cliente
        if (otherCustomerID > 0) {
            Map<String, Object> otherCustomer = new LinkedHashMap<>(mainSale);
            otherCustomer.put("c_bpartner_id", otherCustomerID);
            response = post(otherCustomer);
            assertThat(response.getStatusCode().value()).isEqualTo(409);
            assertThat(response.getBody()).contains("c_bpartner_id " + customerID + " en Libertya");
        }

        // No se creo ni se modifico nada
        assertThat(count("SELECT COUNT(*) FROM C_Order WHERE Description = ?", marker(mainSale))).isEqualTo(1);
        assertThat(bd("SELECT GrandTotal FROM C_Invoice WHERE C_Invoice_ID = ?", invoiceID)).isEqualByComparingTo(grandTotal);
    }

    @Test
    @Order(30)
    void numberUsedByAnotherSaleShouldBeRejected() throws Exception {
        assumeTrue(invoiceID > 0, "Depende de la venta principal");
        Map<String, Object> other = sale("mismo-numero", customerID, nextNumber);
        ResponseEntity<String> response = post(other);
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody()).contains("ya lo usa otra venta");
        assertNothingCreated(other);
    }

    @Test
    @Order(40)
    void nonFiscalOrElectronicDocTypeShouldBeRejected() throws Exception {
        assumeData();
        int otherDocType = DB.getSQLValue(null,
                "SELECT C_DocType_ID FROM C_DocType WHERE AD_Client_ID = ? AND DocBaseType = 'ARI' AND IsSOTrx = 'Y' AND IsActive = 'Y' " +
                " AND (COALESCE(docsubtypeinv, '') <> 'SF' OR iselectronic = 'Y' OR IsFiscal = 'Y') ORDER BY C_DocType_ID LIMIT 1", CLIENT_ID);
        assumeTrue(otherDocType > 0, "No hay un tipo de factura que no sea SF");
        Map<String, Object> sale = sale("tipo-no-sf", customerID, nextNumber + 2);
        invoiceOf(sale).put("c_doctype_id", otherDocType);
        ResponseEntity<String> response = post(sale);
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody()).containsAnyOf("Fiscal (SF)", "impresora fiscal");
        assertNothingCreated(sale);
    }

    @Test
    @Order(50)
    void amountsThatDoNotAddUpShouldBeRejected() throws Exception {
        assumeData();
        Map<String, Object> sale = sale("montos", customerID, nextNumber + 2);
        invoiceOf(sale).put("grandtotal", ((BigDecimal) invoiceOf(sale).get("grandtotal")).add(new BigDecimal("0.01")));
        ResponseEntity<String> response = post(sale);
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody()).contains("no cierran");
        assertNothingCreated(sale);
    }

    @Test
    @Order(60)
    void failureAfterTheOrderShouldRollBackEverything() throws Exception {
        assumeData();
        assumeTrue(otherCustomerID > 0, "No hay un consumidor final que no acepte la letra del tipo");
        // El pedido se crea y se completa; la factura falla al guardarse porque la letra no corresponde al cliente
        Map<String, Object> sale = sale("rollback", otherCustomerID, nextNumber + 2);
        ResponseEntity<String> response = post(sale);
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody()).startsWith("Factura");
        assertNothingCreated(sale);
    }

    @Test
    @Order(70)
    void withPOSJournalTheInvoiceShouldGoToTheDraftJournalOfThePOS() throws Exception {
        assumeData();
        assumeTrue("Y".equals(DB.getSQLValueString(null, "SELECT IsPOSJournalActive FROM AD_ClientInfo WHERE AD_Client_ID = ?", CLIENT_ID)),
                "La compania no tiene caja diaria activa");
        List<Integer> drafts = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT C_POSJournal_ID FROM C_POSJournal WHERE C_POS_ID = ? AND DocStatus = 'DR' AND IsActive = 'Y'", null)) {
            ps.setInt(1, posID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    drafts.add(rs.getInt(1));
            }
        }
        assumeTrue(drafts.size() <= 1, "El TPV tiene mas de una caja diaria en borrador");
        int journalID = drafts.isEmpty() ? createDraftJournal() : drafts.get(0);
        assumeTrue(journalID > 0, "No se pudo crear la caja diaria en borrador del TPV");

        String previous = DB.getSQLValueString(null, "SELECT POSJournalApplication FROM AD_ClientInfo WHERE AD_Client_ID = ?", CLIENT_ID);
        DB.executeUpdate("UPDATE AD_ClientInfo SET POSJournalApplication = 'B' WHERE AD_Client_ID = " + CLIENT_ID, null);
        try {
            Map<String, Object> sale = sale("caja-diaria", customerID, nextNumber + 1);
            ResponseEntity<String> response = post(sale);
            assertThat(response.getStatusCode().value()).as(response.getBody()).isEqualTo(200);
            int invoice = mapper.readTree(response.getBody()).get("c_invoice_id").asInt();
            assertThat(DB.getSQLValue(null, "SELECT C_POSJournal_ID FROM C_Invoice WHERE C_Invoice_ID = ?", invoice)).isEqualTo(journalID);
            assertThat(DB.getSQLValueString(null, "SELECT DocStatus FROM C_POSJournal WHERE C_POSJournal_ID = ?", journalID)).isEqualTo("DR");
        } finally {
            DB.executeUpdate("UPDATE AD_ClientInfo SET POSJournalApplication = " + (previous == null ? "NULL" : "'" + previous + "'") +
                    " WHERE AD_Client_ID = " + CLIENT_ID, null);
        }
    }

    /** La caja diaria en borrador del TPV, como se crea en la ventana: nunca se abre */
    private int createDraftJournal() {
        MPOSJournal journal = new MPOSJournal(Env.getCtx(), 0, null);
        journal.setClientOrg(CLIENT_ID, posOrgID);
        journal.setC_POS_ID(posID);
        journal.setAD_User_ID(DB.getSQLValue(null, "SELECT SalesRep_ID FROM C_POS WHERE C_POS_ID = ?", posID));
        journal.setDateTrx(Timestamp.valueOf(TEST_DATE));
        journal.setDocStatus(MPOSJournal.DOCSTATUS_Drafted);
        journal.setDocAction(DocAction.ACTION_Prepare);
        return journal.save() ? journal.getC_POSJournal_ID() : -1;
    }

    @Test
    @Order(80)
    void incompleteRequestShouldBeRejected() throws Exception {
        assumeData();
        Map<String, Object> sale = sale("incompleta", customerID, nextNumber + 2);
        sale.remove("m_warehouse_id");
        ResponseEntity<String> response = post(sale);
        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody()).contains("m_warehouse_id");
        assertNothingCreated(sale);
    }

    @Test
    @Order(90)
    void customerAddressWithoutRegionShouldBeRejected() throws Exception {
        assumeData();
        int countryID = DB.getSQLValue(null,
                "SELECT l.C_Country_ID FROM C_BPartner_Location bl JOIN C_Location l ON l.C_Location_ID = bl.C_Location_ID " +
                " WHERE bl.C_BPartner_ID = ? AND bl.IsActive = 'Y' ORDER BY bl.C_BPartner_Location_ID LIMIT 1", customerID);
        assumeTrue("Y".equals(DB.getSQLValueString(null, "SELECT HasRegion FROM C_Country WHERE C_Country_ID = ?", countryID)),
                "El pais de la direccion del cliente no tiene provincias");

        // Una direccion con la provincia solo como texto (RegionName): el remito no la acepta
        MLocation location = new MLocation(Env.getCtx(), countryID, 0, "lyrestapi-tests", null);
        location.setClientOrg(CLIENT_ID, 0);
        location.setRegionName("Buenos Aires");
        assumeTrue(location.save(), "No se pudo crear el domicilio de prueba");
        MBPartnerLocation bpLocation = new MBPartnerLocation(new MBPartner(Env.getCtx(), customerID, null));
        bpLocation.setC_Location_ID(location.getC_Location_ID());
        bpLocation.setName("lyrestapi-tests sin provincia");
        try {
            assumeTrue(bpLocation.save(), "No se pudo crear la direccion de prueba del cliente");
            Map<String, Object> sale = sale("sin-provincia", customerID, nextNumber + 2);
            sale.put("c_bpartner_location_id", bpLocation.getC_BPartner_Location_ID());
            ResponseEntity<String> response = post(sale);
            assertThat(response.getStatusCode().value()).isEqualTo(409);
            assertThat(response.getBody()).startsWith("Configuracion: la direccion " + bpLocation.getC_BPartner_Location_ID())
                    .contains("no tiene provincia");
            assertNothingCreated(sale);
        } finally {
            if (bpLocation.getC_BPartner_Location_ID() > 0)
                bpLocation.delete(true);
            location.delete(true);
        }
    }
}
