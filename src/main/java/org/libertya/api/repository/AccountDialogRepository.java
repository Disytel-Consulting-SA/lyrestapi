package org.libertya.api.repository;

import lombok.RequiredArgsConstructor;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.security.ClientOrgAuth;
import org.libertya.api.stub.model.ValidCombination;
import org.libertya.api.stub.model.WindowSchema;
import org.libertya.api.stub.model.WindowSchemaField;
import org.libertya.api.stub.model.WindowSchemaTab;
import org.openXpertya.model.MAcctSchema;
import org.openXpertya.model.MAcctSchemaElement;
import org.openXpertya.model.MClientInfo;
import org.openXpertya.model.MRole;
import org.springframework.stereotype.Repository;

import java.util.*;

/** Metadata del selector contable. No expone los tipos de elemento de CORE al cliente. */
@Repository
@RequiredArgsConstructor
public class AccountDialogRepository {
    // La misma ventana de diccionario que utiliza VAccountDialog.
    private static final int ACCOUNT_WINDOW_ID = 153;

    private final WindowSchemaRepository windowSchemas;
    private final ValidCombinationRepository combinations;

    public Map<String, Object> retrieve(UserInfo info, Integer schemaId, Integer combinationId, String language)
            throws AuthException, ModelException {
        if (!info.hasRole())
            throw new AuthException("Se requiere un rol para acceder al selector contable");

        ValidCombination current = null;
        if (combinationId != null && combinationId > 0) {
            current = combinations.<ValidCombination>retrieve(info, combinationId)
                    .orElseThrow(() -> new ModelException("No se encontró la combinación contable indicada"));
        }

        // Contexto de la ventana > esquema de la combinación existente > primario de la compañía.
        int effectiveId = schemaId == null ? 0 : schemaId;
        if (effectiveId <= 0 && current != null && current.getCAcctschemaId() != null)
            effectiveId = current.getCAcctschemaId();
        if (effectiveId <= 0) {
            MClientInfo clientInfo = MClientInfo.get(info.getCtx(), info.getClientID());
            if (clientInfo != null)
                effectiveId = clientInfo.getC_AcctSchema1_ID();
        }
        if (effectiveId <= 0)
            throw new ModelException("No hay un esquema contable definido para este contexto");

        MAcctSchema schema = new MAcctSchema(info.getCtx(), effectiveId, null);
        if (schema.getID() != effectiveId || !schema.isActive())
            throw new ModelException("El esquema contable no existe o está inactivo");
        if (schema.getAD_Client_ID() != info.getClientID())
            throw new AuthException("El esquema contable no pertenece a la compañía autenticada");
        ClientOrgAuth.validate(info, schema);

        WindowSchema window = windowSchemas.retrieve(info, ACCOUNT_WINDOW_ID, language);
        WindowSchemaTab tab = window == null || window.getTabs() == null ? null
                : window.getTabs().stream()
                        .filter(t -> "C_ValidCombination".equalsIgnoreCase(t.getTablename()))
                        .findFirst().orElse(null);
        MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
        if (tab == null || tab.getFields() == null || role == null || !role.isTableAccess(tab.getAdTableId(), true))
            throw new AuthException("No hay acceso a la ventana de combinaciones contables");

        Map<String, WindowSchemaField> fieldsByColumn = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (WindowSchemaField field : tab.getFields())
            fieldsByColumn.put(field.getColumnname(), field);

        List<WindowSchemaField> dimensions = new ArrayList<>();
        for (MAcctSchemaElement element : schema.getAcctSchemaElements()) {
            ClientOrgAuth.validate(info, element);
            String column = element.getColumnName();
            WindowSchemaField field = requiredField(fieldsByColumn, column);
            // La obligatoriedad depende del esquema, no de la columna de base de datos.
            field.ismandatory(element.isMandatory());
            dimensions.add(field);
        }
        if (dimensions.isEmpty())
            throw new ModelException("El esquema contable no tiene dimensiones activas");

        List<WindowSchemaField> textFields = new ArrayList<>();
        if (schema.isHasAlias())
            textFields.add(requiredField(fieldsByColumn, "Alias"));
        textFields.add(requiredField(fieldsByColumn, "Combination"));

        Map<String, String> context = new LinkedHashMap<>();
        context.put("C_AcctSchema_ID", String.valueOf(effectiveId));
        context.put("AD_Client_ID", String.valueOf(info.getClientID()));
        context.put("AD_Org_ID", String.valueOf(info.getOrgID()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("schema_id", effectiveId);
        result.put("name", schema.getName());
        result.put("dimensions", dimensions);
        result.put("text_fields", textFields);
        result.put("context_values", context);
        result.put("search_filter", "C_AcctSchema_ID=" + effectiveId + " AND AD_Client_ID="
                + info.getClientID() + " AND IsActive='Y' AND IsFullyQualified='Y'");
        result.put("current_record", current);
        return result;
    }

    private WindowSchemaField requiredField(Map<String, WindowSchemaField> fields, String column)
            throws ModelException {
        WindowSchemaField field = fields.get(column);
        if (field == null || Boolean.TRUE.equals(field.isIsencrypted()))
            throw new ModelException("No hay metadata disponible para la dimensión contable " + column);
        return field;
    }
}
