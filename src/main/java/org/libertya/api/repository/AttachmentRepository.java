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
import org.openXpertya.model.MPreference;
import org.openXpertya.attachment.AttachmentIntegrationInterface;
import org.openXpertya.util.Trx;
import org.springframework.web.multipart.MultipartFile;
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
            digest.update((byte)0);
            if (attachment.getTextMsg() != null) digest.update(attachment.getTextMsg().getBytes(java.nio.charset.StandardCharsets.UTF_8));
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
        result.putAll(capabilities(info, owner));
        return result;
    }

    // CORE resuelve los límites con Env global; usar la compañía del propietario
    // explícitamente en REST para no mezclar contextos concurrentes.
    private int limit(PO owner, boolean remote) {
        String key = remote ? "RemoteAttachmentMaxSize" : "LocalAttachmentMaxSize";
        for (String attribute : new String[]{key + "_" + owner.get_TableName(), key}) {
            String raw = MPreference.GetCustomPreferenceValue(attribute, owner.getAD_Client_ID(), null, null, true);
            if (raw != null && !raw.trim().isEmpty()) {
                try { return Integer.parseInt(raw); } catch (NumberFormatException ignored) {}
            }
        }
        return -1;
    }

    private int remoteLimit(PO owner, AttachmentIntegrationInterface handler) {
        int limit = limit(owner, true);
        Integer external = handler == null ? null : handler.getMaxSizeAllowed();
        if (external != null && external > 0 && limit != 0)
            limit = limit < 0 ? external : Math.min(limit, external);
        return limit;
    }

    private Map<String, Object> capabilities(UserInfo info, PO owner) {
        boolean writable = true;
        try { ClientOrgAuth.validateWrite(info, owner, true); }
        catch (AuthException ex) { writable = false; }
        int local = limit(owner, false);
        AttachmentIntegrationInterface handler = MAttachment.isExternalAttachmentEnabled()
                ? MAttachment.getIntegrationImpl() : null;
        int remote = remoteLimit(owner, handler);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("can_write", writable);
        result.put("local_enabled", writable && (MAttachment.isLocalAttachmentEnabled() || info.getClientID() == 0) && local != 0);
        result.put("remote_enabled", writable && handler != null && remote != 0);
        result.put("local_max_bytes", local);
        result.put("remote_max_bytes", remote);
        return result;
    }

    public static class Changes {
        public Integer attachment_id;
        public String version;
        public String text;
        public List<Integer> remove;
        public List<Boolean> remote;
        public boolean delete_all;
    }

    /** Un único guardado CORE para los cambios confirmados en el diálogo. */
    public Map<String, Object> apply(UserInfo info, int tableId, int recordId, Changes change, List<MultipartFile> uploads)
            throws AuthException, ModelException, NotFoundException {
        if (change == null) throw new ModelException("Se requieren cambios");
        PO initial = owner(info, tableId, recordId);
        ClientOrgAuth.validateWrite(info, initial, true);
        Trx trx = Trx.createTrx(Trx.createTrxName());
        boolean committed = false;
        try {
            String tx = trx.getTrxName();
            String table = initial.get_TableName();
            // Serializar escritores REST, incluso cuando aún no existe AD_Attachment.
            try (PreparedStatement ps = DB.prepareStatement("SELECT 1 FROM " + table + " WHERE " + table + "_ID=? FOR UPDATE", tx)) {
                ps.setInt(1, recordId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new NotFoundException("Registro propietario no disponible");
                }
            }
            PO owner = generic.getPO(info, table, new int[]{recordId}, tx);
            if (owner == null || owner.getID() != recordId) throw new NotFoundException("Registro propietario no disponible");
            ClientOrgAuth.validateWrite(info, owner, true);
            int currentId = 0;
            try (PreparedStatement ps = DB.prepareStatement("SELECT AD_Attachment_ID FROM AD_Attachment WHERE AD_Table_ID=? AND Record_ID=? ORDER BY AD_Attachment_ID DESC LIMIT 1 FOR UPDATE", tx)) {
                ps.setInt(1, tableId); ps.setInt(2, recordId);
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) currentId = rs.getInt(1); }
            }
            MAttachment attachment = currentId == 0 ? null : new MAttachment(info.getCtx(), currentId, tx);
            if (!Objects.equals(change.attachment_id, currentId == 0 ? null : Integer.valueOf(currentId))
                    || !Objects.equals(change.version, attachment == null ? null : version(attachment)))
                throw new ModelException("El adjunto cambió; vuelva a consultar sus entradas");
            if (attachment != null) verifyOwner(attachment, owner);
            List<MultipartFile> files = uploads == null ? Collections.emptyList() : uploads;
            List<Boolean> modes = change.remote == null ? Collections.emptyList() : change.remote;
            List<Integer> remove = change.remove == null ? Collections.emptyList() : change.remove;
            if (files.size() != modes.size()) throw new ModelException("Falta indicar el almacenamiento de cada archivo");
            if (change.delete_all) {
                if (!files.isEmpty() || !remove.isEmpty()) throw new ModelException("La eliminación completa es una operación independiente");
                if (attachment != null) deleteAttachment(attachment);
            } else {
                if (attachment == null) {
                    attachment = new MAttachment(info.getCtx(), tableId, recordId, tx);
                    attachment.setClientOrg(owner.getAD_Client_ID(), owner.getAD_Org_ID());
                }
                MAttachmentEntry[] entries = attachment.getEntries();
                Set<Integer> removals = new HashSet<>(remove);
                if (removals.size() != remove.size()) throw new ModelException("Índices de eliminación duplicados");
                for (Integer i : removals)
                    if (i == null || i < 0 || i >= entries.length) throw new ModelException("Entrada inválida");
                Set<String> names = new HashSet<>();
                for (int i = 0; i < entries.length; i++)
                    if (!removals.contains(i)) names.add(entries[i].getName());
                Map<String, Object> caps = capabilities(info, owner);
                AttachmentIntegrationInterface handler = Boolean.TRUE.equals(caps.get("remote_enabled")) ? MAttachment.getIntegrationImpl() : null;
                List<byte[]> contents = new ArrayList<>();
                for (int i = 0; i < files.size(); i++) {
                    MultipartFile file = files.get(i);
                    boolean remote = Boolean.TRUE.equals(modes.get(i));
                    String name = file.getOriginalFilename();
                    if (name == null || name.trim().isEmpty() || name.contains("/") || name.contains("\\") || name.chars().anyMatch(Character::isISOControl) || !names.add(name))
                        throw new ModelException("Nombre de archivo inválido o duplicado");
                    if (!Boolean.TRUE.equals(caps.get(remote ? "remote_enabled" : "local_enabled")))
                        throw new AuthException("Almacenamiento no habilitado");
                    int max = (Integer)caps.get(remote ? "remote_max_bytes" : "local_max_bytes");
                    if (max > 0 && file.getSize() > max) throw new ModelException("El archivo supera el tamaño permitido");
                    contents.add(file.getBytes());
                }
                // CORE elimina el contenedor al confirmar la última entrada.
                if (entries.length == removals.size() && files.isEmpty()) {
                    if (currentId != 0) deleteAttachment(attachment);
                } else {
                    List<Integer> ordered = new ArrayList<>(removals);
                    ordered.sort(Collections.reverseOrder());
                    for (int i : ordered) if (!attachment.deleteEntry(i)) throw new ModelException("No se pudo quitar la entrada");
                    for (int i = 0; i < files.size(); i++)
                        if (!attachment.addEntry(files.get(i).getOriginalFilename(), contents.get(i), Boolean.TRUE.equals(modes.get(i)) ? handler : null))
                            throw new ModelException("No se pudo incorporar el archivo");
                    // Mantener TextMsg cambiado hasta save: CORE utiliza este campo para marcar cambios en entradas.
                    attachment.setTextMsg(change.text);
                    if (!attachment.save()) throw new ModelException("No se pudieron guardar los adjuntos");
                }
            }
            if (!trx.commit()) throw new ModelException("No se pudo confirmar la transacción");
            committed = true;
        } catch (java.io.IOException | SQLException ex) {
            throw new ModelException("No se pudieron procesar los adjuntos");
        } finally {
            try { if (!committed) trx.rollback(); } finally { trx.close(false); }
        }
        return list(info, tableId, recordId);
    }

    private void deleteAttachment(MAttachment attachment) throws ModelException {
        // beforeDelete de CORE recorre m_items directamente. Inicializar las
        // entradas, incluyendo sus UID remotos, igual que los clientes Swing/ZK.
        attachment.getEntries();
        if (!attachment.delete(true)) {
            String detail = org.openXpertya.util.CLogger.retrieveErrorAsString();
            throw new ModelException("No se pudo eliminar el adjunto"
                    + (detail == null || detail.trim().isEmpty() ? "" : ": " + detail));
        }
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
