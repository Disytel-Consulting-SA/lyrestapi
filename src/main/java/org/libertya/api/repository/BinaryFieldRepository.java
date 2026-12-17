package org.libertya.api.repository;

import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.util.SchemaUtils;
import org.openXpertya.model.M_Table;
import org.openXpertya.model.M_Column;
import org.openXpertya.model.PO;
import org.openXpertya.util.DisplayType;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class BinaryFieldRepository {
    private final GenericRepository generic;
    private final SchemaUtils schemaUtils;

    private BinaryContent value(UserInfo info, int tableId, int recordId, int columnId)
            throws AuthException, ModelException, NotFoundException {
        if (info == null || !info.hasRole()) throw new AuthException("Se requiere un rol");
        if (tableId <= 0 || recordId <= 0 || columnId <= 0) throw new ModelException("Identidad inválida");
        M_Table table = M_Table.get(info.getCtx(), tableId);
        if (table == null || table.getAD_Table_ID() != tableId || !table.isActive())
            throw new NotFoundException("Tabla no disponible");
        if ("AD_Attachment".equalsIgnoreCase(table.getTableName()))
            throw new AuthException("Utilice el servicio específico de adjuntos");
        GenericRepository.TableSpec spec = generic.resolveTable(info, table.getTableName());
        if (!spec.hasStandardKey() || spec.isView())
            throw new ModelException("Identidad no compatible con campos binarios");
        PO owner = generic.getPO(info, spec.getTableName(), new int[]{recordId}, null);
        if (owner == null || owner.getID() != recordId || owner.get_Table_ID() != tableId)
            throw new NotFoundException("Registro no disponible");
        M_Column column = null;
        for (M_Column candidate : table.getColumns(false))
            if (candidate.getAD_Column_ID() == columnId) { column = candidate; break; }
        if (column == null || !column.isActive() || column.isVirtualColumn()
                || column.getAD_Reference_ID() != DisplayType.Binary)
            throw new NotFoundException("Columna binaria no disponible");
        if (schemaUtils.getSensitiveColumnIds(tableId).contains(columnId))
            throw new AuthException("Columna confidencial");
        Object raw = owner.get_Value(column.getColumnName());
        if (raw == null) return null;
        if (!(raw instanceof byte[])) throw new ModelException("Tipo de contenido binario no soportado");
        byte[] data = (byte[])raw;
        String name = table.getTableName() + "-" + column.getColumnName() + "-" + recordId;
        return new BinaryContent(name + extension(data), data);
    }

    /** Solo firmas reconocibles; no inferir formatos específicos por tabla. */
    private String extension(byte[] data) {
        if (startsWith(data, 0x25, 0x50, 0x44, 0x46, 0x2d)) return ".pdf";
        if (startsWith(data, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) return ".png";
        if (startsWith(data, 0xff, 0xd8, 0xff)) return ".jpg";
        if (startsWith(data, 0x47, 0x49, 0x46, 0x38, 0x37, 0x61)
                || startsWith(data, 0x47, 0x49, 0x46, 0x38, 0x39, 0x61)) return ".gif";
        // TC_OBJECT (0x73), TC_CLASSDESC (0x72) y nombre de la clase raíz.
        // No deserializar contenido recibido del usuario.
        if (startsWith(data, 0xac, 0xed, 0x00, 0x05, 0x73, 0x72) && data.length >= 8) {
            byte[] name = "net.sf.jasperreports.engine.JasperReport".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            int length = ((data[6] & 0xff) << 8) | (data[7] & 0xff);
            if (length == name.length && data.length >= 8 + length) {
                boolean matches = true;
                for (int i = 0; i < length; i++)
                    if (data[8 + i] != name[i]) { matches = false; break; }
                if (matches) return ".jasper";
            }
        }
        if (isJrxml(data)) return ".jrxml";
        return ".bin";
    }

    /** Leer únicamente el elemento raíz, sin resolver DTD ni entidades externas. */
    private boolean isJrxml(byte[] data) {
        if (data.length == 0) return false;
        // Acotar la inspección y evitar parsear contenido arbitrario de gran tamaño.
        int length = Math.min(data.length, 65536);
        javax.xml.stream.XMLStreamReader reader = null;
        try {
            javax.xml.stream.XMLInputFactory factory = javax.xml.stream.XMLInputFactory.newFactory();
            factory.setProperty(javax.xml.stream.XMLInputFactory.SUPPORT_DTD, false);
            factory.setProperty(javax.xml.stream.XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
            factory.setXMLResolver((publicId, systemId, baseURI, namespace) -> {
                throw new javax.xml.stream.XMLStreamException("Resolución externa no permitida");
            });
            reader = factory.createXMLStreamReader(new java.io.ByteArrayInputStream(data, 0, length));
            while (reader.hasNext()) {
                if (reader.next() == javax.xml.stream.XMLStreamConstants.START_ELEMENT)
                    return "jasperReport".equals(reader.getLocalName());
            }
        } catch (javax.xml.stream.XMLStreamException | IllegalArgumentException ex) {
            return false;
        } finally {
            if (reader != null) try { reader.close(); } catch (javax.xml.stream.XMLStreamException ignored) {}
        }
        return false;
    }

    private boolean startsWith(byte[] data, int... signature) {
        if (data.length < signature.length) return false;
        for (int i = 0; i < signature.length; i++)
            if ((data[i] & 0xff) != signature[i]) return false;
        return true;
    }

    public Map<String, Object> describe(UserInfo info, int tableId, int recordId, int columnId)
            throws AuthException, ModelException, NotFoundException {
        BinaryContent content = value(info, tableId, recordId, columnId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("present", content != null);
        result.put("size", content == null ? null : content.data.length);
        return result;
    }

    public BinaryContent read(UserInfo info, int tableId, int recordId, int columnId)
            throws AuthException, ModelException, NotFoundException {
        BinaryContent content = value(info, tableId, recordId, columnId);
        if (content == null) throw new NotFoundException("Campo binario vacío");
        return content;
    }
}
