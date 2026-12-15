package org.libertya.api.service;

import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.security.ClientOrgAuth;
import org.libertya.api.stub.model.Sale;
import org.libertya.api.stub.model.SaleHeaderDiscount;
import org.libertya.api.stub.model.SaleInvoice;
import org.libertya.api.stub.model.SaleLine;
import org.libertya.api.stub.model.SaleResult;
import org.libertya.api.stub.model.SaleTax;
import org.openXpertya.model.CalloutInvoiceExt;
import org.openXpertya.model.MBPartner;
import org.openXpertya.model.MBPartnerLocation;
import org.openXpertya.model.MDocType;
import org.openXpertya.model.MDocumentDiscount;
import org.openXpertya.model.MInOut;
import org.openXpertya.model.MInOutLine;
import org.openXpertya.model.MInvoice;
import org.openXpertya.model.MInvoiceLine;
import org.openXpertya.model.MInvoiceTax;
import org.openXpertya.model.MLetraComprobante;
import org.openXpertya.model.MLocation;
import org.openXpertya.model.MOrder;
import org.openXpertya.model.MOrderLine;
import org.openXpertya.model.MOrderTax;
import org.openXpertya.model.MPOS;
import org.openXpertya.model.MPriceList;
import org.openXpertya.model.MProduct;
import org.openXpertya.model.MStorage;
import org.openXpertya.model.MTax;
import org.openXpertya.model.MTaxCategory;
import org.openXpertya.model.MWarehouse;
import org.openXpertya.model.PO;
import org.openXpertya.model.Tax;
import org.openXpertya.model.X_AD_ClientInfo;
import org.openXpertya.model.X_C_DocType;
import org.openXpertya.model.X_C_DocumentDiscount;
import org.openXpertya.model.X_C_Invoice;
import org.openXpertya.model.X_C_Order;
import org.openXpertya.model.X_C_POSJournal;
import org.openXpertya.process.DocAction;
import org.openXpertya.util.CLogger;
import org.openXpertya.util.DB;
import org.openXpertya.util.Env;
import org.openXpertya.util.Msg;
import org.openXpertya.util.Trx;
import org.openXpertya.util.Util;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Venta de mostrador ya emitida en otro sistema (POST /v1.0/sales): pedido, factura y remito en una sola transaccion.
 *
 * La factura ya tiene numero y CAE, y la mercaderia ya se entrego. Libertya no pide nada a AFIP, no imprime y no
 * recalcula lo que ya se autorizo: los impuestos de la factura son los del request (modo TPV del core, como hace el TPV
 * de escritorio) y sus totales, los autorizados. Guia de uso: docs/referencia/ventas-api.md.
 *
 * No extiende AbstractService a proposito: crea tres documentos, devuelve varios ids, distingue "creado" de "ya
 * existia" y tiene que deshacer todo ante cualquier Throwable. AbstractService.create() devuelve un solo id y solo
 * atrapa Exception, y Trx.close() commitea: un Error durante el completado dejaria documentos a medias.
 *
 * Orden: (1) lo minimo para el lock (tipo y numero), (2) lock del tipo de documento y busqueda de la venta existente,
 * que tiene que coincidir con el request, (3) el resto de las validaciones, sin escribir nada, (4) pedido, factura y
 * remito, (5) commit.
 *
 * Diseno, decisiones y evidencia del core: docs/planes/plan-ventas.md.
 */
@Service
public class SaleService {

    private static final CLogger log = CLogger.getCLogger(SaleService.class);

    /** Escala de los importes (centavos) */
    private static final int AMT_SCALE = 2;

    /** Escala con la que la base guarda los precios unitarios: numeric(22,4) en C_OrderLine y C_InvoiceLine */
    private static final int PRICE_SCALE = 4;

    /** Letra + punto de venta (4) + numero (8). Ej. B000900000042 */
    private static final Pattern DOCUMENT_NO = Pattern.compile("^([A-Z])(\\d{4})(\\d{8})$");

    /** Largo de C_Invoice.Description, donde va la marca externalsource:externalid */
    private static final int MAX_MARKER_LENGTH = 255;

    public static final String DISCOUNT_KIND_CUSTOMER = "customer";
    public static final String DISCOUNT_KIND_PAYMENT = "payment";

    // =====================================================================================================
    // Punto de entrada
    // =====================================================================================================

    /**
     * Registra la venta. Responde los mismos ids si la venta ya existia (created=false).
     *
     * @throws ModelException ante un request invalido, configuracion incompleta o un error del core. No queda nada creado
     * @throws AuthException  si el token no tiene acceso a alguno de los registros
     */
    public SaleResult register(UserInfo info, Sale sale) throws ModelException, AuthException {
        Key key = validateKey(info, sale);

        Trx trx = Trx.createTrx(Trx.createTrxName("Sale"));
        String trxName = trx.getTrxName();
        boolean committed = false;
        try {
            lockDocType(trx, key.docTypeID);

            SaleResult existing = findExisting(info, sale, key, trxName);
            if (existing != null)
                return existing;

            Plan plan = validate(info, sale, key);
            SaleResult result = create(plan, trxName);

            if (!trx.commit())
                throw new ModelException("No se pudo confirmar la transaccion de la venta");
            committed = true;
            return result;
        } catch (ModelException | AuthException e) {
            throw e;
        } catch (Exception e) {
            log.severe("Error registrando la venta " + key.marker + ": " + e);
            throw new ModelException("Error registrando la venta: " + e.getMessage());
        } finally {
            // Cualquier Throwable, incluido un Error (NoSuchMethodError, NoClassDefFoundError), deshace todo.
            // close(false): Trx.close() commitea lo pendiente.
            if (!committed)
                trx.rollback();
            trx.close(false);
        }
    }

    // =====================================================================================================
    // (1) Lo minimo para el lock
    // =====================================================================================================

    protected Key validateKey(UserInfo info, Sale sale) throws ModelException {
        if (sale == null)
            throw new ModelException("Falta el cuerpo de la venta");
        Key key = new Key();
        String source = trimToNull(sale.getExternalsource());
        String id = trimToNull(sale.getExternalid());
        if (source == null || id == null)
            throw new ModelException("Faltan externalsource y externalid: son la marca de la venta");
        key.marker = source + ":" + id;
        if (key.marker.length() > MAX_MARKER_LENGTH)
            throw new ModelException("externalsource:externalid supera los " + MAX_MARKER_LENGTH + " caracteres");

        SaleInvoice invoice = sale.getInvoice();
        if (invoice == null)
            throw new ModelException("Falta invoice");
        key.docTypeID = required(invoice.getCDoctypeId(), "invoice.c_doctype_id");
        String documentNo = trimToNull(invoice.getDocumentno());
        if (documentNo == null)
            throw new ModelException("Falta invoice.documentno");
        Matcher m = DOCUMENT_NO.matcher(documentNo);
        if (!m.matches())
            throw new ModelException("invoice.documentno " + documentNo + " no tiene el formato letra + punto de venta (4 digitos) + numero (8 digitos), ej. B000900000042");
        key.documentNo = documentNo;
        key.letter = m.group(1);
        key.posNumber = Integer.parseInt(m.group(2));
        key.number = Integer.parseInt(m.group(3));
        if (key.posNumber == 0 || key.number == 0)
            throw new ModelException("invoice.documentno " + documentNo + ": el punto de venta y el numero tienen que ser mayores que cero");

        // El tipo tiene que existir y ser de la compania del token antes de bloquearlo
        MDocType docType = new MDocType(info.getCtx(), key.docTypeID, null);
        if (docType.getID() <= 0 || docType.getAD_Client_ID() != info.getClientID())
            throw new ModelException("Factura: el tipo de documento " + key.docTypeID + " no existe en la compania");
        return key;
    }

    // =====================================================================================================
    // (2) Lock e idempotencia
    // =====================================================================================================

    /**
     * Bloquea la fila del tipo de documento de la factura hasta el fin de la transaccion. Serializa las ventas de ese
     * tipo: sin esto, dos requests con el mismo numero pasan los dos el control de repetidos del core (es un SELECT en
     * prepareIt y no hay indice unico sobre el numero). Se ejecuta directo sobre la conexion de la transaccion, como
     * MSequence con AD_Sequence.
     */
    protected void lockDocType(Trx trx, int docTypeID) throws SQLException {
        try (PreparedStatement ps = trx.getConnection().prepareStatement(
                "SELECT C_DocType_ID FROM C_DocType WHERE C_DocType_ID = ? FOR UPDATE")) {
            ps.setInt(1, docTypeID);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
            }
        }
    }

    /**
     * Busca la factura de venta completa (CO/CL) con ese tipo y numero. Si existe y tiene la marca de esta venta, es un
     * reintento: devuelve sus ids, siempre que el request traiga la misma venta (checkSameSale). Si tiene otra marca,
     * el numero lo usa otra venta.
     */
    protected SaleResult findExisting(UserInfo info, Sale sale, Key key, String trxName) throws ModelException, SQLException {
        String sql = "SELECT C_Invoice_ID, C_Order_ID, COALESCE(Description, '') FROM C_Invoice " +
                " WHERE AD_Client_ID = ? AND IsSOTrx = 'Y' AND C_DocTypeTarget_ID = ? AND DocumentNo = ? " +
                " AND DocStatus IN ('CO', 'CL') ORDER BY C_Invoice_ID";
        int invoiceID = 0;
        int orderID = 0;
        String description = null;
        try (PreparedStatement ps = DB.prepareStatement(sql, trxName)) {
            ps.setInt(1, info.getClientID());
            ps.setInt(2, key.docTypeID);
            ps.setString(3, key.documentNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    return null;
                invoiceID = rs.getInt(1);
                orderID = rs.getInt(2);
                description = rs.getString(3);
            }
        }
        if (!description.contains(key.marker))
            throw new ModelException(String.format(
                    "Factura: el numero %s ya lo usa otra venta (C_Invoice_ID=%d, descripcion '%s'). No se creo nada",
                    key.documentNo, invoiceID, description));
        checkSameSale(sale, key, invoiceID, trxName);

        SaleResult result = new SaleResult();
        result.setCreated(false);
        result.setCInvoiceId(invoiceID);
        if (orderID > 0) {
            result.setCOrderId(orderID);
            int inOutID = DB.getSQLValue(trxName,
                    "SELECT M_InOut_ID FROM M_InOut WHERE C_Order_ID = ? AND DocStatus IN ('CO', 'CL') ORDER BY M_InOut_ID LIMIT 1",
                    orderID);
            if (inOutID > 0)
                result.setMInoutId(inOutID);
        }
        return result;
    }

    /**
     * Un reintento tiene que traer la misma venta. Si llega otra cosa con el mismo comprobante, algo esta mal en el
     * sistema que la emitio y conviene que lo vea: 409 en lugar de created=false. Se compara lo que muestra el libro IVA
     * (cliente, neto, IVA, percepciones, total y cada impuesto) y el CAE, si viene en los dos. Las lineas y la fecha no:
     * los totales autorizados ya las reflejan.
     *
     * No se corre validate(): controla la configuracion de hoy (TPV, caja diaria, articulos activos), que puede haber
     * cambiado desde la venta original sin que eso invalide un reintento.
     */
    protected void checkSameSale(Sale sale, Key key, int invoiceID, String trxName) throws ModelException, SQLException {
        SaleInvoice invoice = sale.getInvoice();
        int bpartnerID = required(sale.getCBpartnerId(), "c_bpartner_id");
        BigDecimal netAmount = amount(invoice.getNetamount(), "invoice.netamount");
        BigDecimal taxAmount = amount(invoice.getTaxamount(), "invoice.taxamount");
        BigDecimal perceptionAmount = invoice.getPerceptionamount() == null ? BigDecimal.ZERO.setScale(AMT_SCALE) : amount(invoice.getPerceptionamount(), "invoice.perceptionamount");
        BigDecimal grandTotal = amount(invoice.getGrandtotal(), "invoice.grandtotal");
        String cae = trimToNull(invoice.getCae());

        // c_tax_id -> {base, impuesto}
        Map<Integer, BigDecimal[]> requested = new LinkedHashMap<>();
        if (sale.getTaxes() != null) {
            int n = 0;
            for (SaleTax t : sale.getTaxes()) {
                n++;
                if (t == null)
                    throw new ModelException("taxes[" + n + "] vacio");
                int taxID = required(t.getCTaxId(), "taxes[" + n + "].c_tax_id");
                BigDecimal[] amounts = { amount(t.getTaxbaseamt(), "taxes[" + n + "].taxbaseamt"), amount(t.getTaxamt(), "taxes[" + n + "].taxamt") };
                if (requested.put(taxID, amounts) != null)
                    throw new ModelException("El impuesto " + taxID + " esta repetido en taxes");
            }
        }

        List<String> diffs = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT C_BPartner_ID, NetAmount, GrandTotal, cae FROM C_Invoice WHERE C_Invoice_ID = ?", trxName)) {
            ps.setInt(1, invoiceID);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt(1) != bpartnerID)
                    diffs.add(String.format("c_bpartner_id %d en Libertya y %d en el request", rs.getInt(1), bpartnerID));
                compareAmount(diffs, "invoice.netamount", rs.getBigDecimal(2), netAmount);
                compareAmount(diffs, "invoice.grandtotal", rs.getBigDecimal(3), grandTotal);
                String storedCae = trimToNull(rs.getString(4));
                if (cae != null && storedCae != null && !cae.equals(storedCae))
                    diffs.add(String.format("invoice.cae %s en Libertya y %s en el request", storedCae, cae));
            }
        }

        Map<Integer, BigDecimal[]> stored = new LinkedHashMap<>();
        BigDecimal storedTax = BigDecimal.ZERO;
        BigDecimal storedPerception = BigDecimal.ZERO;
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT it.C_Tax_ID, it.TaxBaseAmt, it.TaxAmt, t.IsPercepcion FROM C_InvoiceTax it " +
                " JOIN C_Tax t ON t.C_Tax_ID = it.C_Tax_ID WHERE it.C_Invoice_ID = ? ORDER BY it.C_Tax_ID", trxName)) {
            ps.setInt(1, invoiceID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    stored.put(rs.getInt(1), new BigDecimal[] { rs.getBigDecimal(2), rs.getBigDecimal(3) });
                    if ("Y".equals(rs.getString(4)))
                        storedPerception = storedPerception.add(rs.getBigDecimal(3));
                    else
                        storedTax = storedTax.add(rs.getBigDecimal(3));
                }
            }
        }
        compareAmount(diffs, "invoice.taxamount", storedTax, taxAmount);
        compareAmount(diffs, "invoice.perceptionamount", storedPerception, perceptionAmount);
        for (Map.Entry<Integer, BigDecimal[]> e : requested.entrySet()) {
            BigDecimal[] s = stored.get(e.getKey());
            if (s == null) {
                diffs.add("taxes: la factura no tiene el impuesto C_Tax_ID=" + e.getKey());
                continue;
            }
            compareAmount(diffs, "taxes C_Tax_ID=" + e.getKey() + " taxbaseamt", s[0], e.getValue()[0]);
            compareAmount(diffs, "taxes C_Tax_ID=" + e.getKey() + " taxamt", s[1], e.getValue()[1]);
        }
        for (Integer taxID : stored.keySet()) {
            if (!requested.containsKey(taxID))
                diffs.add("taxes: falta el impuesto C_Tax_ID=" + taxID + ", que tiene la factura");
        }

        if (!diffs.isEmpty())
            throw new ModelException(String.format(
                    "Factura: el numero %s ya esta registrado para la venta %s (C_Invoice_ID=%d) con otros datos: %s. No se creo ni se modifico nada",
                    key.documentNo, key.marker, invoiceID, String.join("; ", diffs)));
    }

    private static void compareAmount(List<String> diffs, String field, BigDecimal stored, BigDecimal requested) {
        BigDecimal s = scale(stored);
        if (s.compareTo(requested) != 0)
            diffs.add(String.format("%s %s en Libertya y %s en el request", field, s.toPlainString(), requested.toPlainString()));
    }

    // =====================================================================================================
    // (3) Validaciones previas, sin escribir nada
    // =====================================================================================================

    protected Plan validate(UserInfo info, Sale sale, Key key) throws ModelException, AuthException {
        Plan plan = new Plan();
        plan.key = key;
        plan.ctx = new Properties();
        plan.ctx.putAll(info.getCtx());
        Properties ctx = plan.ctx;
        int clientID = info.getClientID();

        // --- Almacen: define la organizacion de los tres documentos
        int warehouseID = required(sale.getMWarehouseId(), "m_warehouse_id");
        MWarehouse warehouse = MWarehouse.get(ctx, warehouseID);
        if (warehouse == null || warehouse.getID() <= 0 || warehouse.getAD_Client_ID() != clientID)
            throw new ModelException("El almacen " + warehouseID + " no existe en la compania");
        if (!warehouse.isActive())
            throw new ModelException("El almacen " + warehouseID + " esta inactivo");
        if (warehouse.getAD_Org_ID() <= 0)
            throw new ModelException("El almacen " + warehouseID + " no tiene organizacion: los documentos van en la organizacion del almacen");
        ClientOrgAuth.validate(info, warehouse);
        plan.warehouseID = warehouseID;
        plan.orgID = warehouse.getAD_Org_ID();
        Env.setContext(ctx, "#AD_Org_ID", plan.orgID);

        // --- TPV: lista de precios, tipo de pedido y vendedor
        int posID = required(sale.getCPosId(), "c_pos_id");
        MPOS pos = new MPOS(ctx, posID, null);
        if (pos.getID() <= 0 || pos.getAD_Client_ID() != clientID)
            throw new ModelException("El TPV " + posID + " no existe en la compania");
        if (!pos.isActive())
            throw new ModelException("El TPV " + posID + " esta inactivo");
        ClientOrgAuth.validate(info, pos);
        plan.posID = posID;

        if (pos.getM_PriceList_ID() <= 0)
            throw new ModelException("Configuracion: el TPV " + posID + " no tiene lista de precios");
        MPriceList priceList = MPriceList.get(ctx, pos.getM_PriceList_ID(), null);
        if (priceList == null || priceList.getID() <= 0)
            throw new ModelException("Configuracion: la lista de precios del TPV " + posID + " no existe");
        if (priceList.isTaxIncluded())
            throw new ModelException("Configuracion: la lista de precios del TPV " + posID + " tiene el impuesto incluido. " +
                    "Los importes de la venta son netos: hace falta una lista sin impuesto incluido");
        plan.priceListID = priceList.getID();
        plan.currencyID = priceList.getC_Currency_ID();

        if (pos.getC_OrderDocType_ID() <= 0)
            throw new ModelException("Configuracion: el TPV " + posID + " no tiene tipo de pedido");
        MDocType orderDocType = MDocType.get(ctx, pos.getC_OrderDocType_ID());
        if (!X_C_DocType.DOCBASETYPE_SalesOrder.equals(orderDocType.getDocBaseType())
                || !X_C_DocType.DOCSUBTYPESO_StandardOrder.equals(orderDocType.getDocSubTypeSO()))
            throw new ModelException("Configuracion: el tipo de pedido del TPV " + posID + " (" + orderDocType.getName() +
                    ") tiene que ser un pedido de venta estandar (subtipo SO). Otros subtipos generan remito y factura solos al completarse");
        if (orderDocType.getC_DocTypeShipment_ID() <= 0)
            throw new ModelException("Configuracion: el tipo de pedido " + orderDocType.getName() + " no tiene tipo de remito");
        plan.orderDocTypeID = orderDocType.getC_DocType_ID();
        plan.shipmentDocTypeID = orderDocType.getC_DocTypeShipment_ID();

        if (pos.getSalesRep_ID() <= 0)
            throw new ModelException("Configuracion: el TPV " + posID + " no tiene vendedor");
        plan.salesRepID = pos.getSalesRep_ID();

        // --- Fecha
        plan.date = parseTimestamp(sale.getDateinvoiced(), "dateinvoiced");

        // --- Cliente y direccion de facturacion
        int bpartnerID = required(sale.getCBpartnerId(), "c_bpartner_id");
        MBPartner bpartner = new MBPartner(ctx, bpartnerID, null);
        if (bpartner.getID() <= 0 || bpartner.getAD_Client_ID() != clientID)
            throw new ModelException("El cliente " + bpartnerID + " no existe en la compania");
        if (!bpartner.isActive())
            throw new ModelException("El cliente " + bpartnerID + " esta inactivo");
        ClientOrgAuth.validate(info, bpartner);
        plan.bpartner = bpartner;
        plan.locationID = resolveLocation(ctx, bpartnerID, sale.getCBpartnerLocationId());
        validateRegion(ctx, bpartner, plan.locationID);

        // --- Factura: tipo SF con la letra y el punto de venta del numero, y montos autorizados
        validateInvoice(info, sale.getInvoice(), plan);

        // --- Lineas, descuentos e impuestos
        validateLines(ctx, sale.getLines(), plan);
        validateDiscounts(sale.getHeaderdiscounts(), plan);
        validateTaxes(ctx, clientID, sale.getTaxes(), plan);
        validateAmounts(plan);
        allocateDocumentDiscount(plan);

        // --- Cargo del descuento de documento, si hay descuento
        if (plan.totalDiscount.signum() > 0) {
            plan.discountChargeID = DB.getSQLValue(null,
                    "SELECT DocumentDiscountCharge_ID FROM M_DiscountConfig WHERE AD_Client_ID = ? AND AD_Org_ID IN (0, ?) " +
                            " AND IsActive = 'Y' AND DocumentDiscountCharge_ID > 0 ORDER BY AD_Org_ID DESC LIMIT 1",
                    clientID, plan.orgID);
            if (plan.discountChargeID <= 0)
                throw new ModelException("Configuracion: la venta tiene descuentos de cabecera y la compania no tiene cargo " +
                        "para descuentos de documento (M_DiscountConfig.DocumentDiscountCharge_ID)");
        }

        // --- Caja diaria
        plan.posJournalID = resolvePOSJournal(clientID, posID);
        return plan;
    }

    protected void validateInvoice(UserInfo info, SaleInvoice invoice, Plan plan) throws ModelException, AuthException {
        Properties ctx = plan.ctx;
        Key key = plan.key;
        MDocType docType = MDocType.get(ctx, key.docTypeID);
        ClientOrgAuth.validate(info, docType);
        String name = "el tipo de factura " + docType.getName();
        if (!docType.isActive())
            throw new ModelException("Factura: " + name + " esta inactivo");
        if (!X_C_DocType.DOCBASETYPE_ARInvoice.equals(docType.getDocBaseType()) || !docType.isSOTrx())
            throw new ModelException("Factura: " + name + " no es una factura de venta");
        // Proteccion contra facturar dos veces: con un tipo electronico Libertya pediria CAE, y con uno de impresora
        // fiscal imprimiria. Solo se acepta Fiscal (SF) sin controlador.
        if (!X_C_DocType.DOCSUBTYPEINV_Fiscal.equals(docType.getdocsubtypeinv()))
            throw new ModelException("Factura: " + name + " no es de subtipo Fiscal (SF). Con otro subtipo Libertya podria volver a pedir CAE o imprimir: es la proteccion contra facturar dos veces");
        if (docType.iselectronic() || docType.isFiscal() || docType.getC_Controlador_Fiscal_ID() > 0)
            throw new ModelException("Factura: " + name + " es electronico o de impresora fiscal. Solo se acepta un tipo Fiscal (SF) sin controlador fiscal");
        // Las notas de debito tambien son de base ARI: solo facturas, comunes o MiPyME
        String baseKey = docType.getBaseKey();
        if (!MDocType.DOCTYPE_CustomerInvoice.equals(baseKey) && !MDocType.DOCTYPE_CustomerInvoice_MiPyME.equals(baseKey))
            throw new ModelException("Factura: " + name + " no es un tipo de factura (clave " + docType.getDocTypeKey() +
                    "). Solo se aceptan facturas, comunes (" + MDocType.DOCTYPE_CustomerInvoice + ") o MiPyME (" +
                    MDocType.DOCTYPE_CustomerInvoice_MiPyME + ")");

        String docTypeLetter = docType.getLetter();
        Integer docTypePosNumber = docType.getPosNumber();
        if (docTypeLetter == null || docTypePosNumber == null)
            throw new ModelException("Configuracion: " + name + " no tiene letra y punto de venta en su secuencia, y no se puede verificar el numero");
        if (!key.letter.equals(docTypeLetter) || key.posNumber != docTypePosNumber)
            throw new ModelException(String.format("Factura: el numero %s es de la letra %s y el punto de venta %d, y %s es de la letra %s y el punto de venta %d",
                    key.documentNo, key.letter, key.posNumber, name, docTypeLetter, docTypePosNumber));
        MLetraComprobante letra = MLetraComprobante.buscarLetraComprobante(info.getClientID(), key.letter, null);
        if (letra == null || letra.getID() <= 0)
            throw new ModelException("Configuracion: no existe la letra de comprobante " + key.letter);
        plan.letraComprobanteID = letra.getID();

        plan.cae = trimToNull(invoice.getCae());
        plan.vtoCae = invoice.getVtocae() == null || invoice.getVtocae().trim().isEmpty() ? null : parseTimestamp(invoice.getVtocae(), "invoice.vtocae");
        plan.netAmount = amount(invoice.getNetamount(), "invoice.netamount");
        plan.taxAmount = amount(invoice.getTaxamount(), "invoice.taxamount");
        plan.perceptionAmount = invoice.getPerceptionamount() == null ? BigDecimal.ZERO.setScale(AMT_SCALE) : amount(invoice.getPerceptionamount(), "invoice.perceptionamount");
        plan.grandTotal = amount(invoice.getGrandtotal(), "invoice.grandtotal");
        if (plan.grandTotal.signum() <= 0)
            throw new ModelException("invoice.grandtotal tiene que ser mayor que cero");
    }

    protected void validateLines(Properties ctx, List<SaleLine> lines, Plan plan) throws ModelException {
        if (lines == null || lines.isEmpty())
            throw new ModelException("La venta no tiene lineas");
        int n = 0;
        for (SaleLine line : lines) {
            n++;
            String where = "Linea " + n + ": ";
            if (line == null)
                throw new ModelException(where + "vacia");
            LinePlan lp = new LinePlan();
            lp.productID = required(line.getMProductId(), "lines[" + n + "].m_product_id");
            MProduct product = MProduct.get(ctx, lp.productID);
            if (product == null || product.getID() <= 0 || (product.getAD_Client_ID() != 0 && product.getAD_Client_ID() != Env.getAD_Client_ID(ctx)))
                throw new ModelException(where + "el articulo " + lp.productID + " no existe en la compania");
            if (!product.isActive())
                throw new ModelException(where + "el articulo " + product.getValue() + " esta inactivo");
            if (!product.isSold())
                throw new ModelException(where + "el articulo " + product.getValue() + " no es de venta");

            if (line.getQty() == null || line.getQty().signum() <= 0)
                throw new ModelException(where + "qty tiene que ser mayor que cero");
            lp.qty = line.getQty();
            lp.priceList = nonNegative(line.getPriceactual(), "lines[" + n + "].priceactual");
            lp.lineDiscount = line.getLinediscountamt() == null ? BigDecimal.ZERO.setScale(AMT_SCALE) : amount(line.getLinediscountamt(), "lines[" + n + "].linediscountamt");
            lp.lineNet = amount(line.getLinenetamt(), "lines[" + n + "].linenetamt");

            // qty x precio - descuento de linea = neto (al centavo)
            BigDecimal expected = lp.qty.multiply(lp.priceList).subtract(lp.lineDiscount);
            if (expected.subtract(lp.lineNet).abs().compareTo(new BigDecimal("0.01")) > 0)
                throw new ModelException(String.format("%sqty x priceactual - linediscountamt da %s y linenetamt es %s",
                        where, expected.setScale(AMT_SCALE, RoundingMode.HALF_UP).toPlainString(), lp.lineNet.toPlainString()));

            lp.unitPrice = unitPrice(lp.lineNet, lp.qty, where);

            lp.taxID = resolveLineTax(ctx, lp.productID, plan);
            if (lp.taxID <= 0)
                throw new ModelException(where + "no se encontro el impuesto del articulo " + product.getValue());
            plan.lines.add(lp);
        }
    }

    /**
     * Precio unitario que se guarda: el neto / cantidad, a 4 decimales. Libertya recalcula el neto de la linea como
     * PriceActual x cantidad (numeric(22,4); HALF_DOWN en MInvoiceLine del core publico), asi que el precio tiene que
     * reproducir el neto exacto.
     */
    protected static BigDecimal unitPrice(BigDecimal lineNet, BigDecimal qty, String where) throws ModelException {
        BigDecimal price = lineNet.divide(qty, PRICE_SCALE, RoundingMode.HALF_UP);
        BigDecimal recomputed = price.multiply(qty).setScale(AMT_SCALE, RoundingMode.HALF_DOWN);
        if (recomputed.compareTo(lineNet) != 0)
            throw new ModelException(String.format("%sel neto %s no se puede representar con un precio unitario de %d decimales para la cantidad %s (daria %s)",
                    where, lineNet.toPlainString(), PRICE_SCALE, qty.toPlainString(), recomputed.toPlainString()));
        return price;
    }

    /**
     * El impuesto de la linea sale del articulo, como en MOrderLine.setTax(): primero el que corresponde a la categoria
     * de IVA del cliente (si los comprobantes fiscales estan activos) y si no, el de la categoria de impuesto del
     * articulo.
     */
    protected int resolveLineTax(Properties ctx, int productID, Plan plan) {
        int taxID = 0;
        if (CalloutInvoiceExt.ComprobantesFiscalesActivos()) {
            MTax tax = CalloutInvoiceExt.getTax(ctx, true, plan.bpartner.getC_BPartner_ID(), plan.orgID, null);
            if (tax != null)
                taxID = tax.getID();
        }
        if (taxID <= 0)
            taxID = Tax.get(ctx, productID, 0, plan.date, plan.date, plan.orgID, plan.warehouseID, plan.locationID, plan.locationID, true);
        return taxID;
    }

    protected void validateDiscounts(List<SaleHeaderDiscount> discounts, Plan plan) throws ModelException {
        plan.totalDiscount = BigDecimal.ZERO.setScale(AMT_SCALE);
        if (discounts == null)
            return;
        int n = 0;
        for (SaleHeaderDiscount d : discounts) {
            n++;
            if (d == null)
                continue;
            BigDecimal amt = amount(d.getAmount(), "headerdiscounts[" + n + "].amount");
            if (amt.signum() == 0)
                continue;
            DiscountPlan dp = new DiscountPlan();
            dp.amount = amt;
            String kind = trimToNull(d.getKind());
            if (DISCOUNT_KIND_CUSTOMER.equalsIgnoreCase(kind)) {
                dp.discountKind = X_C_DocumentDiscount.DISCOUNTKIND_BPartnerDiscountSchema;
                dp.description = "Descuento del cliente";
            } else if (DISCOUNT_KIND_PAYMENT.equalsIgnoreCase(kind)) {
                dp.discountKind = X_C_DocumentDiscount.DISCOUNTKIND_PaymentMedium;
                dp.description = "Descuento por medio de pago";
            } else {
                dp.discountKind = X_C_DocumentDiscount.DISCOUNTKIND_DocumentDiscount;
                dp.description = kind == null ? "Descuento" : "Descuento " + kind;
            }
            plan.discounts.add(dp);
            plan.totalDiscount = plan.totalDiscount.add(amt);
        }
    }

    protected void validateTaxes(Properties ctx, int clientID, List<SaleTax> taxes, Plan plan) throws ModelException {
        if (taxes == null || taxes.isEmpty())
            throw new ModelException("Faltan los impuestos (taxes): el IVA por alicuota y las percepciones autorizados");
        int n = 0;
        for (SaleTax t : taxes) {
            n++;
            if (t == null)
                throw new ModelException("taxes[" + n + "] vacio");
            int taxID = required(t.getCTaxId(), "taxes[" + n + "].c_tax_id");
            if (plan.taxes.containsKey(taxID))
                throw new ModelException("El impuesto " + taxID + " esta repetido en taxes");
            MTax tax = new MTax(ctx, taxID, null);
            if (tax.getID() <= 0 || (tax.getAD_Client_ID() != 0 && tax.getAD_Client_ID() != clientID))
                throw new ModelException("El impuesto " + taxID + " no existe en la compania");
            if (!tax.isActive())
                throw new ModelException("El impuesto " + tax.getName() + " esta inactivo");
            TaxPlan tp = new TaxPlan();
            tp.taxID = taxID;
            tp.name = tax.getName();
            tp.rate = tax.getRate();
            tp.perception = tax.isPercepcion();
            tp.base = amount(t.getTaxbaseamt(), "taxes[" + n + "].taxbaseamt");
            tp.amount = amount(t.getTaxamt(), "taxes[" + n + "].taxamt");
            // Los totales de la factura salen de C_InvoiceTax segun la categoria del impuesto: las no manuales son el
            // neto y el IVA, las manuales se suman al total (MInvoice.calculateTotalAmounts). Una percepcion en una
            // categoria no manual sumaria su base al neto.
            MTaxCategory category = new MTaxCategory(ctx, tax.getC_TaxCategory_ID(), null);
            if (tp.perception != category.isManual())
                throw new ModelException("Configuracion: el impuesto " + tax.getName() + (tp.perception
                        ? " es una percepcion y su categoria de impuesto no es manual"
                        : " no es una percepcion y su categoria de impuesto es manual"));
            plan.taxes.put(taxID, tp);
        }
    }

    /** Controla que el request cierre antes de crear nada. Los importes autorizados son la referencia */
    protected void validateAmounts(Plan plan) throws ModelException {
        BigDecimal linesNet = BigDecimal.ZERO;
        for (LinePlan lp : plan.lines)
            linesNet = linesNet.add(lp.lineNet);
        BigDecimal ivaBase = BigDecimal.ZERO;
        BigDecimal ivaAmt = BigDecimal.ZERO;
        BigDecimal perceptionAmt = BigDecimal.ZERO;
        for (TaxPlan tp : plan.taxes.values()) {
            if (tp.perception) {
                perceptionAmt = perceptionAmt.add(tp.amount);
            } else {
                ivaBase = ivaBase.add(tp.base);
                ivaAmt = ivaAmt.add(tp.amount);
            }
        }
        plan.linesNet = linesNet;
        check(linesNet.subtract(plan.totalDiscount), plan.netAmount,
                "La suma de linenetamt menos los descuentos de cabecera", "invoice.netamount");
        check(ivaBase, plan.netAmount, "La suma de las bases de IVA de taxes", "invoice.netamount");
        check(ivaAmt, plan.taxAmount, "La suma del IVA de taxes", "invoice.taxamount");
        check(perceptionAmt, plan.perceptionAmount, "La suma de las percepciones de taxes", "invoice.perceptionamount");
        check(plan.netAmount.add(plan.taxAmount).add(plan.perceptionAmount), plan.grandTotal,
                "netamount + taxamount + perceptionamount", "invoice.grandtotal");

        // Cada linea va con un IVA de taxes, y cada IVA de taxes tiene lineas
        for (LinePlan lp : plan.lines) {
            TaxPlan tp = plan.taxes.get(lp.taxID);
            if (tp == null || tp.perception) {
                MTax tax = new MTax(plan.ctx, lp.taxID, null);
                throw new ModelException("El impuesto de un articulo (" + tax.getName() + ", C_Tax_ID=" + lp.taxID +
                        ") no esta en taxes. La alicuota de cada linea sale del articulo en Libertya");
            }
            tp.linesNet = tp.linesNet.add(lp.lineNet);
            tp.lines.add(lp);
        }
        for (TaxPlan tp : plan.taxes.values()) {
            if (!tp.perception && tp.lines.isEmpty())
                throw new ModelException("El impuesto " + tp.name + " de taxes no corresponde a ninguna linea");
        }
    }

    /**
     * Reparte el descuento de cabecera en las lineas (DocumentDiscountAmt), como el descuento de documento del core.
     * Por alicuota, el descuento es exactamente lo que falta para llegar a la base autorizada: neto de las lineas de
     * esa alicuota menos su base en taxes. Asi la base de cada impuesto de la factura queda igual a la autorizada.
     */
    protected void allocateDocumentDiscount(Plan plan) throws ModelException {
        for (TaxPlan tp : plan.taxes.values()) {
            if (tp.perception)
                continue;
            tp.discount = tp.linesNet.subtract(tp.base);
            if (tp.discount.signum() < 0 || tp.discount.compareTo(tp.linesNet) > 0)
                throw new ModelException(String.format("La base de %s en taxes (%s) no cierra con el neto de sus lineas (%s)",
                        tp.name, tp.base.toPlainString(), tp.linesNet.toPlainString()));
            if (tp.discount.signum() > 0 && plan.totalDiscount.signum() == 0)
                throw new ModelException(String.format("La base de %s en taxes (%s) es menor que el neto de sus lineas (%s) y la venta no tiene descuentos de cabecera",
                        tp.name, tp.base.toPlainString(), tp.linesNet.toPlainString()));
            List<BigDecimal> weights = new ArrayList<>();
            for (LinePlan lp : tp.lines)
                weights.add(lp.lineNet);
            List<BigDecimal> shares = allocate(tp.discount, weights);
            for (int i = 0; i < tp.lines.size(); i++)
                tp.lines.get(i).documentDiscount = shares.get(i);
        }
    }

    protected int resolveLocation(Properties ctx, int bpartnerID, Integer locationID) throws ModelException {
        if (locationID != null && locationID > 0) {
            MBPartnerLocation loc = new MBPartnerLocation(ctx, locationID, null);
            if (loc.getID() <= 0 || loc.getC_BPartner_ID() != bpartnerID)
                throw new ModelException("La direccion " + locationID + " no es del cliente " + bpartnerID);
            if (!loc.isActive())
                throw new ModelException("La direccion " + locationID + " esta inactiva");
            return locationID;
        }
        int id = DB.getSQLValue(null,
                "SELECT C_BPartner_Location_ID FROM C_BPartner_Location WHERE C_BPartner_ID = ? AND IsActive = 'Y' " +
                        " ORDER BY CASE WHEN IsBillTo = 'Y' THEN 0 ELSE 1 END, C_BPartner_Location_ID LIMIT 1", bpartnerID);
        if (id <= 0)
            throw new ModelException("Configuracion: el cliente " + bpartnerID + " no tiene direcciones activas");
        return id;
    }

    /**
     * Si el pais de la direccion tiene provincias, la direccion tiene que tener una (C_Region_ID): lo exige
     * MInOut.beforeSave en el core publico desde 26.09 (commit 50b5d124). Sin este control la venta falla recien en el
     * remito, con "Rellene los campos obligatorios: Region", sin decir de que cliente ni de que direccion. Es la misma
     * condicion que la del core; el texto libre RegionName no alcanza.
     *
     * La direccion se lee de la base y no del cache de MLocation (30 minutos), para no informar un dato viejo.
     */
    protected void validateRegion(Properties ctx, MBPartner bpartner, int locationID) throws ModelException {
        MBPartnerLocation bpLocation = new MBPartnerLocation(ctx, locationID, null);
        MLocation location = new MLocation(ctx, bpLocation.getC_Location_ID(), null);
        if (location.getCountry().isHasRegion() && location.getRegion() == null)
            throw new ModelException(String.format("Configuracion: la direccion %d (%s) del cliente %s (%d) no tiene provincia " +
                            "(C_Region_ID) y el remito la exige, porque su pais tiene provincias. El texto libre RegionName no alcanza",
                    locationID, bpLocation.getName(), bpartner.getName(), bpartner.getC_BPartner_ID()));
    }

    /**
     * Caja diaria de la factura. Si la compania la usa para ventas, la caja en borrador del TPV: nunca se abre ni se
     * cierra, y la factura la conserva con setIgnorePOSJournalAssigned. Se lee AD_ClientInfo de la compania del token y
     * no MPOSJournal.isActivated(), que usa el contexto global (Env.getCtx()).
     *
     * @return el C_POSJournal_ID, o 0 si la compania no usa caja diaria para ventas
     */
    protected int resolvePOSJournal(int clientID, int posID) throws ModelException {
        String active = null;
        String application = null;
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT IsPOSJournalActive, POSJournalApplication FROM AD_ClientInfo WHERE AD_Client_ID = ?", null)) {
            ps.setInt(1, clientID);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    active = rs.getString(1);
                    application = rs.getString(2);
                }
            }
        } catch (SQLException e) {
            throw new ModelException("No se pudo leer la configuracion de caja diaria: " + e.getMessage());
        }
        boolean forSales = "Y".equals(active)
                && (X_AD_ClientInfo.POSJOURNALAPPLICATION_Both.equals(application)
                    || X_AD_ClientInfo.POSJOURNALAPPLICATION_Sales.equals(application));
        if (!forSales)
            return 0;

        List<Integer> journals = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT C_POSJournal_ID FROM C_POSJournal WHERE C_POS_ID = ? AND DocStatus = ? AND IsActive = 'Y' ORDER BY C_POSJournal_ID", null)) {
            ps.setInt(1, posID);
            ps.setString(2, X_C_POSJournal.DOCSTATUS_Drafted);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    journals.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new ModelException("No se pudo leer la caja diaria del TPV: " + e.getMessage());
        }
        if (journals.size() != 1)
            throw new ModelException("Configuracion: la compania usa caja diaria para ventas y el TPV " + posID + " tiene " +
                    journals.size() + " cajas diarias en borrador. Tiene que tener exactamente una, que nunca se abre: " +
                    "es la caja de las ventas registradas por la API");
        return journals.get(0);
    }

    // =====================================================================================================
    // (4) Creacion: pedido, factura y remito
    // =====================================================================================================

    protected SaleResult create(Plan plan, String trxName) throws Exception {
        MOrder order = createOrder(plan, trxName);
        MInvoice invoice = createInvoice(plan, order, trxName);
        MInOut inOut = createShipment(plan, order, trxName);

        SaleResult result = new SaleResult();
        result.setCreated(true);
        result.setCOrderId(order.getC_Order_ID());
        result.setCInvoiceId(invoice.getC_Invoice_ID());
        result.setMInoutId(inOut.getM_InOut_ID());
        return result;
    }

    /**
     * Pedido de venta estandar en modo TPV: el core no recalcula impuestos ni totales (en el core publico hacen falta
     * los dos flags, MOrder.calculateTaxTotal). DeliveryRule=F para que el remito se complete aunque no haya stock: el
     * propio pedido reserva la cantidad y el remito compara disponible contra reservado.
     */
    protected MOrder createOrder(Plan plan, String trxName) throws ModelException {
        Properties ctx = plan.ctx;
        MOrder order = new MOrder(ctx, 0, trxName);
        order.setAD_Org_ID(plan.orgID);
        order.setIsSOTrx(true);
        order.setC_DocTypeTarget_ID(plan.orderDocTypeID);
        order.setC_DocType_ID(plan.orderDocTypeID);
        order.setBPartner(plan.bpartner);
        order.setC_BPartner_Location_ID(plan.locationID);
        order.setBill_BPartner_ID(plan.bpartner.getC_BPartner_ID());
        order.setBill_Location_ID(plan.locationID);
        order.setM_PriceList_ID(plan.priceListID);
        order.setC_Currency_ID(plan.currencyID);
        order.setIsTaxIncluded(false);
        order.setM_Warehouse_ID(plan.warehouseID);
        order.setSalesRep_ID(plan.salesRepID);
        order.setDateOrdered(plan.date);
        order.setDatePromised(plan.date);
        // DateAcct solo se copia de DateOrdered en el constructor
        order.setDateAcct(plan.date);
        order.setDeliveryRule(X_C_Order.DELIVERYRULE_Force);
        order.setPaymentRule(X_C_Order.PAYMENTRULE_Cash);
        order.setPOReference(plan.key.documentNo);
        order.setDescription(plan.key.marker);
        if (plan.totalDiscount.signum() > 0) {
            order.setC_Charge_ID(plan.discountChargeID);
            order.setChargeAmt(plan.totalDiscount.negate());
        }
        order.setDocAction(DocAction.ACTION_Complete);
        order.setDocStatus(DocAction.STATUS_Drafted);
        order.setTPVInstance(true);
        order.setSkipManualGeneralDiscount(true);
        save(order, "Pedido");

        int lineNo = 10;
        for (LinePlan lp : plan.lines) {
            MOrderLine line = new MOrderLine(order);
            line.setLine(lineNo);
            line.setProduct(MProduct.get(ctx, lp.productID));
            line.setQty(lp.qty);
            line.setPriceList(lp.priceList);
            line.setPrice(lp.unitPrice);
            line.setLineDiscountAmt(lp.lineDiscount);
            line.setC_Tax_ID(lp.taxID);
            line.setLineNetAmt(lp.lineNet);
            line.setDocumentDiscountAmt(lp.documentDiscount);
            // Los precios vienen del sistema que vendio: no se buscan ni se controlan contra la lista
            line.setUpdatePriceInSave(false);
            line.setSkipManualGeneralDiscount(true);
            line.setShouldUpdateHeader(false);
            save(line, "Pedido, linea " + lineNo / 10);
            lineNo += 10;
        }

        DB.executeUpdate("DELETE FROM C_OrderTax WHERE C_Order_ID = " + order.getC_Order_ID(), trxName);
        for (TaxPlan tp : plan.taxes.values()) {
            MOrderTax orderTax = new MOrderTax(ctx, 0, trxName);
            orderTax.setC_Order_ID(order.getC_Order_ID());
            orderTax.setC_Tax_ID(tp.taxID);
            orderTax.setTaxBaseAmt(tp.base);
            orderTax.setTaxAmt(tp.amount);
            orderTax.setIsTaxIncluded(false);
            save(orderTax, "Pedido, impuesto " + tp.name);
        }
        order.setTotalLines(plan.netAmount);
        order.setGrandTotal(plan.grandTotal);
        save(order, "Pedido");

        // Se recarga, como el TPV: los flags de modo TPV son de la instancia
        order = new MOrder(ctx, order.getC_Order_ID(), trxName);
        order.setTPVInstance(true);
        order.setSkipManualGeneralDiscount(true);
        complete(order, "Pedido");
        return order;
    }

    /**
     * Factura Fiscal (SF) con el numero y el CAE recibidos. En modo TPV: el core recalcula neto e IVA de cada linea
     * (PriceActual x cantidad, menos el descuento de documento), pero no los impuestos ni los totales de la cabecera,
     * que salen de C_InvoiceTax (MInvoice.calculateTotalAmounts). C_InvoiceTax se carga con taxes, sin recalcular.
     */
    protected MInvoice createInvoice(Plan plan, MOrder order, String trxName) throws Exception {
        Properties ctx = plan.ctx;
        Key key = plan.key;
        MInvoice invoice = new MInvoice(order, key.docTypeID, plan.date);
        invoice.setDateAcct(plan.date);
        // Numero manual. Letra, punto de venta y numero van explicitos: si NumeroComprobante queda en 0, beforeSave lo
        // toma de la secuencia del tipo y ese numero pisa el del documentno.
        invoice.setManualDocumentNo(true);
        invoice.setDocumentNo(key.documentNo);
        invoice.setC_Letra_Comprobante_ID(plan.letraComprobanteID);
        invoice.setPuntoDeVenta(key.posNumber);
        invoice.setNumeroComprobante(key.number);
        if (plan.cae != null) {
            invoice.setcae(plan.cae);
            // caecbte = numero: otra barrera, doCAEGeneration no pide CAE para un comprobante que ya lo tiene
            invoice.setcaecbte(key.number);
        }
        if (plan.vtoCae != null)
            invoice.setvtocae(plan.vtoCae);
        invoice.setPaymentRule(X_C_Invoice.PAYMENTRULE_Cash);
        // Sin linea de caja automatica: los cobros no son parte de esta venta
        invoice.setCreateCashLine(false);
        // Sin cobros, toda la factura queda en la cuenta del cliente (en modo TPV el core no lo fija)
        invoice.setInitialCurrentAccountAmt(plan.grandTotal);
        if (plan.totalDiscount.signum() > 0) {
            invoice.setC_Charge_ID(plan.discountChargeID);
            invoice.setChargeAmt(plan.totalDiscount.negate());
        } else {
            invoice.setC_Charge_ID(0);
            invoice.setChargeAmt(BigDecimal.ZERO);
        }
        invoice.setDocAction(DocAction.ACTION_Complete);
        invoice.setDocStatus(DocAction.STATUS_Drafted);
        invoice.setTPVInstance(true);
        invoice.setSkipManualGeneralDiscount(true);
        save(invoice, "Factura");
        if (!key.documentNo.equals(invoice.getDocumentNo()))
            throw new ModelException("Factura: Libertya cambio el numero " + key.documentNo + " por " + invoice.getDocumentNo());

        MOrderLine[] orderLines = order.getLines(true, null);
        int lineNo = 10;
        for (MOrderLine orderLine : orderLines) {
            MInvoiceLine line = new MInvoiceLine(invoice);
            line.setOrderLine(orderLine);
            line.setQty(orderLine.getQtyOrdered());
            line.setLine(lineNo);
            line.setPriceList(orderLine.getPriceList());
            line.setLineDiscountAmt(orderLine.getLineDiscountAmt());
            line.setDocumentDiscountAmt(orderLine.getDocumentDiscountAmt());
            line.setC_Tax_ID(orderLine.getC_Tax_ID());
            line.setSkipManualGeneralDiscount(true);
            line.setShouldUpdateHeader(false);
            save(line, "Factura, linea " + lineNo / 10);
            if (line.getLineNetAmt().compareTo(orderLine.getLineNetAmt()) != 0)
                throw new ModelException(String.format("Factura, linea %d: Libertya calculo un neto de %s y el de la venta es %s",
                        lineNo / 10, line.getLineNetAmt().toPlainString(), orderLine.getLineNetAmt().toPlainString()));
            lineNo += 10;
        }

        DB.executeUpdate("DELETE FROM C_InvoiceTax WHERE C_Invoice_ID = " + invoice.getC_Invoice_ID(), trxName);
        for (TaxPlan tp : plan.taxes.values()) {
            MInvoiceTax invoiceTax = new MInvoiceTax(ctx, 0, trxName);
            invoiceTax.setC_Invoice_ID(invoice.getC_Invoice_ID());
            invoiceTax.setC_Tax_ID(tp.taxID);
            invoiceTax.setTaxBaseAmt(tp.base);
            invoiceTax.setTaxAmt(tp.amount);
            invoiceTax.setIsTaxIncluded(false);
            save(invoiceTax, "Factura, impuesto " + tp.name);
        }
        createDocumentDiscounts(plan, order, invoice, trxName);

        invoice.calculateTotalAmounts();
        save(invoice, "Factura");

        // Se recarga y se completa como el TPV: los flags son de la instancia y no se guardan
        invoice = new MInvoice(ctx, invoice.getC_Invoice_ID(), trxName);
        invoice.setTPVInstance(true);
        invoice.setSkipManualGeneralDiscount(true);
        invoice.setIgnoreCAEGeneration(true);
        invoice.setIgnoreFiscalPrint(true);
        if (plan.posJournalID > 0) {
            invoice.setC_POSJournal_ID(plan.posJournalID);
            invoice.setIgnorePOSJournalAssigned(true);
        }
        invoice.skipAfterAndBeforeSave = true;
        complete(invoice, "Factura");

        verifyInvoice(plan, invoice, trxName);
        return invoice;
    }

    /**
     * Ultimo control: la factura completada tiene que dar lo autorizado. Si no, rollback de todo.
     */
    protected void verifyInvoice(Plan plan, MInvoice invoice, String trxName) throws ModelException {
        MInvoice saved = new MInvoice(plan.ctx, invoice.getC_Invoice_ID(), trxName);
        if (!plan.key.documentNo.equals(saved.getDocumentNo()))
            throw new ModelException("Factura: quedo con el numero " + saved.getDocumentNo() + " en lugar de " + plan.key.documentNo);
        check(scale(saved.getNetAmount()), plan.netAmount, "El neto de la factura completada", "invoice.netamount");
        check(scale(saved.getGrandTotal()), plan.grandTotal, "El total de la factura completada", "invoice.grandtotal");
        BigDecimal taxes = BigDecimal.ZERO;
        int count = 0;
        for (MInvoiceTax it : saved.getTaxes(true)) {
            TaxPlan tp = plan.taxes.get(it.getC_Tax_ID());
            if (tp == null || tp.base.compareTo(scale(it.getTaxBaseAmt())) != 0 || tp.amount.compareTo(scale(it.getTaxAmt())) != 0)
                throw new ModelException("Factura: Libertya modifico el impuesto C_Tax_ID=" + it.getC_Tax_ID() + " al completarla");
            taxes = taxes.add(it.getTaxAmt());
            count++;
        }
        if (count != plan.taxes.size())
            throw new ModelException("Factura: quedo con " + count + " impuestos y la venta tiene " + plan.taxes.size());
        check(scale(taxes), plan.taxAmount.add(plan.perceptionAmount), "Los impuestos de la factura completada", "invoice.taxamount + invoice.perceptionamount");
        if (plan.posJournalID > 0 && saved.getC_POSJournal_ID() != plan.posJournalID)
            throw new ModelException("Factura: quedo en la caja diaria " + saved.getC_POSJournal_ID() + " en lugar de " + plan.posJournalID);
    }

    /**
     * Descuentos de cabecera como en el TPV: una fila por descuento (nivel documento) y una hija por alicuota. Son
     * informativos (la contabilidad usa ChargeAmt y el DocumentDiscountAmt de las lineas). La parte de cada descuento
     * en cada alicuota es proporcional; el ultimo absorbe los redondeos para que cada alicuota sume su descuento.
     */
    protected void createDocumentDiscounts(Plan plan, MOrder order, MInvoice invoice, String trxName) throws ModelException {
        if (plan.discounts.isEmpty())
            return;
        List<TaxPlan> groups = new ArrayList<>();
        List<BigDecimal> groupDiscounts = new ArrayList<>();
        for (TaxPlan tp : plan.taxes.values()) {
            if (!tp.perception && tp.discount.signum() > 0) {
                groups.add(tp);
                groupDiscounts.add(tp.discount);
            }
        }
        List<BigDecimal> amounts = new ArrayList<>();
        for (DiscountPlan dp : plan.discounts)
            amounts.add(dp.amount);
        List<List<BigDecimal>> split = splitDiscounts(amounts, groupDiscounts);
        for (int k = 0; k < plan.discounts.size(); k++) {
            DiscountPlan dp = plan.discounts.get(k);
            MDocumentDiscount parent = newDocumentDiscount(plan, order, invoice, trxName, dp, plan.linesNet, dp.amount, null);
            save(parent, "Factura, descuento " + dp.description);
            List<BigDecimal> shares = split.get(k);
            for (int g = 0; g < groups.size(); g++) {
                if (shares.get(g).signum() == 0)
                    continue;
                TaxPlan tp = groups.get(g);
                MDocumentDiscount child = newDocumentDiscount(plan, order, invoice, trxName, dp, tp.linesNet, shares.get(g), tp.rate);
                child.setC_DocumentDiscount_Parent_ID(parent.getC_DocumentDiscount_ID());
                save(child, "Factura, descuento " + dp.description + " de " + tp.name);
            }
        }
    }

    /**
     * Reparte cada descuento de cabecera entre las alicuotas, proporcional al descuento de cada alicuota. El ultimo
     * descuento se queda con lo que falta, para que cada alicuota sume exactamente su descuento.
     *
     * @param discounts      el importe de cada descuento de cabecera
     * @param groupDiscounts el descuento de cada alicuota: neto de sus lineas menos su base autorizada. Suman lo mismo
     *                       que discounts (lo garantiza validateAmounts)
     * @return para cada descuento, su parte en cada alicuota
     */
    protected static List<List<BigDecimal>> splitDiscounts(List<BigDecimal> discounts, List<BigDecimal> groupDiscounts) {
        List<List<BigDecimal>> split = new ArrayList<>();
        List<BigDecimal> remaining = new ArrayList<>(groupDiscounts);
        for (int k = 0; k < discounts.size(); k++) {
            if (k == discounts.size() - 1) {
                split.add(remaining);
                break;
            }
            List<BigDecimal> shares = allocate(discounts.get(k), groupDiscounts);
            for (int g = 0; g < groupDiscounts.size(); g++)
                remaining.set(g, remaining.get(g).subtract(shares.get(g)));
            split.add(shares);
        }
        return split;
    }

    protected MDocumentDiscount newDocumentDiscount(Plan plan, MOrder order, MInvoice invoice, String trxName,
                                                    DiscountPlan dp, BigDecimal base, BigDecimal amount, BigDecimal rate) {
        MDocumentDiscount dd = new MDocumentDiscount(plan.ctx, 0, trxName);
        dd.setAD_Org_ID(plan.orgID);
        dd.setC_Order_ID(order.getC_Order_ID());
        dd.setC_Invoice_ID(invoice.getC_Invoice_ID());
        dd.setDescription(dp.description);
        dd.setDiscountBaseAmt(base);
        dd.setDiscountAmt(amount);
        dd.setCumulativeLevel(X_C_DocumentDiscount.CUMULATIVELEVEL_Document);
        dd.setDiscountKind(dp.discountKind);
        if (rate != null)
            dd.setTaxRate(rate);
        return dd;
    }

    /**
     * Remito del pedido completo en el almacen del request, con el patron de MOrder.createShipment: una linea por linea
     * de pedido, en la ubicacion que elige el core. El tipo es el remito del tipo de pedido.
     */
    protected MInOut createShipment(Plan plan, MOrder order, String trxName) throws ModelException {
        Properties ctx = plan.ctx;
        MInOut inOut = new MInOut(order, plan.shipmentDocTypeID, plan.date);
        inOut.setDateAcct(plan.date);
        inOut.setPOReference(plan.key.documentNo);
        inOut.setDescription(plan.key.marker);
        save(inOut, "Remito");

        for (MOrderLine orderLine : order.getLines(true, null)) {
            BigDecimal qty = orderLine.getQtyOrdered().subtract(orderLine.getQtyDelivered());
            int locatorID = MStorage.getM_Locator_ID(orderLine.getM_Warehouse_ID(), orderLine.getM_Product_ID(),
                    orderLine.getM_AttributeSetInstance_ID(), qty, trxName);
            if (locatorID <= 0)
                locatorID = MWarehouse.get(ctx, orderLine.getM_Warehouse_ID()).getDefaultLocator().getM_Locator_ID();
            MInOutLine line = new MInOutLine(inOut);
            line.setOrderLine(orderLine, locatorID, qty);
            line.setQty(qty);
            save(line, "Remito, linea " + orderLine.getLine() / 10);
        }

        inOut.setDocAction(DocAction.ACTION_Complete);
        inOut.setDocStatus(DocAction.STATUS_Drafted);
        complete(inOut, "Remito");
        return inOut;
    }

    // =====================================================================================================
    // Utilitarios
    // =====================================================================================================

    protected void save(PO po, String what) throws ModelException {
        if (!po.save())
            throw new ModelException(what + ": " + coreError("no se pudo guardar"));
    }

    protected void complete(PO po, String what) throws ModelException {
        DocAction doc = (DocAction) po;
        boolean ok;
        try {
            ok = doc.processIt(DocAction.ACTION_Complete);
        } catch (Exception e) {
            throw new ModelException(what + ": error al completar: " + e.getMessage());
        }
        if (!ok || !DocAction.STATUS_Completed.equals(doc.getDocStatus())) {
            String msg = doc.getProcessMsg();
            throw new ModelException(what + ": no se pudo completar" + (Util.isEmpty(msg, true) ? ": " + coreError("sin detalle") : ": " + Msg.parseTranslation(po.getCtx(), msg)));
        }
        if (!po.save())
            throw new ModelException(what + ": " + coreError("no se pudo guardar despues de completar"));
    }

    protected String coreError(String fallback) {
        String err = CLogger.retrieveErrorAsString();
        return Util.isEmpty(err, true) ? fallback : Msg.parseTranslation(Env.getCtx(), err);
    }

    /**
     * Reparte un importe en partes proporcionales a los pesos, en centavos, sin negativos: cada parte se trunca y los
     * centavos que faltan van a las de mayor resto. La suma da exactamente el total.
     */
    protected static List<BigDecimal> allocate(BigDecimal total, List<BigDecimal> weights) {
        List<BigDecimal> shares = new ArrayList<>();
        BigDecimal weightSum = BigDecimal.ZERO;
        for (BigDecimal w : weights)
            weightSum = weightSum.add(w);
        if (weights.isEmpty())
            return shares;
        if (weightSum.signum() == 0) {
            for (int i = 0; i < weights.size(); i++)
                shares.add(i == weights.size() - 1 ? total : BigDecimal.ZERO.setScale(AMT_SCALE));
            return shares;
        }
        long totalCents = total.movePointRight(AMT_SCALE).longValueExact();
        long assigned = 0;
        long[] cents = new long[weights.size()];
        BigDecimal[] remainders = new BigDecimal[weights.size()];
        for (int i = 0; i < weights.size(); i++) {
            BigDecimal exact = new BigDecimal(totalCents).multiply(weights.get(i)).divide(weightSum, 10, RoundingMode.HALF_UP);
            cents[i] = exact.setScale(0, RoundingMode.DOWN).longValue();
            remainders[i] = exact.subtract(new BigDecimal(cents[i]));
            assigned += cents[i];
        }
        long missing = totalCents - assigned;
        while (missing > 0) {
            int best = 0;
            for (int i = 1; i < remainders.length; i++)
                if (remainders[i].compareTo(remainders[best]) > 0)
                    best = i;
            cents[best]++;
            remainders[best] = remainders[best].subtract(BigDecimal.ONE);
            missing--;
        }
        for (long c : cents)
            shares.add(new BigDecimal(c).movePointLeft(AMT_SCALE).setScale(AMT_SCALE));
        return shares;
    }

    protected static void check(BigDecimal actual, BigDecimal expected, String what, String field) throws ModelException {
        if (actual.compareTo(expected) != 0)
            throw new ModelException(String.format("Los montos no cierran: %s da %s y %s es %s",
                    what, actual.setScale(AMT_SCALE, RoundingMode.HALF_UP).toPlainString(), field, expected.toPlainString()));
    }

    /** Importe obligatorio, no negativo y con hasta 2 decimales, normalizado a escala 2 */
    protected static BigDecimal amount(BigDecimal value, String field) throws ModelException {
        BigDecimal v = nonNegative(value, field);
        try {
            return v.setScale(AMT_SCALE, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new ModelException(field + " tiene mas de " + AMT_SCALE + " decimales: " + v.toPlainString());
        }
    }

    protected static BigDecimal nonNegative(BigDecimal value, String field) throws ModelException {
        if (value == null)
            throw new ModelException("Falta " + field);
        if (value.signum() < 0)
            throw new ModelException(field + " no puede ser negativo");
        return value;
    }

    protected static BigDecimal scale(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(AMT_SCALE, RoundingMode.HALF_UP);
    }

    protected static int required(Integer value, String field) throws ModelException {
        if (value == null || value <= 0)
            throw new ModelException("Falta " + field);
        return value;
    }

    protected static String trimToNull(String value) {
        if (value == null)
            return null;
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    protected static Timestamp parseTimestamp(String value, String field) throws ModelException {
        String v = trimToNull(value);
        if (v == null)
            throw new ModelException("Falta " + field);
        String pattern = v.length() <= 10 ? "yyyy-MM-dd" : "yyyy-MM-dd HH:mm:ss";
        SimpleDateFormat format = new SimpleDateFormat(pattern);
        format.setLenient(false);
        try {
            return new Timestamp(format.parse(v).getTime());
        } catch (ParseException e) {
            throw new ModelException(field + " '" + v + "' no tiene el formato yyyy-MM-dd HH:mm:ss (o yyyy-MM-dd)");
        }
    }

    // =====================================================================================================
    // Estructuras internas
    // =====================================================================================================

    /** Lo necesario para el lock y la idempotencia */
    protected static class Key {
        String marker;
        int docTypeID;
        String documentNo;
        String letter;
        int posNumber;
        int number;
    }

    /** La venta validada y resuelta, lista para crear */
    protected static class Plan {
        Key key;
        Properties ctx;
        int orgID;
        int warehouseID;
        int posID;
        int priceListID;
        int currencyID;
        int orderDocTypeID;
        int shipmentDocTypeID;
        int salesRepID;
        Timestamp date;
        MBPartner bpartner;
        int locationID;
        int letraComprobanteID;
        String cae;
        Timestamp vtoCae;
        BigDecimal netAmount;
        BigDecimal taxAmount;
        BigDecimal perceptionAmount;
        BigDecimal grandTotal;
        BigDecimal linesNet;
        BigDecimal totalDiscount;
        int discountChargeID;
        int posJournalID;
        List<LinePlan> lines = new ArrayList<>();
        List<DiscountPlan> discounts = new ArrayList<>();
        Map<Integer, TaxPlan> taxes = new LinkedHashMap<>();
    }

    protected static class LinePlan {
        int productID;
        BigDecimal qty;
        BigDecimal priceList;
        BigDecimal unitPrice;
        BigDecimal lineDiscount;
        BigDecimal lineNet;
        BigDecimal documentDiscount = BigDecimal.ZERO.setScale(AMT_SCALE);
        int taxID;
    }

    protected static class TaxPlan {
        int taxID;
        String name;
        BigDecimal rate;
        boolean perception;
        BigDecimal base;
        BigDecimal amount;
        BigDecimal linesNet = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;
        List<LinePlan> lines = new ArrayList<>();
    }

    protected static class DiscountPlan {
        BigDecimal amount;
        String discountKind;
        String description;
    }
}
