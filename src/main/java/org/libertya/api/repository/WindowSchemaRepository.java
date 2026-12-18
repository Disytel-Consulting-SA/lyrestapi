package org.libertya.api.repository;

import org.libertya.api.stub.model.WindowSchema;
import org.libertya.api.stub.model.WindowSchemaField;
import org.libertya.api.stub.model.WindowSchemaReference;
import org.libertya.api.stub.model.WindowSchemaReferenceValue;
import org.libertya.api.stub.model.WindowSchemaTab;
import org.openXpertya.util.DB;
import org.springframework.stereotype.Repository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.InputStream;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;

import org.libertya.api.common.UserInfo;
import org.libertya.api.util.WindowFieldDefaultResolver;
import org.libertya.api.util.SchemaUtils;
import org.springframework.beans.factory.annotation.Autowired;

@Repository
public class WindowSchemaRepository {

    private static final int REFERENCE_LIST = ReferenceMetadataResolver.REFERENCE_LIST;
    private static final int REFERENCE_TABLE = ReferenceMetadataResolver.REFERENCE_TABLE;
    private static final int REFERENCE_TABLE_DIRECT = ReferenceMetadataResolver.REFERENCE_TABLE_DIRECT;
    private static final int REFERENCE_YESNO = ReferenceMetadataResolver.REFERENCE_YESNO;
    private static final int REFERENCE_LOCATION = ReferenceMetadataResolver.REFERENCE_LOCATION;
    private static final int REFERENCE_ACCOUNT = 25;
    private static final int REFERENCE_BUTTON = ReferenceMetadataResolver.REFERENCE_BUTTON;
    private static final int REFERENCE_SEARCH = ReferenceMetadataResolver.REFERENCE_SEARCH;


    private static final String DEFAULT_LANGUAGE = "es_AR";

    /*
     * Mapping tabla Libertya -> endpoint REST.
     *
     * Se genera automáticamente mediante utils/genSchema.sh
     * y se encuentra en:
     *
     * src/main/resources/table-endpoints.properties
     */
    private static final Properties TABLE_ENDPOINTS = loadTableEndpoints();

    /** Mapping tabla Libertya -> endpoint para POST de headers en Draft */
    private static final Properties TABLE_CREATE_ENDPOINTS = loadTableCreateEndpoints();

    private final Map<String, AbstractRepository> repositoriesByTable;
    private final GenericRepository genericRepository;
    private final ObjectProvider<RequestMappingHandlerMapping> handlerMapping;
    private volatile Set<String> specificCrudMappings;

    @Autowired
    private SchemaUtils schemaUtils;

    public WindowSchemaRepository(List<AbstractRepository> repositories, GenericRepository genericRepository,
            @Qualifier("requestMappingHandlerMapping") ObjectProvider<RequestMappingHandlerMapping> handlerMapping) {
        this.genericRepository = genericRepository;
        this.handlerMapping = handlerMapping;
        repositoriesByTable = new HashMap<>();

        for (AbstractRepository repository : repositories) {
            if (repository.getTableName() != null) {
                repositoriesByTable.put(repository.getTableName().toLowerCase(), repository);
            }
        }
    }

    private List<String> getPkColumns(String tableName, String dataEndpoint, GenericRepository.TableSpec genericSpec) {
        if (dataEndpoint == null && genericSpec == null) return null;

        AbstractRepository repository = repositoriesByTable.get(tableName.toLowerCase());
        if (repository != null) {
            String[] pkColumns = repository.getPkColumns();
            return pkColumns != null ? Arrays.asList(pkColumns) : Arrays.asList(tableName + "_ID");
        }

        return genericSpec != null ? Arrays.asList(genericSpec.getKeyColumns()) : null;
    }

    /**
     * Resuelve compatibilidad genérica independientemente de la existencia de
     * endpoints específicos: estos conservan prioridad por operación.
     * La disponibilidad se determina en tiempo de consulta, sin modificar
     * table-endpoints.properties (generado por utils/genSchema.sh).
     */
    private GenericRepository.TableSpec resolveGenericFallback(UserInfo info, String tableName) {
        if (info == null)
            return null;
        try {
            return genericRepository.resolveTable(info, tableName);
        } catch (org.libertya.api.exception.ModelException | org.libertya.api.exception.NotFoundException ex) {
            return null;
        }
    }

    /**
     * Inspecciona los mappings HTTP efectivamente registrados por Spring,
     * incluidos los definidos en interfaces OpenAPI generadas.
     */
    private static Set<String> collectCrudMappings(RequestMappingHandlerMapping mapping) {
        Set<String> result = new HashSet<>();
        for (RequestMappingInfo info : mapping.getHandlerMethods().keySet()) {
            for (String path : info.getPatternValues()) {
                for (RequestMethod method : info.getMethodsCondition().getMethods())
                    result.add(method.name() + " " + path);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    private boolean supportsSpecific(RequestMethod method, String path) {
        if (path == null) return false;
        Set<String> mappings = specificCrudMappings;
        if (mappings == null) {
            mappings = collectCrudMappings(handlerMapping.getObject());
            specificCrudMappings = mappings;
        }
        return mappings.contains(method.name() + " " + path);
    }

    /**
     * Prioriza operaciones específicas realmente publicadas y usa el endpoint
     * genérico para completar las faltantes cuando la tabla es compatible.
     * El schema no reemplaza los controles de permisos del servidor.
     */
    private Map<String, String> resolveCrudEndpoints(UserInfo info, String dataEndpoint, String createEndpoint,
            GenericRepository.TableSpec genericSpec, boolean readOnly, boolean insertRecord) {
        Map<String, String> endpoints = new LinkedHashMap<>();
        String genericEndpoint = genericSpec != null
                ? "/v1.0/generic/" + genericSpec.getTableName() : null;
        boolean writable = !readOnly && genericSpec != null
                && !genericSpec.isView() && genericSpec.hasStandardKey();
        if (writable) {
            try {
                genericRepository.checkWriteAccess(info, genericSpec);
            } catch (org.libertya.api.exception.AuthException ex) {
                writable = false;
            }
        }

        if (supportsSpecific(RequestMethod.GET, dataEndpoint))
            endpoints.put("GET", dataEndpoint);
        else if (genericEndpoint != null)
            endpoints.put("GET", genericEndpoint);

        if (!readOnly && insertRecord) {
            if (supportsSpecific(RequestMethod.POST, createEndpoint))
                endpoints.put("POST", createEndpoint);
            else if (supportsSpecific(RequestMethod.POST, dataEndpoint))
                endpoints.put("POST", dataEndpoint);
            else if (writable)
                endpoints.put("POST", genericEndpoint);
        }

        if (!readOnly) {
            if (supportsSpecific(RequestMethod.PUT, dataEndpoint == null ? null : dataEndpoint + "/{id}"))
                endpoints.put("PUT", dataEndpoint + "/{id}");
            else if (writable)
                endpoints.put("PUT", genericEndpoint + "/{id}");

            if (supportsSpecific(RequestMethod.DELETE, dataEndpoint == null ? null : dataEndpoint + "/{id}"))
                endpoints.put("DELETE", dataEndpoint + "/{id}");
            else if (writable)
                endpoints.put("DELETE", genericEndpoint + "/{id}");
        }
        return endpoints;
    }

    /**
     * Mantiene compatibilidad con llamadas sin contexto ni idioma.
     */
    public WindowSchema retrieve(Integer windowId) {
        return retrieve(null, windowId, null);
    }

    /**
     * Mantiene compatibilidad con llamadas sin contexto.
     */
    public WindowSchema retrieve(Integer windowId, String language) {
        return retrieve(null, windowId, language);
    }

    /**
     * Recupera el schema completo de una ventana
     * utilizando el contexto del request.
     */
    public WindowSchema retrieve(UserInfo info, Integer windowId, String language) {
        boolean translated = true;
        String effectiveLanguage = (language != null && !language.trim().isEmpty()) ? language.trim() : DEFAULT_LANGUAGE;

        /*
         * Las expresiones se construyen de esta manera
         * para evitar joins a las tablas _Trl cuando no
         * se solicita idioma.
         */
        String windowName = translated ? "COALESCE(wt.name, w.name)" : "w.name";
        String windowDescription = translated ? "COALESCE(wt.description, w.description)" : "w.description";
        String tabName = translated ? "COALESCE(tt.name, t.name)" : "t.name";
        String tabDescription = translated ? "COALESCE(tt.description, t.description)" : "t.description";
        String fieldName = translated ? "COALESCE(ft.name, f.name)" : "f.name";
        String fieldDescription = translated ? "COALESCE(ft.description, f.description)" : "f.description";
        String fieldGroupName = translated ? "COALESCE(fgt.name, fg.name)" : "fg.name";

        StringBuilder sql = new StringBuilder();

        sql.append(" SELECT ");
        sql.append("   w.ad_window_id, ");
        sql.append("   ").append(windowName).append(" AS window_name, ");
        sql.append("   ").append(windowDescription).append(" AS window_description, ");
        sql.append("   w.issotrx AS window_issotrx, ");

        sql.append("   t.ad_tab_id, ");
        sql.append("   ").append(tabName).append(" AS tab_name, ");
        sql.append("   ").append(tabDescription).append(" AS tab_description, ");
        sql.append("   t.seqno AS tab_seqno, ");
        sql.append("   t.tablevel AS tab_tablevel, ");
        sql.append("   t.whereclause AS tab_whereclause, ");
        sql.append("   t.orderbyclause AS tab_orderbyclause, ");
        sql.append("   t.isreadonly AS tab_isreadonly, ");
        sql.append("   t.isinsertrecord AS tab_isinsertrecord, ");

        /*
         * AD_Tab.AD_Column_ID es el override explícito
         * para la columna master/detail.
         */
        sql.append("   t.ad_column_id AS tab_link_column_id, ");
        sql.append("   tc.columnname AS tab_link_columnname, ");

        sql.append("   tb.ad_table_id, ");
        sql.append("   tb.tablename, ");

        sql.append("   f.ad_field_id, ");
        sql.append("   ").append(fieldName).append(" AS field_name, ");
        sql.append("   ").append(fieldDescription).append(" AS field_description, ");
        sql.append("   f.seqno AS field_seqno, ");
        sql.append("   f.isdisplayed, ");
        sql.append("   f.isdisplayedingrid, ");
        sql.append("   f.isreadonly AS field_isreadonly, ");
        sql.append("   f.issameline AS field_issameline, ");
        sql.append("   f.ad_fieldgroup_id, ");
        sql.append("   ").append(fieldGroupName).append(" AS fieldgroup, ");
        sql.append("   c.ad_process_id, ");

        sql.append("   c.ad_column_id, ");
        sql.append("   c.columnname, ");
        sql.append("   c.columnsql, ");
        sql.append("   c.ad_reference_id, ");
        sql.append("   c.ad_reference_value_id, ");
        sql.append("   c.ismandatory, ");
        sql.append("   c.iskey, ");
        sql.append("   c.isparent, ");
        sql.append("   c.isselectioncolumn, ");
        sql.append("   c.callout, ");
        sql.append("   c.defaultvalue ");

        sql.append(" FROM ad_window w ");

        /*
         * Traducción de ventana.
         */
        if (translated) {
            sql.append(" LEFT JOIN ad_window_trl wt ON wt.ad_window_id = w.ad_window_id AND wt.ad_language = ? ");
        }

        sql.append(" JOIN ad_tab t ON t.ad_window_id = w.ad_window_id ");

        /*
         * Traducción de pestaña.
         */
        if (translated) {
            sql.append(" LEFT JOIN ad_tab_trl tt ON tt.ad_tab_id = t.ad_tab_id AND tt.ad_language = ? ");
        }

        sql.append(" JOIN ad_table tb ON tb.ad_table_id = t.ad_table_id ");
        sql.append(" JOIN ad_field f ON f.ad_tab_id = t.ad_tab_id ");
        sql.append(" LEFT JOIN ad_fieldgroup fg ON fg.ad_fieldgroup_id = f.ad_fieldgroup_id ");

        /*
         * Traducción de campo.
         */
        if (translated) {
            sql.append(" LEFT JOIN ad_field_trl ft ON ft.ad_field_id = f.ad_field_id AND ft.ad_language = ? ");
            sql.append(" LEFT JOIN ad_fieldgroup_trl fgt ON fgt.ad_fieldgroup_id = fg.ad_fieldgroup_id AND fgt.ad_language = ? ");
        }

        sql.append(" JOIN ad_column c ON c.ad_column_id = f.ad_column_id ");

        /*
         * LEFT JOIN porque AD_Tab.AD_Column_ID
         * puede no estar configurado.
         */
        sql.append(" LEFT JOIN ad_column tc ON tc.ad_column_id = t.ad_column_id "
                + "AND tc.ad_table_id = t.ad_table_id AND tc.isactive = 'Y' ");

        sql.append(" WHERE w.ad_window_id = ? ");
        sql.append("   AND w.isactive = 'Y' ");
        sql.append("   AND t.isactive = 'Y' ");
        sql.append("   AND f.isactive = 'Y' ");
        sql.append("   AND c.isactive = 'Y' ");

        sql.append(" ORDER BY t.seqno, f.seqno ");

        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            ps = DB.prepareStatement(sql.toString(), null);
            int parameterIndex = 1;

            /*
             * Los parámetros de idioma aparecen antes que
             * windowId en el SQL porque pertenecen a los JOIN.
             */
            if (translated) {
                ps.setString(parameterIndex++, effectiveLanguage);
                ps.setString(parameterIndex++, effectiveLanguage);
                ps.setString(parameterIndex++, effectiveLanguage);
                ps.setString(parameterIndex++, effectiveLanguage); // FieldGroup
            }

            ps.setInt(parameterIndex, windowId);
            rs = ps.executeQuery();

            WindowSchema schema = null;
            Integer currentTabId = null;
            WindowSchemaTab currentTab = null;

            /*
             * Tabs creadas en orden SeqNo.
             * Se utilizan para determinar el padre estructural.
             */
            List<WindowSchemaTab> createdTabs = new ArrayList<>();

            /*
             * Guarda el override explícito definido
             * en AD_Tab.AD_Column_ID.
             */
            Map<Integer, String> explicitLinkColumns = new HashMap<>();
            Map<Integer, Integer> fieldProcessIds = new HashMap<>();
            Map<Integer, Set<Integer>> sensitiveColumnsByTable = new HashMap<>();

            while (rs.next()) {
                /*
                 * La ventana se crea una única vez.
                 */
                if (schema == null) {
                    schema = new WindowSchema()
                            .adWindowId(rs.getInt("ad_window_id"))
                            .name(rs.getString("window_name"))
                            .description(rs.getString("window_description"))
                            .issotrx("Y".equals(rs.getString("window_issotrx")));
                }

                Integer tabId = rs.getInt("ad_tab_id");

                /*
                 * Nueva pestaña.
                 */
                if (!tabId.equals(currentTabId)) {
                    int tablevel = rs.getInt("tab_tablevel");
                    String tableName = rs.getString("tablename");
                    String dataEndpoint = TABLE_ENDPOINTS.getProperty(tableName);
                    String createEndpoint = TABLE_CREATE_ENDPOINTS.getProperty(tableName);
                    GenericRepository.TableSpec genericSpec = null;
                    String dataEndpointError = null;
                    if (info != null) {
                        try {
                            genericSpec = genericRepository.resolveTable(info, tableName);
                        } catch (org.libertya.api.exception.ModelException | org.libertya.api.exception.NotFoundException ex) {
                            dataEndpointError = ex.getMessage();
                        }
                    }
                    // La identidad de diccionario es independiente del soporte
                    // del endpoint genérico histórico (que requiere una clave numérica).
                    GenericRepository.TableSpec identitySpec = genericSpec;
                    if (identitySpec == null && info != null) {
                        try {
                            identitySpec = genericRepository.resolveTableIdentity(info, tableName);
                        } catch (org.libertya.api.exception.ModelException | org.libertya.api.exception.NotFoundException ex) {
                            // Conservar el diagnóstico de disponibilidad del endpoint histórico.
                        }
                    }
                    // El endpoint específico conserva prioridad. El fallback
                    // genérico se resuelve por operación en resolveCrudEndpoints,
                    // sin sustituir el endpoint declarado para la tabla.
                    if (dataEndpoint == null && genericSpec != null)
                        dataEndpoint = "/v1.0/generic/" + genericSpec.getTableName();
                    else if (dataEndpoint == null && identitySpec != null)
                        dataEndpoint = "/v1.0/genericidentity/" + identitySpec.getTableName();

                    boolean readOnly = "Y".equals(rs.getString("tab_isreadonly"));
                    boolean insertRecord = "Y".equals(rs.getString("tab_isinsertrecord"));

                    currentTab = new WindowSchemaTab()
                            .adTabId(tabId)
                            .name(rs.getString("tab_name"))
                            .description(rs.getString("tab_description"))
                            .seqno(rs.getInt("tab_seqno"))
                            .tablevel(tablevel)
                            .whereclause(rs.getString("tab_whereclause"))
                            .orderbyclause(rs.getString("tab_orderbyclause"))
                            .isreadonly(readOnly)
                            .isinsertrecord(insertRecord)
                            .adTableId(rs.getInt("ad_table_id"))
                            .tablename(tableName)
                            .dataEndpoint(dataEndpoint)
                            .dataEndpointError(dataEndpoint == null ? dataEndpointError : null)
                            .createEndpoint(createEndpoint)
                            .crudEndpoints(resolveCrudEndpoints(info, dataEndpoint, createEndpoint, genericSpec, readOnly, insertRecord))
                            .pkColumns(getPkColumns(tableName, dataEndpoint, identitySpec));

                    /*
                     * Padre estructural:
                     * una pestaña de nivel N depende de la
                     * primera pestaña anterior cuyo nivel sea N-1.
                     */
                    if (tablevel > 0) {
                        Integer parentTabId = findParentTabId(createdTabs, tablevel);
                        if (parentTabId != null) {
                            currentTab.parentAdTabId(parentTabId);
                        }
                    }

                    /*
                     * Guardar override explícito de la columna
                     * master/detail, si existe.
                     */
                    String explicitLinkColumn = rs.getString("tab_link_columnname");
                    if (rs.getInt("tab_link_column_id") > 0) {
                        // Un override inválido no puede caer al fallback IsParent.
                        explicitLinkColumns.put(tabId, explicitLinkColumn == null ? "" : explicitLinkColumn);
                    }

                    schema.addTabsItem(currentTab);
                    createdTabs.add(currentTab);
                    currentTabId = tabId;
                }

                /*
                 * Campo de la pestaña.
                 * Combina metadata de AD_Field y AD_Column.
                 */
                boolean confidential = sensitiveColumnsByTable
                        .computeIfAbsent(rs.getInt("ad_table_id"), schemaUtils::getSensitiveColumnIds)
                        .contains(rs.getInt("ad_column_id"));
                WindowSchemaField field = new WindowSchemaField()
                        .adFieldId(rs.getInt("ad_field_id"))
                        .name(rs.getString("field_name"))
                        .description(rs.getString("field_description"))
                        .seqno(rs.getObject("field_seqno") == null ? null : rs.getInt("field_seqno"))
                        .isdisplayed("Y".equals(rs.getString("isdisplayed")))
                        .isdisplayedingrid("Y".equals(rs.getString("isdisplayedingrid")))
                        .isreadonly("Y".equals(rs.getString("field_isreadonly")))
                        .issameline("Y".equals(rs.getString("field_issameline")))
                        .fieldgroup(rs.getString("fieldgroup"))
                        .adColumnId(rs.getInt("ad_column_id"))
                        .columnname(rs.getString("columnname"))
                        .adReferenceId(rs.getInt("ad_reference_id"))
                        .adReferenceValueId(rs.getInt("ad_reference_value_id"))
                        .ismandatory("Y".equals(rs.getString("ismandatory")))
                        .isencrypted(confidential)
                        .isvirtual(rs.getString("columnsql") != null && !rs.getString("columnsql").isEmpty())
                        .iskey("Y".equals(rs.getString("iskey")))
                        .isparent("Y".equals(rs.getString("isparent")))
                        .isselectioncolumn("Y".equals(rs.getString("isselectioncolumn")))
                        .hasCallout(rs.getString("callout") != null && !rs.getString("callout").trim().isEmpty())
                        .defaultvalue(confidential ? null : WindowFieldDefaultResolver.resolve(
                                info,
                                rs.getInt("ad_reference_id"),
                                rs.getString("columnname"),
                                "Y".equals(rs.getString("iskey")),
                                "Y".equals(rs.getString("isparent")),
                                rs.getString("defaultvalue")
                        ));

                Integer processId = (Integer) rs.getObject("ad_process_id");
                if (processId != null && processId > 0) {
                    fieldProcessIds.put(field.getAdFieldId(), processId);
                }

                currentTab.addFieldsItem(field);
            }

            if (schema != null) {
                /*
                 * Resolver relaciones master/detail.
                 */
                filterVisibleTabs(info, windowId, schema);
                resolveLinkColumns(schema, explicitLinkColumns);
                resolveContextualCrudEndpoints(info, schema, explicitLinkColumns);

                /*
                 * Resolver listas AD_Ref_List.
                 * Sigue siendo una única consulta adicional
                 * para todas las listas utilizadas por la ventana.
                 */
                resolveListReferences(schema, effectiveLanguage);

                /*
                 * Tipos semánticos para frontend.
                 */
                resolveBooleanReferences(schema);
                resolveLookupReferences(schema);
                resolveLocationReferences(schema);
                resolveAccountReferences(schema);
                resolveButtonReferences(schema, fieldProcessIds);
                resolveVisualReferences(schema);
            }

            return schema;

        } catch (Exception e) {
            throw new RuntimeException(
                    "Error recuperando schema de ventana " + windowId + (translated ? " para idioma " + effectiveLanguage : ""),
                    e
            );
        } finally {
            DB.close(rs, ps);
        }
    }

    /**
     * Utiliza la misma construcción de ventana que las lecturas contextuales.
     * Conserva la jerarquía original y descarta ramas cuyo padre no es visible.
     */
    private void filterVisibleTabs(UserInfo info, int windowId, WindowSchema schema) {
        if (info == null || !info.hasRole() || schema.getTabs() == null) return;

        Properties ctx = new Properties();
        ctx.putAll(info.getCtx());
        Set<Integer> visible = new HashSet<>();
        org.openXpertya.model.MWindowVO vo = org.openXpertya.model.MWindowVO.create(ctx, 1, windowId);
        if (vo != null) {
            org.openXpertya.model.MWindow window = new org.openXpertya.model.MWindow(vo);
            try {
                Map<Integer, WindowSchemaTab> schemaTabs = new HashMap<>();
                for (WindowSchemaTab tab : schema.getTabs())
                    schemaTabs.put(tab.getAdTabId(), tab);

                for (int i = 0; i < window.getTabCount(); i++) {
                    org.openXpertya.model.MTab coreTab = window.getTab(i);
                    visible.add(coreTab.getAD_Tab_ID());
                    WindowSchemaTab schemaTab = schemaTabs.get(coreTab.getAD_Tab_ID());
                    if (schemaTab == null || schemaTab.getFields() == null)
                        continue;

                    Map<Integer, org.openXpertya.model.MField> coreFields = new HashMap<>();
                    for (org.openXpertya.model.MField coreField : coreTab.getFields())
                        coreFields.put(coreField.getAD_Field_ID(), coreField);

                    for (WindowSchemaField field : schemaTab.getFields()) {
                        org.openXpertya.model.MField coreField = coreFields.get(field.getAdFieldId());
                        // Sin evaluar DisplayLogic: la visibilidad dinámica se resuelve
                        // por separado en WindowFieldStateEngine para cada registro.
                        if (coreField != null)
                            field.ismandatory(coreField.isMandatory(false));
                    }
                }
            } finally {
                window.dispose();
                org.openXpertya.util.Env.clearWinContext(ctx, 1);
            }
        }

        Set<Integer> retained = new HashSet<>();
        Iterator<WindowSchemaTab> iterator = schema.getTabs().iterator();
        while (iterator.hasNext()) {
            WindowSchemaTab tab = iterator.next();
            if (!visible.contains(tab.getAdTabId()) || (tab.getTablevel() > 0
                    && !retained.contains(tab.getParentAdTabId()))) {
                iterator.remove();
            } else {
                retained.add(tab.getAdTabId());
            }
        }
    }

    /**
     * Carga el mapping tabla -> endpoint REST generado por utils/genSchema.sh.
     */
    private static Properties loadTableEndpoints() {
        Properties properties = new Properties();

        try (InputStream input = WindowSchemaRepository.class.getClassLoader().getResourceAsStream("table-endpoints.properties")) {
            if (input == null) {
                throw new IllegalStateException("No se encontró table-endpoints.properties en el classpath");
            }
            properties.load(input);
            return properties;
        } catch (Exception e) {
            throw new IllegalStateException("Error cargando table-endpoints.properties", e);
        }
    }


    /**
     * Carga el mapping tabla -> endpoint REST alternativo para creación
     * generado por utils/genSchema.sh.
     */
    private static Properties loadTableCreateEndpoints() {
        Properties properties = new Properties();

        try (InputStream input = WindowSchemaRepository.class.getClassLoader().getResourceAsStream("table-create-endpoints.properties")) {
            if (input == null) {
                throw new IllegalStateException("No se encontró table-create-endpoints.properties en el classpath");
            }
            properties.load(input);
            return properties;
        } catch (Exception e) {
            throw new IllegalStateException("Error cargando table-create-endpoints.properties", e);
        }
    }


    /**
     * Determina el padre estructural de una pestaña.
     */
    private Integer findParentTabId(List<WindowSchemaTab> tabs, int currentLevel) {
        int parentLevel = currentLevel - 1;

        for (int i = tabs.size() - 1; i >= 0; i--) {
            WindowSchemaTab candidate = tabs.get(i);
            if (candidate.getTablevel() != null && candidate.getTablevel().intValue() == parentLevel) {
                return candidate.getAdTabId();
            }
        }
        return null;
    }

    /**
     * Resuelve la columna master/detail de cada pestaña.
     */
    private void resolveLinkColumns(WindowSchema schema, Map<Integer, String> explicitLinkColumns) {
        if (schema.getTabs() == null) return;

        List<WindowSchemaTab> tabs = schema.getTabs();

        for (int tabIndex = 0; tabIndex < tabs.size(); tabIndex++) {
            WindowSchemaTab tab = tabs.get(tabIndex);

            if (tab.getTablevel() == null || tab.getTablevel() == 0) {
                continue;
            }

            /*
             * 1. Override explícito en AD_Tab.AD_Column_ID.
             */
            String explicitColumn = explicitLinkColumns.get(tab.getAdTabId());
            if (explicitColumn != null && !explicitColumn.isEmpty()) {
                tab.linkColumnname(explicitColumn);
                continue;
            }

            /*
             * Obtener columnas IsParent.
             */
            List<WindowSchemaField> parentFields = getParentFields(tab);

            /*
             * 2. Un único candidato.
             */
            if (parentFields.size() == 1) {
                tab.linkColumnname(parentFields.get(0).getColumnname());
                continue;
            }

            /*
             * 3. Múltiples candidatos.
             */
            if (parentFields.size() > 1) {
                String linkColumn = resolveLinkFromPreviousTabs(tabs, tabIndex, parentFields);
                if (linkColumn != null) {
                    tab.linkColumnname(linkColumn);
                }
            }
        }
    }

    /**
     * Replica el criterio de resolveParentLinkColumn del repositorio
     * contextual: una única columna activa IsParent en AD_Column.
     * No depende de que la columna tenga un AD_Field visible.
     */
    private boolean hasUniqueParentColumn(Integer tableId, String parentKey) {
        if (tableId == null || parentKey == null)
            return false;
        String sql = "SELECT ColumnName FROM AD_Column WHERE AD_Table_ID=? "
                + "AND IsActive='Y' AND IsParent='Y' AND UPPER(ColumnName)=UPPER(?)";
        String candidate = null;
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            ps.setInt(1, tableId);
            ps.setString(2, parentKey);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (candidate != null)
                        return false;
                    candidate = rs.getString(1);
                }
            }
        } catch (java.sql.SQLException ex) {
            return false;
        }
        return candidate != null && candidate.equalsIgnoreCase(parentKey);
    }

    /**
     * Las escrituras de ventanas dinámicas no deben caer silenciosamente
     * en el CRUD genérico, que no aplica el WhereClause de la pestaña.
     * Solo se anuncian endpoints contextuales cuando toda la rama posee
     * relaciones directas inequívocas verificables en metadatos.
     */
    private void resolveContextualCrudEndpoints(UserInfo info, WindowSchema schema,
            Map<Integer, String> explicitLinkColumns) {
        if (schema.getTabs() == null)
            return;
        Map<Integer, WindowSchemaTab> byId = new HashMap<>();
        Map<Integer, Boolean> supported = new HashMap<>();
        Map<Integer, Set<String>> ancestorKeys = new HashMap<>();
        for (WindowSchemaTab tab : schema.getTabs()) {
            byId.put(tab.getAdTabId(), tab);
            boolean relationSupported = true;
            Set<String> keys = new HashSet<>();
            if (tab.getTablevel() != null && tab.getTablevel() > 0) {
                WindowSchemaTab parent = byId.get(tab.getParentAdTabId());
                relationSupported = parent != null
                        && Boolean.TRUE.equals(supported.get(parent.getAdTabId()))
                        && parent.getPkColumns() != null && parent.getPkColumns().size() == 1;
                if (relationSupported) {
                    keys.addAll(ancestorKeys.get(parent.getAdTabId()));
                    String parentKey = parent.getPkColumns().get(0);
                    // parentValues identifica ancestros por nombre de PK:
                    // dos ancestros con la misma PK serían ambiguos.
                    relationSupported = !"AD_Client_ID".equalsIgnoreCase(parentKey)
                            && !"AD_Org_ID".equalsIgnoreCase(parentKey)
                            && !"AD_Role_ID".equalsIgnoreCase(parentKey)
                            && !"AD_User_ID".equalsIgnoreCase(parentKey)
                            && keys.add(parentKey.toLowerCase(Locale.ROOT));
                }
                if (relationSupported) {
                    String parentKey = parent.getPkColumns().get(0);
                    String explicit = explicitLinkColumns.get(tab.getAdTabId());
                    if (explicit != null) {
                        relationSupported = explicit.equalsIgnoreCase(parentKey);
                    } else {
                        // El backend consulta AD_Column completo, no solo
                        // los campos presentes en el formulario AD_Field.
                        relationSupported = hasUniqueParentColumn(tab.getAdTableId(), parentKey);
                        if (relationSupported)
                            tab.linkColumnname(parentKey);
                    }
                }
            }
            GenericRepository.TableSpec spec = null;
            if (info != null) {
                try {
                    spec = genericRepository.resolveTableIdentity(info, tab.getTablename());
                } catch (org.libertya.api.exception.ModelException | org.libertya.api.exception.NotFoundException ex) {
                    // Sin identidad verificable no se anuncian escrituras.
                }
            }
            boolean writable = relationSupported && spec != null
                    && !spec.isView() && (spec.hasStandardKey() || !spec.isDocument())
                    && !Boolean.TRUE.equals(tab.isIsreadonly());
            if (writable) {
                try {
                    genericRepository.checkWriteAccess(info, spec);
                } catch (org.libertya.api.exception.AuthException ex) {
                    writable = false;
                }
            }
            supported.put(tab.getAdTabId(), relationSupported && spec != null && !spec.isView()
                    && spec.hasLegacyNumericKey());
            ancestorKeys.put(tab.getAdTabId(), keys);
            Map<String, String> endpoints = new LinkedHashMap<>();
            if (tab.getCrudEndpoints() != null && tab.getCrudEndpoints().get("GET") != null)
                endpoints.put("GET", tab.getCrudEndpoints().get("GET"));
            if (writable && spec.hasStandardKey()) {
                String base = "/v1.0/windowrecords/" + tab.getAdTabId() + "/records";
                if (Boolean.TRUE.equals(tab.isIsinsertrecord()))
                    endpoints.put("POST", base);
                endpoints.put("PUT", base + "/{recordId}");
                endpoints.put("DELETE", base + "/{recordId}");
            }
            if (spec != null && !spec.hasLegacyNumericKey())
                endpoints.put("GET", "/v1.0/genericidentity/" + spec.getTableName());
            if (writable && !spec.hasStandardKey()) {
                String base = "/v1.0/windowidentity/" + tab.getAdTabId();
                boolean insertSupported = spec.getKeyColumns().length > 1
                        || "AD_Language".equalsIgnoreCase(spec.getKeyColumns()[0]);
                if (insertSupported && Boolean.TRUE.equals(tab.isIsinsertrecord()))
                    endpoints.put("POST", base + "/records");
                endpoints.put("PUT", base + "/record");
                if (spec.supportsIdentityDelete())
                    endpoints.put("DELETE", base + "/record");
            }
            // Los contratos específicos históricos tienen prioridad en pestañas raíz.
            // En detalles se conserva la validación contextual de los ancestros.
            if (writable && spec.hasStandardKey() && Integer.valueOf(0).equals(tab.getTablevel())
                    && tab.getCrudEndpoints() != null) {
                for (String method : Arrays.asList("POST", "PUT", "DELETE")) {
                    String endpoint = tab.getCrudEndpoints().get(method);
                    if (!endpoints.containsKey(method) || endpoint == null
                            || !endpoint.startsWith("/v1.0/")
                            || endpoint.matches("(?i)/v1\\.0/(generic|genericidentity|windowrecords|windowidentity)/.*"))
                        continue;
                    boolean specific = "POST".equals(method)
                            ? endpoint.equals(tab.getCreateEndpoint()) || endpoint.equals(tab.getDataEndpoint())
                            : tab.getDataEndpoint() != null && endpoint.equals(tab.getDataEndpoint() + "/{id}");
                    if (specific)
                        endpoints.put(method, endpoint);
                }
            }
            tab.crudEndpoints(endpoints);
        }
    }

    /**
     * Resuelve campos Button.
     */
    /**
     * Resuelve campos Button.
     */
    private void resolveButtonReferences(WindowSchema schema, Map<Integer, Integer> fieldProcessIds) {
        if (schema.getTabs() == null)
            return;

        for (WindowSchemaTab tab : schema.getTabs()) {
            if (tab.getFields() == null)
                continue;

            for (WindowSchemaField field : tab.getFields()) {
                if (field.getAdReferenceId() == null || field.getAdReferenceId() != REFERENCE_BUTTON)
                    continue;

                WindowSchemaReference reference = new WindowSchemaReference().type("button");

                if ("DocAction".equals(field.getColumnname())) {
                    reference.buttonType("document-action");
                } else if ("CreateFrom".equalsIgnoreCase(field.getColumnname())
                        && ("C_Invoice".equalsIgnoreCase(tab.getTablename())
                            || "M_InOut".equalsIgnoreCase(tab.getTablename()))) {
                    // Como en VCreateFrom, estos botones tienen un diálogo específico.
                    // No ejecutar el AD_Process asociado como si fuese un proceso común.
                    reference.buttonType("create-from");
                    if ("M_InOut".equalsIgnoreCase(tab.getTablename()))
                        reference.endpoint("/v1.0/createfrom/" + tab.getAdTabId());
                } else {
                    Integer processId = fieldProcessIds.get(field.getAdFieldId());

                    if (processId != null && processId > 0) {
                        reference.buttonType("process");
                        reference.processId(processId);
                    }
                }

                field.reference(reference);
            }
        }
    }

    /**
     * Recupera los campos marcados IsParent='Y'.
     */
    private List<WindowSchemaField> getParentFields(WindowSchemaTab tab) {
        List<WindowSchemaField> result = new ArrayList<>();
        if (tab.getFields() == null) return result;

        for (WindowSchemaField field : tab.getFields()) {
            if (Boolean.TRUE.equals(field.isIsparent())) {
                result.add(field);
            }
        }
        return result;
    }

    /**
     * Resuelve una columna master/detail cuando existen múltiples candidatos IsParent.
     */
    private String resolveLinkFromPreviousTabs(List<WindowSchemaTab> tabs, int currentTabIndex, List<WindowSchemaField> parentFields) {
        for (int i = currentTabIndex - 1; i >= 0; i--) {
            WindowSchemaTab previousTab = tabs.get(i);
            if (previousTab.getFields() == null) continue;

            for (WindowSchemaField previousField : previousTab.getFields()) {
                if (!Boolean.TRUE.equals(previousField.isIskey())) continue;

                String keyColumn = previousField.getColumnname();
                if (keyColumn == null) continue;

                for (WindowSchemaField parentField : parentFields) {
                    String parentColumn = parentField.getColumnname();
                    if (parentColumn != null && keyColumn.equalsIgnoreCase(parentColumn)) {
                        return parentColumn;
                    }
                }
            }
        }
        return null;
    }


    /**
     * Resuelve campos con referencia Location (Address).
     *
     * A diferencia de Table / Table Direct, una Location
     * posee un editor específico compuesto por varios
     * atributos de C_Location.
     */
    private void resolveLocationReferences(WindowSchema schema) {

        if (schema.getTabs() == null)
            return;

        for (WindowSchemaTab tab : schema.getTabs()) {

            if (tab.getFields() == null)
                continue;

            for (WindowSchemaField field : tab.getFields()) {

                if (
                        field.getAdReferenceId() != null &&
                                field.getAdReferenceId() == REFERENCE_LOCATION
                ) {
                    field.setReference(
                            new WindowSchemaReference()
                                    .type("location")
                                    .endpoint("/v1.0/locations")
                    );
                }
            }
        }
    }


    /**
     * Resuelve todas las referencias de tipo List utilizadas por la ventana.
     * Se recuperan todos los AD_Reference_ID utilizados y luego todos los valores mediante una única consulta.
     */
    private void resolveListReferences(WindowSchema schema, String language) {
        Set<Integer> referenceIds = new LinkedHashSet<>();

        /*
         * Primera pasada: determinar qué listas necesita esta ventana.
         */
        for (WindowSchemaTab tab : schema.getTabs()) {
            if (tab.getFields() == null) continue;

            for (WindowSchemaField field : tab.getFields()) {
                if (field.getAdReferenceId() != null
                        && field.getAdReferenceId() == REFERENCE_LIST
                        && field.getAdReferenceValueId() != null
                        && field.getAdReferenceValueId() > 0) {
                    referenceIds.add(field.getAdReferenceValueId());
                }
            }
        }

        if (referenceIds.isEmpty()) return;

        /*
         * Recuperar todos los valores de todas las listas en una sola query.
         */
        Map<Integer, List<WindowSchemaReferenceValue>> valuesByReference = loadListReferenceValues(referenceIds, language);

        /*
         * Segunda pasada: asociar a cada field su definición semántica.
         */
        for (WindowSchemaTab tab : schema.getTabs()) {
            if (tab.getFields() == null) continue;

            for (WindowSchemaField field : tab.getFields()) {
                if (field.getAdReferenceId() == null || field.getAdReferenceId() != REFERENCE_LIST) {
                    continue;
                }

                WindowSchemaReference reference = new WindowSchemaReference().type("list");
                List<WindowSchemaReferenceValue> values = valuesByReference.get(field.getAdReferenceValueId());

                if (values != null) {
                    for (WindowSchemaReferenceValue value : values) {
                        reference.addValuesItem(value);
                    }
                }
                field.reference(reference);
            }
        }
    }

    /**
     * Resuelve campos Yes/No.
     */
    private void resolveBooleanReferences(WindowSchema schema) {
        if (schema.getTabs() == null) return;

        for (WindowSchemaTab tab : schema.getTabs()) {
            if (tab.getFields() == null) continue;

            for (WindowSchemaField field : tab.getFields()) {
                if (field.getAdReferenceId() != null && field.getAdReferenceId() == REFERENCE_YESNO) {
                    field.reference(new WindowSchemaReference().type("boolean"));
                }
            }
        }
    }

    /**
     * Resuelve referencias Table, Table Direct y Search.
     * Table/Table Direct se renderizan como lookup.
     * Search utiliza el mismo endpoint de resolución, pero el frontend lo presenta mediante ventana modal.
     */
    private void resolveLookupReferences(WindowSchema schema) {
        if (schema.getTabs() == null) return;

        for (WindowSchemaTab tab : schema.getTabs()) {
            if (tab.getFields() == null) continue;

            for (WindowSchemaField field : tab.getFields()) {
                Integer referenceId = field.getAdReferenceId();
                if (referenceId == null) continue;

                String endpoint = "/v1.0/columns/" + field.getAdColumnId() + "/lookup";

                /*
                 * Table / Table Direct
                 */
                if (referenceId == REFERENCE_TABLE || referenceId == REFERENCE_TABLE_DIRECT) {
                    field.reference(new WindowSchemaReference().type("lookup").endpoint(endpoint));
                    continue;
                }

                /*
                 * Search
                 */
                if (referenceId == REFERENCE_SEARCH) {
                    field.reference(new WindowSchemaReference().type("search").endpoint(endpoint));
                }
            }
        }
    }

    /**
     * Recupera en una única consulta los valores correspondientes a múltiples AD_Reference_ID.
     * Si language viene informado, intenta obtener Name desde AD_Ref_List_Trl.
     * Si no existe traducción, se utiliza rl.Name.
     */
    private Map<Integer, List<WindowSchemaReferenceValue>> loadListReferenceValues(Set<Integer> referenceIds, String language) {
        Map<Integer, List<WindowSchemaReferenceValue>> result = new HashMap<>();
        boolean translated = language != null && !language.trim().isEmpty();

        StringJoiner placeholders = new StringJoiner(",");
        for (int i = 0; i < referenceIds.size(); i++) {
            placeholders.add("?");
        }

        String listName = translated ? "COALESCE(rlt.name, rl.name)" : "rl.name";

        StringBuilder sql = new StringBuilder();
        sql.append(" SELECT rl.ad_reference_id, rl.value, ").append(listName).append(" AS name ");
        sql.append(" FROM ad_ref_list rl ");

        if (translated) {
            sql.append(" LEFT JOIN ad_ref_list_trl rlt ON rlt.ad_ref_list_id = rl.ad_ref_list_id AND rlt.ad_language = ? ");
        }

        sql.append(" WHERE rl.isactive = 'Y' ");
        sql.append("   AND rl.ad_reference_id IN (").append(placeholders).append(") ");
        sql.append(" ORDER BY rl.ad_reference_id, name ");

        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            ps = DB.prepareStatement(sql.toString(), null);
            int parameterIndex = 1;

            /*
             * El parámetro del JOIN aparece antes que los IDs del IN.
             */
            if (translated) {
                ps.setString(parameterIndex++, language.trim());
            }

            for (Integer referenceId : referenceIds) {
                ps.setInt(parameterIndex++, referenceId);
            }

            rs = ps.executeQuery();

            while (rs.next()) {
                Integer referenceId = rs.getInt("ad_reference_id");
                WindowSchemaReferenceValue value = new WindowSchemaReferenceValue()
                        .value(rs.getString("value"))
                        .name(rs.getString("name"));

                result.computeIfAbsent(referenceId, key -> new ArrayList<>()).add(value);
            }

            return result;

        } catch (Exception e) {
            throw new RuntimeException(
                    "Error recuperando valores de AD_Ref_List" + (translated ? " para idioma " + language : ""),
                    e
            );
        } finally {
            DB.close(rs, ps);
        }
    }

    private void resolveAccountReferences(WindowSchema schema) {
        if (schema.getTabs() == null) return;

        for (WindowSchemaTab tab : schema.getTabs()) {
            if (tab.getFields() == null) continue;

            for (WindowSchemaField field : tab.getFields()) {
                if (field.getAdReferenceId() != null && field.getAdReferenceId() == REFERENCE_ACCOUNT) {
                    field.setReference(new WindowSchemaReference()
                            .type("account")
                            .endpoint("/v1.0/validcombinations"));
                }
            }
        }
    }

    private void resolveVisualReferences(WindowSchema schema) {
        if (schema.getTabs() == null) return;

        for (WindowSchemaTab tab : schema.getTabs()) {
            if (tab.getFields() == null) continue;

            for (WindowSchemaField field : tab.getFields()) {
                String type = Integer.valueOf(org.openXpertya.util.DisplayType.Binary).equals(field.getAdReferenceId())
                        ? "binary" : ReferenceMetadataResolver.resolveVisualType(field.getAdReferenceId());
                if (type != null) {
                    field.reference(new WindowSchemaReference().type(type));
                }
            }
        }
    }

}
