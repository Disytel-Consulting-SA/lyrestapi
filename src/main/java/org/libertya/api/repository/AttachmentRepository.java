package org.libertya.api.repository;

import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.security.ClientOrgAuth;
import org.openXpertya.model.MAttachment;
import org.openXpertya.model.MAttachmentEntry;
import org.openXpertya.model.M_Table;
import org.openXpertya.model.PO;
import org.openXpertya.util.DB;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class AttachmentRepository {
    private final GenericRepository generic;

    private PO owner(UserInfo info, int tableId, int recordId)
            throws AuthException, ModelException, NotFoundException {
        if (info == null || !info.hasRole())
            throw new AuthException("Se requiere un rol para acceder a adjuntos");
        if (tableId <= 0 || recordId <= 0)
            throw new ModelException("Se requiere una tabla y un registro persistido");
        M_Table table = M_Table.get(info.getCtx(), tableId);
        if (table == null || table.getAD_Table_ID() != tableId || !table.isActive())
            throw new NotFoundException("Tabla no disponible");
        // No permitir acceso indirecto al contenedor de otro registro.
        if ("AD_Attachment".equalsIgnoreCase(table.getTableName()))
            throw new AuthException("El acceso a adjuntos requiere su registro propietario");
        GenericRepository.TableSpec spec = generic.resolveTable(info, table.getTableName());
        if (!spec.hasStandardKey() || spec.isView())
            throw new ModelException("Identidad no compatible con adjuntos de CORE");
        PO po = generic.getPO(info, spec.getTableName(), new int[]{recordId}, null);
        if (po == null || po.getID() != recordId || po.get_Table_ID() != tableId)
            throw new NotFoundException("Registro propietario no disponible");
        return po;
    }

    private void verifyOwner(MAttachment attachment, PO owner) throws AuthException {
        if (attachment.getAD_Table_ID() != owner.get_Table_ID()
                || attachment.getRecord_ID() != owner.getID()
                || attachment.getAD_Client_ID() != owner.getAD_Client_ID()
                || attachment.getAD_Org_ID() != owner.getAD_Org_ID())
            throw new AuthException("El adjunto no corresponde al contexto de su propietario");
    }

    private String version(MAttachment attachment) {
        try {
            byte[] bytes = attachment.getBinaryData();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            if (bytes != null) digest.update(bytes);
            byte[] hash = digest.digest();
            StringBuilder result = new StringBuilder();
            for (byte b : hash) result.append(String.format("%02x", b & 0xff));
            return result.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public Map<String, Object> list(UserInfo info, int tableId, int recordId)
            throws AuthException, ModelException, NotFoundException {
        PO owner = owner(info, tableId, recordId);
        MAttachment attachment = MAttachment.get(info.getCtx(), tableId, recordId);
        List<Map<String, Object>> entries = new ArrayList<>();
        Map<String, Object> result = new LinkedHashMap<>();
        if (attachment != null) {
            verifyOwner(attachment, owner);
            MAttachmentEntry[] items = attachment.getEntries();
            for (int i = 0; i < items.length; i++) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("index", i);
                entry.put("name", items[i].getName());
                entry.put("remote", items[i].getM_UID() != null);
                entries.add(entry);
            }
        }
        result.put("attachment_id", attachment == null ? null : attachment.getID());
        result.put("version", attachment == null ? null : version(attachment));
        result.put("text", attachment == null ? null : attachment.getTextMsg());
        result.put("entries", entries);
        return result;
    }

    public BinaryContent read(UserInfo info, int attachmentId, int index, String expectedVersion)
            throws AuthException, ModelException, NotFoundException {
        if (info == null || !info.hasRole())
            throw new AuthException("Se requiere un rol para acceder a adjuntos");
        if (attachmentId <= 0 || index < 0 || expectedVersion == null)
            throw new ModelException("Se requiere adjunto, índice y versión");
        int tableId, recordId;
        // Resolver propietario antes de cargar el LOB o consultar el manejador externo.
        try (PreparedStatement ps = DB.prepareStatement(
                "SELECT AD_Table_ID, Record_ID FROM AD_Attachment WHERE AD_Attachment_ID=?", null)) {
            ps.setInt(1, attachmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new NotFoundException("Adjunto no disponible");
                tableId = rs.getInt(1);
                recordId = rs.getInt(2);
            }
        } catch (SQLException ex) {
            throw new ModelException("No se pudo resolver el propietario del adjunto");
        }
        PO owner = owner(info, tableId, recordId);
        MAttachment attachment = new MAttachment(info.getCtx(), attachmentId, null);
        if (attachment.getID() != attachmentId)
            throw new NotFoundException("Adjunto no disponible");
        verifyOwner(attachment, owner);
        if (!version(attachment).equals(expectedVersion))
            throw new ModelException("El adjunto cambió; vuelva a consultar sus entradas");
        MAttachmentEntry entry = attachment.getEntry(index);
        if (entry == null) throw new NotFoundException("Entrada no disponible");
        if (entry.getM_UID() != null && entry.getM_handler() == null)
            throw new ModelException("Manejador de adjuntos externos no disponible");
        byte[] data = entry.getData();
        if (data == null) throw new ModelException("No se pudo recuperar el contenido del archivo");
        return new BinaryContent(entry.getName(), data);
    }
}
