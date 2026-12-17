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
import org.openXpertya.model.MAccount;
import org.openXpertya.model.MElementValue;
import org.openXpertya.model.MOrg;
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
    private final ColumnLookupRepository lookups;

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
        result.put("can_create", role.isTableAccess(tab.getAdTableId(), false) && !Boolean.TRUE.equals(tab.isIsreadonly()) && !Boolean.FALSE.equals(tab.isIsinsertrecord()));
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

    /** Alta/reutilización explícita: el CRUD histórico conserva su semántica. */
    public ValidCombination resolve(UserInfo info, Integer schemaId, Map<String, String> values, String alias)
            throws AuthException, ModelException {
        if (schemaId == null || schemaId <= 0 || values == null)
            throw new ModelException("Debe indicar el esquema y las dimensiones");
        Map<String, Object> metadata = retrieve(info, schemaId, null, null);
        if (!Boolean.TRUE.equals(metadata.get("can_create")))
            throw new AuthException("No hay permiso para crear combinaciones contables");
        MAcctSchema schema = new MAcctSchema(info.getCtx(), schemaId, null);
        Map<String, Integer> ids = new HashMap<>();
        Map<String, String> context = new HashMap<>();
        context.put("AD_Client_ID", String.valueOf(info.getClientID()));
        context.put("C_AcctSchema_ID", String.valueOf(schemaId));
        @SuppressWarnings("unchecked")
        List<WindowSchemaField> fields = (List<WindowSchemaField>) metadata.get("dimensions");
        Set<String> supported = new HashSet<>(Arrays.asList("AD_Org_ID", "Account_ID", "M_Product_ID",
                "C_BPartner_ID", "AD_OrgTrx_ID", "C_LocFrom_ID", "C_LocTo_ID", "C_SalesRegion_ID",
                "C_Project_ID", "C_Campaign_ID", "C_Activity_ID", "User1_ID", "User2_ID"));
        Set<String> allowed = new HashSet<>();
        for (WindowSchemaField field : fields) {
            String column = field.getColumnname();
            if (!supported.contains(column))
                throw new ModelException("Dimensión no soportada: " + column);
            allowed.add(column);
            String raw = values.get(column);
            if (raw == null || raw.trim().isEmpty()) {
                if (Boolean.TRUE.equals(field.isIsmandatory()) || "Account_ID".equals(column) || "AD_Org_ID".equals(column))
                    throw new ModelException("Complete " + field.getName());
                continue;
            }
            if (!raw.matches("[0-9]{1,10}"))
                throw new ModelException("Valor inválido para " + field.getName());
            int id;
            try { id = Integer.parseInt(raw); }
            catch (NumberFormatException e) { throw new ModelException("Valor inválido para " + field.getName()); }
            if (id == 0 && !"AD_Org_ID".equals(column)) {
                if (Boolean.TRUE.equals(field.isIsmandatory()) || "Account_ID".equals(column))
                    throw new ModelException("Complete " + field.getName());
                continue;
            }
            ids.put(column, id);
            context.put(column, String.valueOf(id));
        }
        if (!allowed.containsAll(values.keySet()))
            throw new ModelException("Se enviaron dimensiones ajenas al esquema");
        int org = ids.getOrDefault("AD_Org_ID", 0);
        int account = ids.getOrDefault("Account_ID", 0);
        if (!ids.containsKey("AD_Org_ID") || account <= 0)
            throw new ModelException("Complete Organización y Cuenta");
        if (org > 0) {
            MOrg organization = MOrg.get(info.getCtx(), org);
            if (organization.getID() != org || organization.getAD_Client_ID() != info.getClientID() || !organization.isActive())
                throw new ModelException("Organización inválida");
        }
        // Validar la pertenencia al elemento contable del esquema, además del lookup.
        for (MAcctSchemaElement element : schema.getAcctSchemaElements()) {
            String column = element.getColumnName();
            if (("Account_ID".equals(column) || "User1_ID".equals(column) || "User2_ID".equals(column))
                    && ids.containsKey(column)) {
                MElementValue ev = new MElementValue(info.getCtx(), ids.get(column), null);
                if (ev.getID() != ids.get(column) || !ev.isActive() || ev.isSummary()
                        || ev.getC_Element_ID() != element.getC_Element_ID())
                    throw new ModelException("Valor ajeno al elemento contable: " + column);
                ClientOrgAuth.validate(info, ev);
                context.put("C_Element_ID", String.valueOf(element.getC_Element_ID()));
                WindowSchemaField field = fields.stream().filter(f -> column.equals(f.getColumnname())).findFirst().get();
                if (!lookups.isSelectable(info, field.getAdColumnId(), String.valueOf(ids.get(column)), context))
                    throw new ModelException("Valor no seleccionable: " + field.getName());
                context.remove("C_Element_ID");
            }
        }
        for (WindowSchemaField field : fields) {
            String column = field.getColumnname();
            if (!ids.containsKey(column) || "Account_ID".equals(column) || "User1_ID".equals(column) || "User2_ID".equals(column))
                continue;
            if (!lookups.isSelectable(info, field.getAdColumnId(), String.valueOf(ids.get(column)), context))
                throw new ModelException("Valor no seleccionable: " + field.getName());
        }
        if (alias != null && !schema.isHasAlias())
            throw new ModelException("El esquema no admite alias");
        MAccount candidate = new MAccount(info.getCtx(), 0, null);
        candidate.setClientOrg(info.getClientID(), org);
        ClientOrgAuth.validateWrite(info, candidate, false);
        // CORE busca la combinación activa exacta y persiste si no existe.
        MAccount combination = MAccount.get(info.getCtx(), info.getClientID(), org, schemaId, account,
                ids.getOrDefault("M_Product_ID", 0), ids.getOrDefault("C_BPartner_ID", 0),
                ids.getOrDefault("AD_OrgTrx_ID", 0), ids.getOrDefault("C_LocFrom_ID", 0),
                ids.getOrDefault("C_LocTo_ID", 0), ids.getOrDefault("C_SalesRegion_ID", 0),
                ids.getOrDefault("C_Project_ID", 0), ids.getOrDefault("C_Campaign_ID", 0),
                ids.getOrDefault("C_Activity_ID", 0), ids.getOrDefault("User1_ID", 0), ids.getOrDefault("User2_ID", 0));
        if (combination == null || combination.getID() <= 0)
            throw new ModelException("CORE no pudo resolver la combinación contable");
        ClientOrgAuth.validate(info, combination);
        if (alias != null) {
            String normalized = alias.isEmpty() ? null : alias;
            if (!Objects.equals(normalized, combination.getAlias())) {
                ClientOrgAuth.validateWrite(info, combination, true);
                combination.setAlias(normalized);
                if (!combination.save())
                    throw new ModelException("No se pudo guardar el alias de la combinación");
            }
        }
        return combinations.<ValidCombination>retrieve(info, combination.getID())
                .orElseThrow(() -> new ModelException("No se pudo recuperar la combinación resultante"));
    }

    private WindowSchemaField requiredField(Map<String, WindowSchemaField> fields, String column)
            throws ModelException {
        WindowSchemaField field = fields.get(column);
        if (field == null || Boolean.TRUE.equals(field.isIsencrypted()))
            throw new ModelException("No hay metadata disponible para la dimensión contable " + column);
        return field;
    }
}
