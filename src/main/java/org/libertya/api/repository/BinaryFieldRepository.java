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
        String name = table.getTableName() + "-" + recordId + "-" + column.getColumnName();
        return new BinaryContent(name + extension(data), data);
    }

    /** Solo firmas reconocibles; no inferir formatos específicos por tabla. */
    private String extension(byte[] data) {
        if (startsWith(data, 0x25, 0x50, 0x44, 0x46, 0x2d)) return ".pdf";
        if (startsWith(data, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) return ".png";
        if (startsWith(data, 0xff, 0xd8, 0xff)) return ".jpg";
        if (startsWith(data, 0x47, 0x49, 0x46, 0x38, 0x37, 0x61)
                || startsWith(data, 0x47, 0x49, 0x46, 0x38, 0x39, 0x61)) return ".gif";
        return ".bin";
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
