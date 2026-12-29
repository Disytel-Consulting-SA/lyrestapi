package org.libertya.api.util;

import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.openXpertya.JasperReport.LaunchOrdenPago;
import org.openXpertya.JasperReport.LaunchReciboCliente;
import org.openXpertya.JasperReport.LaunchInvoice;
import org.openXpertya.model.MInvoice;
import org.openXpertya.model.MDocType;
import org.openXpertya.model.M_Table;
import org.openXpertya.model.MAllocationHdr;
import org.openXpertya.model.MPInstance;
import org.openXpertya.model.MPInstancePara;
import org.openXpertya.model.MProcess;
import org.openXpertya.model.MRole;
import org.openXpertya.process.ProcessInfo;
import org.openXpertya.util.DB;
import org.openXpertya.util.Trx;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;
import java.util.UUID;

/**
 * Reutiliza el proceso de impresión de OP/RC de Libertya con sus datasources
 * y subreportes. No invocar doPostProcesar ni el ReportStarter genérico:
 * la imputación debe estar emitida y el proceso tiene su propio launcher.
 * El llamador valida el formulario y el acceso al comprobante.
 */
public final class OprcReportGenerator {
    private static final Logger log = LoggerFactory.getLogger(OprcReportGenerator.class);

    public byte[] generate(UserInfo info, Properties ctx, MAllocationHdr allocation,
                           boolean receipt, boolean printRetentions)
            throws AuthException, ModelException, SQLException {
        // Valores funcionales de VOrdenPagoModel/VOrdenCobroModel.getReportValue().
        // No depender de IDs instalados ni de nombres traducidos.
        String value = receipt ? "CustomerReceipt" : "Orden de Pago";
        int processId = resolveProcess(info, allocation.getAD_Org_ID(), value);
        MProcess process = MProcess.get(ctx, processId);
        if (process == null || process.getID() != processId || !process.isActive()
                || !process.isJasperReport() || process.getAD_JasperReport_ID() <= 0)
            throw new ModelException("No hay un proceso Jasper de impresión configurado para el comprobante");
        MRole role = MRole.get(ctx, info.getRoleID(), info.getUserID(), false);
        if (role == null || role.getProcessAccess(processId) == null)
            throw new AuthException("El perfil no tiene acceso al proceso de impresión");
        // No ejecutar un proceso ajeno a OP/RC, aunque tenga el mismo Value.
        // Admite extensiones del launcher estándar configuradas en AD_Process.
        try {
            Class<?> launcher = Class.forName(process.getClassname(), false, getClass().getClassLoader());
            boolean valid = receipt ? LaunchReciboCliente.class.isAssignableFrom(launcher)
                    : LaunchOrdenPago.class.isAssignableFrom(launcher)
                        && !LaunchReciboCliente.class.isAssignableFrom(launcher);
            if (!valid) throw new ModelException("El proceso de impresión no utiliza un launcher de OP/RC compatible");
        } catch (ClassNotFoundException | LinkageError | NullPointerException e) {
            log.warn("Launcher no disponible para impresión OP/RC, proceso {}", processId, e);
            throw new ModelException("No está disponible el launcher Jasper del comprobante");
        }

        return render(info, ctx, process, allocation.getID(), 0, 0, printRetentions);
    }

    /** Selección del informe según VOrdenCobroModel.printCustomDocuments. */
    public byte[] generateInvoice(UserInfo info, Properties ctx, MInvoice invoice)
            throws AuthException, ModelException, SQLException {
        MDocType docType = new MDocType(ctx, invoice.getC_DocTypeTarget_ID(), null);
        if (docType.getID() <= 0 || (docType.getAD_Client_ID() != 0
                && docType.getAD_Client_ID() != info.getClientID()))
            throw new ModelException("Tipo de documento de impresión no disponible");
        int processId = docType.getAD_Process_ID();
        if (processId <= 0)
            processId = resolveProcess(info, invoice.getAD_Org_ID(), "Factura (Impresion)");
        MProcess process = MProcess.get(ctx, processId);
        if (process == null || process.getID() != processId || !process.isActive()
                || (process.getAD_Client_ID() != 0 && process.getAD_Client_ID() != info.getClientID())
                || (process.getAD_Org_ID() != 0 && process.getAD_Org_ID() != invoice.getAD_Org_ID())
                || !process.isJasperReport() || process.getAD_JasperReport_ID() <= 0)
            throw new ModelException("No hay un proceso Jasper de impresión compatible para el documento adicional");
        MRole role = MRole.get(ctx, info.getRoleID(), info.getUserID(), false);
        if (role == null || role.getProcessAccess(processId) == null)
            throw new AuthException("El perfil no tiene acceso al proceso de impresión");
        try {
            Class<?> launcher = Class.forName(process.getClassname(), false, getClass().getClassLoader());
            if (!LaunchInvoice.class.isAssignableFrom(launcher))
                throw new ModelException("El proceso de impresión no utiliza un launcher de facturas compatible");
        } catch (ClassNotFoundException | LinkageError | NullPointerException ex) {
            log.warn("Launcher no disponible para factura, proceso {}", processId, ex);
            throw new ModelException("No está disponible el launcher Jasper del comprobante");
        }
        int tableId = M_Table.getTableID("C_Invoice");
        if (tableId <= 0) throw new ModelException("Tabla de facturas no disponible");
        return render(info, ctx, process, 0, tableId, invoice.getID(), false);
    }

    private byte[] render(UserInfo info, Properties ctx, MProcess process, int allocationId,
                          int tableId, int recordId, boolean printRetentions) throws ModelException {
        int processId = process.getID();
        Trx trx = Trx.get("REST-OPRC-PRINT-" + UUID.randomUUID(), true);
        try {
            if (!trx.start()) throw new ModelException("No se pudo iniciar la generación del informe");
            MPInstance instance = new MPInstance(ctx, processId, recordId, trx.getTrxName());
            if (!instance.save()) throw new ModelException("No se pudo crear la instancia del informe");
            if (allocationId > 0) {
                // Parámetros de VOrdenPagoModel.mostrarInforme.
                MPInstancePara allocationParam = new MPInstancePara(instance, 10);
                allocationParam.setParameter("C_AllocationHdr_ID", String.valueOf(allocationId));
                if (!allocationParam.save()) throw new ModelException("No se pudo identificar el comprobante del informe");
                MPInstancePara retentionParam = new MPInstancePara(instance, 20);
                retentionParam.setParameter("PrintRetentions", printRetentions ? "Y" : "N");
                if (!retentionParam.save()) throw new ModelException("No se pudo configurar la impresión de retenciones");
            }

            ProcessInfo pi = allocationId > 0 ? new ProcessInfo(process.getName(), processId)
                    : new ProcessInfo(process.getName(), processId, tableId, recordId);
            pi.setAD_PInstance_ID(instance.getID());
            pi.setToStreamOnly(true);
            pi.setAD_Client_ID(info.getClientID());
            pi.setAD_User_ID(info.getUserID());
            // CORE instancia el classname de AD_Process y exporta el PDF.
            process.processIt(ctx, pi, trx);
            ByteArrayOutputStream stream = pi.getReportResultStream();
            byte[] pdf = stream == null ? null : stream.toByteArray();
            if (pi.isError() || !isPdf(pdf)) {
                log.warn("Informe OP/RC {} sin PDF válido: {}", processId, pi.getSummary());
                throw new ModelException("No se pudo generar el PDF del comprobante. Verifique la configuración del informe Jasper");
            }
            if (!trx.commit()) throw new ModelException("No se pudo confirmar la generación del informe");
            return pdf;
        } catch (ModelException e) {
            trx.rollback();
            throw e;
        } catch (RuntimeException | LinkageError e) {
            trx.rollback();
            log.error("Error generando informe OP/RC {} (imputación {}, documento {})", processId, allocationId, recordId, e);
            throw new ModelException("No se pudo generar el PDF del comprobante");
        } finally {
            trx.close(false);
        }
    }

    private int resolveProcess(UserInfo info, int orgId, String value) throws SQLException, ModelException {
        // Mismo Value que el cliente; preferir el de la compañía al del sistema.
        // Rechazar ambigüedad en un mismo ámbito antes de ejecutar código.
        String sql = "SELECT AD_Process_ID, AD_Client_ID, AD_Org_ID FROM AD_Process "
                + "WHERE Value=? AND IsActive='Y' AND AD_Client_ID IN (0,?) AND AD_Org_ID IN (0,?) "
                + "ORDER BY AD_Client_ID DESC, AD_Org_ID DESC, AD_Process_ID";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setString(1, value);
            ps.setInt(2, info.getClientID());
            ps.setInt(3, orgId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ModelException("No se encontró el informe de impresión: " + value);
                int id = rs.getInt(1);
                int client = rs.getInt(2);
                int org = rs.getInt(3);
                if (rs.next() && rs.getInt(2) == client && rs.getInt(3) == org)
                    throw new ModelException("Hay más de un informe activo de impresión: " + value);
                return id;
            }
        }
    }

    private boolean isPdf(byte[] pdf) {
        return pdf != null && pdf.length >= 5 && pdf[0] == '%' && pdf[1] == 'P'
                && pdf[2] == 'D' && pdf[3] == 'F' && pdf[4] == '-';
    }
}
