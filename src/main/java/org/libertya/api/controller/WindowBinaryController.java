package org.libertya.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.*;
import org.libertya.api.repository.WindowRecordRepository;
import org.libertya.api.repository.WindowSchemaRepository;
import org.libertya.api.security.JWTUtils;
import org.libertya.api.stub.model.*;
import org.libertya.api.util.SchemaUtils;
import org.openXpertya.model.M_Table;
import org.openXpertya.model.M_Column;
import org.openXpertya.util.DB;
import org.openXpertya.util.DisplayType;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.io.IOException;

@Controller
@RequiredArgsConstructor
public class WindowBinaryController {
    private final WindowRecordRepository records;
    private final WindowSchemaRepository schemas;
    private final SchemaUtils schemaUtils;
    private final JWTUtils jwt;
    private final HttpServletRequest request;

    public static class Changes {
        public Map<Integer, Map<String, Object>> ancestors;
        public Map<String, Object> identity;
        public Map<String, Object> values;
        public List<Integer> columns;
        public List<Integer> clear;
    }

    @RequestMapping(value="/v1.0/windowbinary/{tabId}/record", method={RequestMethod.POST, RequestMethod.PUT},
            consumes="multipart/form-data", produces="application/json")
    public ResponseEntity<?> save(@PathVariable("tabId") int tabId,
            @RequestParam("changes") String json,
            @RequestParam(value="files", required=false) List<MultipartFile> files) {
        try {
            UserInfo info = jwt.infoOf(request);
            if (info == null || !info.hasRole()) throw new AuthException("Se requiere un rol");
            boolean inserting = "POST".equals(request.getMethod());
            Changes body = new ObjectMapper().readValue(json, Changes.class);
            if (body == null || body.ancestors == null || body.values == null || (!inserting && body.identity == null))
                throw new ModelException("Falta contexto o valores");
            int windowId = DB.getSQLValue(null, "SELECT AD_Window_ID FROM AD_Tab WHERE AD_Tab_ID=? AND IsActive='Y'", tabId);
            if (windowId <= 0) throw new NotFoundException("Pestaña no disponible");
            WindowSchema schema = schemas.retrieve(info, windowId, null);
            WindowSchemaTab tab = null;
            if (schema != null && schema.getTabs() != null)
                for (WindowSchemaTab candidate : schema.getTabs())
                    if (Integer.valueOf(tabId).equals(candidate.getAdTabId())) { tab = candidate; break; }
            if (tab == null || tab.getCrudEndpoints() == null) throw new AuthException("Pestaña no disponible");
            String endpoint = tab.getCrudEndpoints().get(inserting ? "POST" : "PUT");
            String contextual = "/v1.0/windowrecords/" + tabId + "/records" + (inserting ? "" : "/{recordId}");
            if (!contextual.equals(endpoint))
                throw new AuthException("El contrato de escritura de esta pestaña no admite binarios multipart");
            if ("AD_Attachment".equalsIgnoreCase(tab.getTablename()))
                throw new AuthException("Utilice el servicio específico de adjuntos");
            M_Table table = M_Table.get(info.getCtx(), tab.getAdTableId());
            Map<Integer, WindowSchemaField> allowed = new HashMap<>();
            for (WindowSchemaField field : tab.getFields()) {
                if (field.getReference() == null || !"binary".equals(field.getReference().getType())
                        || !Boolean.TRUE.equals(field.isIsdisplayed()) || Boolean.TRUE.equals(field.isIsreadonly())
                        || Boolean.TRUE.equals(field.isIsvirtual()) || Boolean.TRUE.equals(field.isIsencrypted())
                        || Boolean.TRUE.equals(field.isIskey()) || Boolean.TRUE.equals(field.isIsparent())
                        || Boolean.TRUE.equals(field.isHasCallout())) continue;
                M_Column column = table.getColumn(field.getColumnname());
                if (column == null || !column.isActive() || column.isVirtualColumn()
                        || column.getAD_Reference_ID() != DisplayType.Binary
                        || (!inserting && !column.isUpdateable())
                        || schemaUtils.getSensitiveColumnIds(table.getAD_Table_ID()).contains(column.getAD_Column_ID())) continue;
                allowed.put(field.getAdColumnId(), field);
            }
            Map<String,Object> values = new LinkedHashMap<>(body.values);
            // Los binarios solo se aceptan mediante las partes explícitas.
            for (String key : values.keySet()) {
                M_Column column = schemaUtils.getColumnResolver(table.getTableName(), info.getCtx()).resolve(key);
                if (column != null && column.getAD_Reference_ID() == DisplayType.Binary)
                    throw new ModelException("Utilice las partes binarias del request");
            }
            List<Integer> columns = body.columns == null ? Collections.emptyList() : body.columns;
            List<Integer> clear = body.clear == null ? Collections.emptyList() : body.clear;
            List<MultipartFile> uploads = files == null ? Collections.emptyList() : files;
            if (columns.size() != uploads.size() || columns.size() + clear.size() == 0)
                throw new ModelException("Partes binarias inválidas");
            Set<Integer> used = new HashSet<>();
            for (int i = 0; i < columns.size(); i++) {
                Integer id = columns.get(i);
                WindowSchemaField field = allowed.get(id);
                if (field == null || !used.add(id)) throw new AuthException("Columna binaria no editable o repetida");
                values.put(field.getColumnname(), uploads.get(i).getBytes());
            }
            for (Integer id : clear) {
                WindowSchemaField field = allowed.get(id);
                if (field == null || !used.add(id) || Boolean.TRUE.equals(field.isIsmandatory()))
                    throw new AuthException("Columna binaria no admite eliminación");
                values.put(field.getColumnname(), schemaUtils.getNullValue());
            }
            if (inserting)
                return ResponseEntity.status(HttpStatus.CREATED).body(records.insertTabRecordByIdentity(info, tabId, body.ancestors, values));
            records.updateTabRecordByIdentity(info, tabId, body.identity, body.ancestors, values);
            return ResponseEntity.ok(Collections.singletonMap("saved", true));
        } catch (AuthException | SecurityException e) { return error(HttpStatus.FORBIDDEN, e.getMessage()); }
        catch (NotFoundException e) { return error(HttpStatus.NOT_FOUND, e.getMessage()); }
        catch (ModelException | IllegalArgumentException | IOException e) { return error(HttpStatus.CONFLICT, e.getMessage()); }
    }

    private ResponseEntity<?> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Collections.singletonMap("message", message));
    }
}
