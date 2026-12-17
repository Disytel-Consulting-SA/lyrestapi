package org.libertya.api.repository;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.libertya.api.common.QueryParams;
import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;

import org.libertya.api.security.ClientOrgAuth;
import org.libertya.api.security.RecordAccessFilter;
import org.libertya.api.security.SafeQueryFilter;
import org.libertya.api.stub.model.Propertiesmap;
import org.libertya.api.util.SchemaUtils;
import org.openXpertya.model.MOrg;
import org.openXpertya.model.MRole;
import org.openXpertya.model.M_Column;
import org.openXpertya.model.M_Table;
import org.openXpertya.model.PO;
import org.openXpertya.model.POInfo;
import org.openXpertya.process.DocAction;
import org.openXpertya.process.DocumentEngine;
import org.openXpertya.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;

public abstract class AbstractRepository {

    private static final Logger log = LoggerFactory.getLogger(AbstractRepository.class);

    @Autowired
    protected SchemaUtils schemaUtils;

    /** Reutiliza la metadata confidencial durante el request, sin cache global. */
    private Set<Integer> sensitiveColumns(M_Table table) {
        int tableId = table.getAD_Table_ID();
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        if (request == null)
            return schemaUtils.getSensitiveColumnIds(tableId);
        String key = AbstractRepository.class.getName() + ".sensitiveColumns." + tableId;
        @SuppressWarnings("unchecked")
        Set<Integer> columns = (Set<Integer>) request.getAttribute(key, RequestAttributes.SCOPE_REQUEST);
        if (columns == null) {
            columns = schemaUtils.getSensitiveColumnIds(tableId);
            request.setAttribute(key, columns, RequestAttributes.SCOPE_REQUEST);
        }
        return columns;
    }

    /** Nombre de la tabla asociada a esta entidad  (a definir en el constructor de las subclases) */
    protected String tableName = null;

    /** Instanciacion de entidades (a definir en el constructor de las subclases) */
    protected SpawnModelInstanceInterface iface;

    /** Columnas que conforman la clave principal. (a definir en el constructor de las subclases)
     *  Si no se modifica se supone que la PK esta conformada por una unica columna NOMBRETABLA_ID */
    protected String[] pkColumns = null;

    /** Numero maximo por defecto de entidades a retornar */
    public static final Integer DEFAULT_LIMIT = 100;

    /** Nombre de la propiedad para valores referenciados */
    public static final String REFERENCED_VALUES_PROPERTY = "referencedvalues";

    /** Nombre de la propiedad para valores adicionales */
    public static final String ADDITIONAL_VALUES_PROPERTY = "additionalvalues";

    /** Marcador reservado para valores confidenciales presentes. */
    public static final String CONFIDENTIAL_VALUE = "[LYRESTAPI_CONFIDENTIAL_VALUE]";

    /** Nombre externo preferido para matchear una propiedad del modelo contra una columna. */
    protected String getFieldColumnName(Field field) {
        JsonProperty jsonProperty = field.getAnnotation(JsonProperty.class);
        if (jsonProperty != null && jsonProperty.value() != null && jsonProperty.value().length() > 0)
            return jsonProperty.value();
        return field.getName();
    }

    protected String getColumnIdentity(M_Column column) {
        return column.getColumnName().toLowerCase();
    }

    public String getTableName() {
        return tableName;
    }

    public String[] getPkColumns() {
        return pkColumns;
    }

    @Value("${restapi.libertya.app.sqlDetailsOnError}")
    private String sqlDetailsOnError;

    /**
     * Recupera un objeto persistente a partir de su ID
     * @param tableName nombre de la tabla
     * @param id identificador/es de la entidad
     * @param trxName nombre de la transaccion
     * @return una entidad que extiende de PO
     */
    public PO getPO(UserInfo info, String tableName, int[] id, String trxName) throws AuthException {
        PO aPO;
        M_Table table = M_Table.get(getCtx(info), tableName);
        /*
         * Para una PK compuesta siempre recuperamos mediante cláusula SQL.
         * Para una PK simple normalmente puede utilizarse getPO(id). Sin embargo,
         * ID=0 puede representar un registro persistido válido en tablas de sistema
         * (por ejemplo AD_Org_ID=0).
         */
        if (pkColumns != null) {
            aPO = table.getPO(getPOWhereClause(id), trxName);
        } else if (id[0] == 0) {
            aPO = table.getPO(tableName + "_ID=0", trxName);
        } else {
            aPO = table.getPO(id[0], trxName);
        }
        return ClientOrgAuth.validate(info, aPO);
    }

    /** Recupera un PO cuya PK compuesta puede contener valores de distintos tipos. */
    public PO getPO(UserInfo info, String tableName, Object[] id, String trxName) throws AuthException {
        M_Table table = M_Table.get(getCtx(info), tableName);
        PO aPO = table.getPO(getPOWhereClause(id), trxName);
        return ClientOrgAuth.validate(info, aPO);
    }

    /**
     * Recupera un PO mediante columnas clave explicitas, sin modificar el estado del repositorio.
     * Los nombres de columna deben provenir de la metadata de la tabla.
     */
    protected PO getPO(UserInfo info, String tableName, String[] keyColumns, Object[] id, String trxName) throws AuthException {
        String whereClause = getParameterizedKeyWhereClause(keyColumns, id);
        M_Table table = M_Table.get(getCtx(info), tableName);
        return ClientOrgAuth.validate(info, table.getPO(whereClause, id, trxName));
    }

    /** Construye la condicion parametrizada para una identidad simple o compuesta. */
    protected String getParameterizedKeyWhereClause(String[] keyColumns, Object[] id) {
        if (keyColumns == null || keyColumns.length == 0 || id == null || id.length != keyColumns.length)
            throw new IllegalArgumentException("La cantidad de valores debe coincidir con la cantidad de columnas de la PK");

        StringJoiner where = new StringJoiner(" AND ");
        Set<String> columns = new HashSet<>();
        for (int i = 0; i < keyColumns.length; i++) {
            String column = keyColumns[i];
            if (column == null || !column.matches("[A-Za-z_][A-Za-z0-9_]*") || !columns.add(column.toLowerCase(Locale.ROOT)))
                throw new IllegalArgumentException("Columna clave invalida o duplicada: " + column);
            if (id[i] == null)
                throw new IllegalArgumentException("El valor de la columna clave " + column + " no puede ser nulo");
            where.add(column + "=?");
        }
        return where.toString();
    }

    /** Arma el string conteniendo el whereClause para casos de PK con multi-columnas
     * @param id valores de las columnas identificadoras
     */
    protected String getPOWhereClause(int[] id) {
        if (pkColumns==null)
            return ""+id[0];
        StringBuilder retValue = new StringBuilder();
        int i=0;
        for (String column : pkColumns) {
            retValue.append(column)
                    .append("=")
                    .append(id[i++])
                    .append(" AND ");
        }
        retValue.append("1=1");
        return retValue.toString();
    }


    /** Arma el whereClause para una PK compuesta por valores de distintos tipos. */
    protected String getPOWhereClause(Object[] id) {
        if (pkColumns == null)
            throw new IllegalStateException("La recuperacion mediante Object[] requiere una PK compuesta");
        if (id == null || id.length != pkColumns.length)
            throw new IllegalArgumentException("La cantidad de valores debe coincidir con la cantidad de columnas de la PK");

        StringBuilder retValue = new StringBuilder();
        for (int i = 0; i < pkColumns.length; i++) {
            if (i > 0)
                retValue.append(" AND ");
            retValue.append(pkColumns[i]);
            if (id[i] == null)
                retValue.append(" IS NULL");
            else
                retValue.append("=").append(toSqlLiteral(id[i]));
        }
        return retValue.toString();
    }

    /** Convierte un valor de PK en un literal SQL, escapando los valores de texto. */
    protected String toSqlLiteral(Object value) {
        if (value instanceof Number)
            return value.toString();
        if (value instanceof Boolean)
            return ((Boolean) value) ? "'Y'" : "'N'";
        return "'" + value.toString().replace("'", "''") + "'";
    }


    /**
     * Cierra la transaccion actual sin forzar commit de la actividad realizada bajo la Trx.
     * No fuerza el commit dado que podriamos estar llegando a este punto debido a un Error (x ej. LinkageError), los cuales no deben ser catcheados.
     * Al no ser catcheados, la trx no es rollbackeada y por consiguiente podria ocurrir que se realice incorrectamente el commit parcial de una operación.
     * Es por esto que toda operacion en LYWS debe finalizar con el commitTransaction() antes de retornar los datos.
     */
    protected void closeTransaction(String trxName) {
        Trx.getTrx(trxName).close(false);
    }

    /**
     * Commit de la transaccion actual
     */
    protected void commitTransaction(String trxName) {
        Trx.getTrx(trxName).commit();
    }

    /**
     * Rollbck de la transaccion actual
     */
    protected void rollbackTransaction(String trxName) {
        Trx.getTrx(trxName).rollback();
    }

    protected Properties getCtx(UserInfo info)
    {
        // Prioriza el uso del ctx del request por encima del general
        if (info!=null)
            return info.getCtx();
        return Env.getCtx();
    }

    /**
     * Asigna un valor al objeto destino
     * @param target objeto al cual asignarle el valor
     * @param property la propiedad del objeto a setear
     * @param aColumn columna que contiene el valor a asignar
     * @param value valor a asignar
     */
    protected void setValueToObject(UserInfo info, Object target, Field property, M_Column aColumn, Object value) throws ModelException {
        try {
            // Workaround para DisplayType.  Table (18) lo considera de uso con enteros (withoutQuotes = true), pero esto afecta a AD_Language por ejemplo (el cual es un string).
            if (value == null)
                property.set(target, null);
            // El tipo Java real del modelo tiene prioridad sobre el metadato. Algunas
            // columnas (p. ej. AD_Language) usan referencia Table, que DisplayType
            // informa como Integer aunque su valor y la propiedad sean String.
            else if (String.class == property.getType())
                property.set(target, String.valueOf(value));
            else if (Integer.class == DisplayType.getClass(aColumn.getAD_Reference_ID(), false)) {
                property.set(target, value);
                if (useReferencedValues(info))
                    setReferencedValue(target, value, aColumn);
            }
            else if (String.class == DisplayType.getClass(aColumn.getAD_Reference_ID(), false)) {
                // Workaround de resolucion de tipos debido al código en DisplayType de CORE
                try {
                    property.set(target, value);
                } catch (Exception e) {
                    property.set(target, String.valueOf(value));
                }
            }
            else if (BigDecimal.class == DisplayType.getClass(aColumn.getAD_Reference_ID(), false))
                property.set(target, value);
            else if (Timestamp.class == DisplayType.getClass(aColumn.getAD_Reference_ID(), false))
                property.set(target, value.toString());
        } catch (Exception e) {
            throw new ModelException("Error al setear " + value + " a columna " + aColumn.getColumnName() + ". " + e.getMessage());
        }
    }

    /** Setea (si corresponde) el valor de las columna referencial aColumn a partir del valor val en la propiedad referencedvalues del objeto target */
    protected void setReferencedValue(Object target, Object val, M_Column aColumn) {
        List<Propertiesmap> referencedValues = getReferencedValues(val, aColumn);
        if (referencedValues.isEmpty())
            return;
        try {
            Field field = target.getClass().getDeclaredField(REFERENCED_VALUES_PROPERTY);
            field.setAccessible(true);
            for (Propertiesmap prop : referencedValues)
                addPropToProps((ArrayList<Propertiesmap>)field.get(target), field, target, prop.getKey(), prop.getValue());
        }
        catch (Exception e) {
            // Por el momento ignorar el error
        }
    }

    /**
     * Recupera los identificadores (sufijo __detail) y el value (sufijo __value) del registro al que apunta
     * el valor val de la columna referencial aColumn.
     * @return la lista de pares key/value, vacia si la columna no es referencial o no hay nada para informar
     */
    protected List<Propertiesmap> getReferencedValues(Object val, M_Column aColumn) {
        List<Propertiesmap> retValue = new ArrayList<>();
        if (!isTableReference(aColumn) || val==null)
            return retValue;
        try
        {
            // Recuperar nombre de tabla y columna referenciada
            ArrayList<String> reference = getReferencedColumnAndTableName(aColumn);
            String tableName = reference.get(0);
            String columnName = reference.get(1);
            // si se obtuvo una referencia válida, recuperar el dato
            if (columnName!=null && tableName!=null && columnName.length()>0 && tableName.length() > 0)
            {
                // Obtener las columnas identificadoras de la tabla destino
                StringBuffer identifierColumns = new StringBuffer("");
                M_Table referencedTable = M_Table.get(Env.getCtx(), tableName);
                if (referencedTable == null)
                    return retValue;
                Set<Integer> sensitive = sensitiveColumns(referencedTable);
                Set<String> sensitiveNames = new HashSet<>();
                for (M_Column column : referencedTable.getColumns(false))
                    if (sensitive.contains(column.getAD_Column_ID()))
                        sensitiveNames.add(column.getColumnName().toLowerCase(Locale.ROOT));
                for (String identifierColumn : M_Table.getIdentifierColumns(null, tableName)) {
                    if (sensitiveNames.contains(identifierColumn.toLowerCase(Locale.ROOT)))
                        continue;
                    identifierColumns.append(" COALESCE(").append(identifierColumn).append("::varchar, '') || '_' || ");
                }
                // Adicionalmente, existe en la tabla referenciada la columna value?
                int valueCol = sensitiveNames.contains("value") ? 0 : DB.getSQLValue(null, "SELECT count(1) " +
                        " FROM information_schema.columns " +
                        " WHERE table_name = '"+tableName.toLowerCase()+"'" +
                        " AND column_name = 'value'");
                // Si no hay identificadores, no hay columna Value, y no hay columnas adicionales a recuperar... entonces no hay nada mas que hacer
                if (identifierColumns.length()==0 && valueCol==0)
                    return retValue;
                // Si hay identificadores, borrar ultimo concatenador
                if (identifierColumns.length()>0)
                    identifierColumns.delete(identifierColumns.length()-11, identifierColumns.length()-1);

                // Obtener el dato referenciado y cargar los identificadoes en la map de detalles (y el value también si es que este existe)
                String sql = " SELECT null as dummyColumnForResultSet " +
                        (identifierColumns.length() > 0 ? ", COALESCE(" + identifierColumns.toString() + ") as detail " : "") +
                        (valueCol>0?", value ":"") +
                        " FROM " + tableName +
                        " WHERE " + columnName + " = ? ";
                try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
                    Object value;
                    Integer intValue;
                    String strValue = String.valueOf(val.toString());
                    try{
                        intValue = Integer.parseInt(strValue);
                        ps.setInt(1, intValue);
                    } catch(NumberFormatException cce){
                        value = strValue;
                        ps.setObject(1, value);
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        if(rs.next()) {
                            // Cargar la nomina de identificadores del registro referenciado
                            if (identifierColumns.length() > 0 && rs.getString("detail") != null)
                                retValue.add(newProp(aColumn.getColumnName().toLowerCase() + schemaUtils.getReferencedValuesDetailSuffix(), rs.getString("detail")));
                            // Cargar el value del registro referenciado
                            if (valueCol > 0 && rs.getString("value") != null)
                                retValue.add(newProp(aColumn.getColumnName().toLowerCase() + schemaUtils.getReferencedValuesValueSuffix(), rs.getString("value")));
                        }
                    }
                }
            }
        }
        catch (Exception e) {
            // Por el momento ignorar el error
        }
        return retValue;
    }

    /** Nuevo par key/value */
    protected Propertiesmap newProp(String name, String value) {
        Propertiesmap prop = new Propertiesmap();
        prop.setKey(name);
        prop.setValue(value);
        return prop;
    }

    /** Incorpora una nueva property a la lista de props */
    protected void addPropToProps(ArrayList<Propertiesmap> props, Field field, Object target, String name, String value) throws Exception {
        if (props==null)
            props = new ArrayList<>();
        Propertiesmap prop = new Propertiesmap();
        prop.setKey(name);
        prop.setValue(value);
        props.add(prop);
        field.set(target, props);
    }

    /**
     * Verifica si una columna dada referencia a
     * @param aColumn la columna a evaluar
     * @return verdadero si hay referencia hacia otra tabla o falso en caso contrario
     */
    protected boolean isTableReference(M_Column aColumn)
    {
        boolean isReference = false;
        if(DisplayType.isTableReference(aColumn.getAD_Reference_ID()))
            isReference = true;
        else if(!aColumn.isKey() && aColumn.getColumnName().toUpperCase().endsWith("_ID")){
            String tablename = aColumn.getColumnName().substring(0, aColumn.getColumnName().lastIndexOf("_"));
            String sql = "SELECT count(1) FROM ad_table WHERE upper(tablename) = upper(?)";
            isReference = DB.getSQLValue(null, sql, tablename) > 0;
        }
        return isReference;
    }

    /**
     * Dada una M_Columnm, retorna el nombre de la tabla y columna de tipo ID referenciada en dicha M_Column
     * @param aColumn columna que contiene la referencia
     * @return un ArrayList conteniendo:
     * 		1. Nombre de la tabla referenciada
     * 		2. Nombre de la columna de tipo ID referenciada
     */
    protected ArrayList<String> getReferencedColumnAndTableName(M_Column aColumn) throws Exception {
        String tableName = null;
        String columnName = null;
        // Si la columna termina en _ID la tabla referenciada se determina de manera directa
        if(aColumn.getColumnName().toUpperCase().endsWith("_ID"))
        {
            tableName = aColumn.getColumnName().substring(0, aColumn.getColumnName().lastIndexOf("_"));
            columnName = aColumn.getColumnName();
        }
        // Si la columna tiene tiene una referencia seteada, entonces buscar la definición allí
        if(aColumn.getAD_Reference_Value_ID() != 0)
        {
            // Recuperar nombre de tabla y columna que está referenciando la columna actual
            int tableID = 0, key = 0;
            tableID = schemaUtils.getTableIDFromReferenceID(aColumn.getAD_Reference_Value_ID());
            key = schemaUtils.getKeyFromReferenceID(aColumn.getAD_Reference_Value_ID());
            tableName = schemaUtils.getTableNameFromTableID(tableID);
            columnName = M_Column.getColumnName(Env.getCtx(), key);
        }
        ArrayList<String> retValue = new ArrayList<String>();
        retValue.add(tableName);
        retValue.add(columnName);
        return retValue;
    }

    /**
     * Recupera todas las entidades en bdd
     * @param tableName nombre de la tabla
     * @param iface que recuperar
     * @param <T> tipo del modelo
     * @return una lista con todas las entidades
     */
    protected <T> List<T> retrieveAllEntities(UserInfo info, String tableName, RetrieveEntityInterface iface, QueryParams params) throws ModelException, AuthException {
        return retrieveAllEntities(info, tableName, null, iface, params);
    }

    /**
     * Variante con las columnas clave explicitas, para cuando no son las de pkColumns ni NOMBRETABLA_ID
     * (endpoint generico, que no asigna pkColumns y opera tambien sobre vistas).
     * @param keyColumns columnas clave a recuperar, o null para usar las de la entidad
     */
    protected <T> List<T> retrieveAllEntities(UserInfo info, String tableName, String[] keyColumns, RetrieveEntityInterface iface, QueryParams params) throws ModelException, AuthException {
        return retrieveAllEntities(info, tableName, keyColumns, iface, params, false);
    }

    /** Permite ordenar por identidad completa sin alterar los listados históricos. */
    protected <T> List<T> retrieveAllEntities(UserInfo info, String tableName, String[] keyColumns, RetrieveEntityInterface iface, QueryParams params, boolean stableOrder) throws ModelException, AuthException {
        List<T> retVal = new ArrayList<>();
        if (params == null)
            params = new QueryParams();
        if (params.getLimit() != null && params.getLimit() <= 0)
            throw new ModelException("limit debe ser mayor o igual a 1 si se especifica");
        if (params.getPage() != null && params.getPage() <= 0)
            throw new ModelException("page debe ser mayor o igual a 1 si se especifica");

        SafeQueryFilter.Compiled filter = compileHttpFilter(info, tableName, params.getFilter());
        String sort = validateHttpSort(info, tableName, params.getSort());
        int limit = params.getLimit() != null ? params.getLimit() : DEFAULT_LIMIT;
        int page = params.getPage() != null ? params.getPage() : 1;
        long offset = (long) limit * (page - 1L);
        String[] keys = keyColumns != null ? keyColumns : pkColumns == null
                ? new String[]{tableName + "_ID"} : pkColumns;

        if (stableOrder)
            sort = appendIdentityOrder(info, tableName, sort, keys);

        String sql = "SELECT " + String.join(",", keys) + " FROM " + tableName
                + " WHERE (" + filter.sql + ") AND (" + filterByRole(info, tableName) + ")"
                + sort + " LIMIT ? OFFSET ?";
        // Recuperar primero las claves y cerrar JDBC antes de instanciar entidades.
        // iface.perform puede ejecutar consultas adicionales.
        List<Object[]> rows = new ArrayList<>();
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            int p = filter.bind(ps, 1);
            ps.setInt(p++, limit);
            ps.setLong(p, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Object[] rowKeys = new Object[keys.length];
                    for (int i = 0; i < keys.length; i++)
                        rowKeys[i] = rs.getObject(i + 1);
                    rows.add(rowKeys);
                }
            }
        } catch (SQLException e) {
            throw filterQueryError("Error al recuperar registros de " + tableName, e);
        }
        for (Object[] rowKeys : rows)
            retVal.add((T) iface.perform(rowKeys));
        return retVal;
    }

    /** Recupera la cantidad total de entidades que respetan el filtro indicado. */
    public int countAll(UserInfo info, QueryParams params) throws ModelException, AuthException {
        return countAll(info, tableName, params);
    }

    /** Cuenta con exactamente el mismo filtro parametrizado que el listado. */
    protected int countAll(UserInfo info, String tableName, QueryParams params) throws ModelException, AuthException {
        SafeQueryFilter.Compiled filter = compileHttpFilter(info, tableName,
                params == null ? null : params.getFilter());
        String sql = "SELECT COUNT(1) FROM " + tableName
                + " WHERE (" + filter.sql + ") AND (" + filterByRole(info, tableName) + ")";
        try (PreparedStatement ps = DB.prepareStatement(sql, null)) {
            filter.bind(ps, 1);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw filterQueryError("Error al contar registros de " + tableName, e);
        }
    }

    /**
     * Error SQL de un listado o conteo con filtro HTTP. La causa completa va al log. Al consumidor solo se le dice si
     * fue un valor u operador que no corresponde al tipo de la columna (p. ej. {@code updated > 'no-es-fecha'}),
     * sin el texto de PostgreSQL, que puede mostrar detalles internos.
     */
    private ModelException filterQueryError(String message, SQLException e) {
        String state = e.getSQLState();
        log.warn("{} (SQLState {}): {}", message, state, e.getMessage());
        if (state != null && state.startsWith("22"))   // data_exception: el valor no se puede leer con ese tipo
            return new ModelException(message + ": un valor del filtro no corresponde al tipo de la columna");
        if ("42883".equals(state))                      // undefined_function: p. ej. LIKE sobre una fecha
            return new ModelException(message + ": un operador del filtro no se aplica al tipo de la columna");
        return new ModelException(message);
    }

    /**
     * Columnas que el filtro HTTP admite aunque la tabla no las tenga, resueltas con SQL fijo del repositorio
     * (ver {@link SafeQueryFilter.DerivedColumn}), por nombre en minusculas. Por defecto, ninguna.
     */
    protected Map<String, SafeQueryFilter.DerivedColumn> derivedFilterColumns() {
        return Collections.emptyMap();
    }

    private Map<String, String> queryColumns(UserInfo info, String tableName, boolean excludeSensitive) throws ModelException {
        M_Table table = M_Table.get(getCtx(info), tableName);
        if (table == null)
            throw new ModelException("Tabla no disponible: " + tableName);
        Set<Integer> sensitive = excludeSensitive ? sensitiveColumns(table) : Collections.emptySet();
        Map<String, String> columns = new HashMap<>();
        for (M_Column column : table.getColumns(false)) {
            if (sensitive.contains(column.getAD_Column_ID()))
                continue;
            String name = column.getColumnName();
            if (name.matches("[A-Za-z_][A-Za-z0-9_]*"))
                columns.put(name.toLowerCase(Locale.ROOT), name);
        }
        return columns;
    }

    private SafeQueryFilter.Compiled compileHttpFilter(UserInfo info, String tableName, String filter)
            throws ModelException {
        return SafeQueryFilter.compile(filter, queryColumns(info, tableName, true), derivedFilterColumns());
    }

    /** Completa un ORDER BY previamente validado con las columnas clave faltantes. */
    private String appendIdentityOrder(UserInfo info, String tableName, String sort, String[] keys) throws ModelException {
        Set<String> ordered = new HashSet<>();
        if (!sort.isEmpty()) {
            for (String item : sort.substring(" ORDER BY ".length()).split(","))
                ordered.add(item.trim().split("\\s+")[0].toLowerCase(Locale.ROOT));
        }
        Map<String, String> columns = queryColumns(info, tableName, false);
        StringBuilder result = new StringBuilder(sort);
        for (String key : keys) {
            String canonical = columns.get(key.toLowerCase(Locale.ROOT));
            if (canonical == null)
                throw new ModelException("Columna clave no permitida para ordenamiento");
            if (ordered.add(canonical.toLowerCase(Locale.ROOT)))
                result.append(result.length() == 0 ? " ORDER BY " : ", ").append(canonical).append(" ASC");
        }
        return result.toString();
    }

    private String validateHttpSort(UserInfo info, String tableName, String sort) throws ModelException {
        if (sort == null || sort.trim().isEmpty())
            return "";
        Map<String, String> columns = queryColumns(info, tableName, true);
        List<String> parts = new ArrayList<>();
        for (String item : sort.split(",")) {
            String[] tokens = item.trim().split("\\s+");
            if (tokens.length < 1 || tokens.length > 2)
                throw new ModelException("Orden no admitido");
            String column = columns.get(tokens[0].toLowerCase(Locale.ROOT));
            if (column == null || (tokens.length == 2
                    && !tokens[1].equalsIgnoreCase("ASC")
                    && !tokens[1].equalsIgnoreCase("DESC")))
                throw new ModelException("Columna u orden no permitido");
            parts.add(column + (tokens.length == 2 ? " " + tokens[1].toUpperCase(Locale.ROOT) : ""));
        }
        return " ORDER BY " + String.join(", ", parts);
    }

    /**
     * Restricciones de lectura del rol para listados y conteos.
     * Se aplican antes de LIMIT/OFFSET para evitar filtrar despues de paginar.
     */
    protected String filterByRole(UserInfo info, String targetTable) throws AuthException {
        if (info == null)
            throw new AuthException("Contexto de autenticacion no disponible");
        if (!info.hasRole())
            return filterByClient(info); // Compatibilidad con tokens historicos sin rol.

        MRole role = MRole.get(info.getCtx(), info.getRoleID(), info.getUserID(), false);
        M_Table table = M_Table.get(getCtx(info), targetTable);
        if (role == null || table == null || !role.isTableAccess(table.getAD_Table_ID(), true))
            throw new AuthException("Acceso de lectura no autorizado a la tabla");

        StringBuilder where = new StringBuilder("(").append(filterByClient(info)).append(")");
        where.append(" AND (").append(role.getClientWhere(false)).append(")");
        String orgWhere = role.getOrgWhere(false);
        if (orgWhere != null && !orgWhere.trim().isEmpty())
            where.append(" AND (").append(orgWhere).append(")");
        where.append(" AND ").append(RecordAccessFilter.where(role, table, targetTable));
        return where.toString();
    }

    /** Genera un filtro si es que la busqueda no contiene uno especifico */
    protected String filterByClient(UserInfo info) {
        if (info.getClientID()==0)
            return " 1=1 ";
        return " AD_Client_ID IN (0, " + info.getClientID() + ")";
    }

    /**
     * Recupera los valores de las PK sin convertirlos a texto, preservando el tipo informado por JDBC para cada columna.
     */
    protected List<Object[]> getAllKeys(String tableName, String whereClause, String trxName) throws ModelException {
        return getAllKeys(tableName, null, whereClause, trxName);
    }

    /**
     * Variante con las columnas clave explicitas.
     * @param explicitKeyColumns columnas clave a recuperar, o null para usar pkColumns o NOMBRETABLA_ID
     */
    protected List<Object[]> getAllKeys(String tableName, String[] explicitKeyColumns, String whereClause, String trxName) throws ModelException {
        List<Object[]> keys = new ArrayList<>();
        String[] keyColumns = explicitKeyColumns != null ? explicitKeyColumns
                : pkColumns == null ? new String[]{tableName + "_ID"} : pkColumns;
        StringBuilder sql = new StringBuilder("SELECT ").append(String.join(",", keyColumns))
                .append(" FROM ").append(tableName);
        if (whereClause != null && whereClause.length() > 0)
            sql.append(" WHERE ").append(whereClause);

        try (PreparedStatement pstmt = DB.prepareStatement(sql.toString(), trxName);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                Object[] rowKeys = new Object[keyColumns.length];
                for (int i = 0; i < keyColumns.length; i++)
                    rowKeys[i] = rs.getObject(i + 1);
                keys.add(rowKeys);
            }
        } catch (SQLException e) {
            throw new ModelException("Error al recuperar las claves de " + tableName + ". " + e.getMessage());
        }
        return keys;
    }

    /** Recupera todos los IDs que respetan el criterio especificado */
    public String[] getAllIDs(String tableName, String WhereClause, String trxName) {
        List<String> list = new ArrayList();
        StringBuilder sql = new StringBuilder("SELECT ");
        if (pkColumns==null)
            sql.append(tableName).append("_ID::varchar");
        else
            sql.append(getSelectKeyColumns());
        sql.append(" FROM ").append(tableName);
        if (WhereClause != null && WhereClause.length() > 0) {
            sql.append(" WHERE ").append(WhereClause);
        }
        try {
            PreparedStatement pstmt = DB.prepareStatement(sql.toString(), trxName);
            ResultSet rs = pstmt.executeQuery();
            while(true) {
                if (!rs.next()) {
                    rs.close();
                    pstmt.close();
                    break;
                }
                list.add(rs.getString(1));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
        String[] retValue = new String[list.size()];
        for(int i = 0; i < retValue.length; ++i) {
            retValue[i] = list.get(i);
        }
        return retValue;
    }

    /** Nombres de las columnas que conforman la PK */
    protected String getSelectKeyColumns() {
        StringBuffer retValue = new StringBuffer();
        for (String column : pkColumns) {
            retValue.append(column).append("||','||");
        }
        return retValue.substring(0,retValue.length()-7);
    }

    /** Retorna el ID de un PO dado.
     *  Si la PK es formada por varios campos, devuelve cada uno de estos separado por un guion,
     *  en el orden definido en las subclases, segun lo especificado en pkColumns */
    public String getID(PO aPO) {
        if (pkColumns==null)
            return ""+aPO.getID();
        StringBuffer retValue = new StringBuffer();
        for (String pkColumn : pkColumns) {
            retValue.append(aPO.get_Value(pkColumn)).append("-");
        }
        return retValue.toString().substring(0, retValue.toString().length()-1);
    }

    /** Recupera la identidad del PO conservando los nombres y tipos de sus columnas clave. */
    protected Map<String, Object> getRecordIdentity(PO aPO, String[] keyColumns) {
        if (aPO == null || keyColumns == null || keyColumns.length == 0)
            throw new IllegalArgumentException("Se requiere un PO y sus columnas clave");

        Map<String, Object> identity = new LinkedHashMap<>();
        Set<String> columns = new HashSet<>();
        for (String column : keyColumns) {
            if (column == null || !column.matches("[A-Za-z_][A-Za-z0-9_]*") || !columns.add(column.toLowerCase(Locale.ROOT)))
                throw new IllegalArgumentException("Columna clave invalida o duplicada: " + column);
            Object value = aPO.get_Value(column);
            if (value == null)
                throw new IllegalArgumentException("El valor de la columna clave " + column + " no puede ser nulo");
            identity.put(column, value);
        }
        return identity;
    }

    protected String formatClause(String str) {
        return str.replace("\"", "").replace("--", "").replace(";", "");
    }

    /**
     * Recupera y retorna un objeto perteneciente al modelo autogenerado a partir de la informacion en bdd
     * @param id identificador/es del PO
     * @param tableName nombre de la tabla
     * @param target objeto destino
     * @param filterFields campos a considerar unicamente
     * @param <T> tipo del modelo
     * @return un optional con el objeto eventualmente cargado
     */
    protected <T> Optional<T> loadEntityFromPO(UserInfo info, Object[] id, String tableName, String trxName, String filterFields, SpawnModelInstanceInterface target) throws ModelException, AuthException {
        Set<String> includeFields = getFilterFields(filterFields);
        // Recuperar el PO asociado en BDD
        PO aPO;
        if (pkColumns == null) {
            if (id == null || id.length != 1 || !(id[0] instanceof Number))
                throw new IllegalArgumentException("La PK simple requiere un unico valor numerico");
            aPO = getPO(info, tableName, new int[]{((Number) id[0]).intValue()}, trxName);
        } else {
            aPO = getPO(info, tableName, id, trxName);
        }
        if (aPO == null) {
            return Optional.empty();
        }

        /*
         * getID()==0 normalmente identifica un PO no persistido.
         * Sin embargo, una PK simple con valor 0 puede ser un registro persistido válido (por ejemplo AD_Org_ID=0).
         * Si precisamente solicitamos ID=0, no debemos descartarlo solamente porque PO.getID() también sea 0.
         */
        if (pkColumns == null && aPO.getID() == 0 &&
                (id == null || id.length != 1 || !(id[0] instanceof Number) || ((Number) id[0]).intValue() != 0)) {
            return Optional.empty();
        }
        // Instanciar objeto del modelo segun corresponda
        Object object = target.perform();
        Field[] fields = object.getClass().getDeclaredFields();

        SchemaUtils.ColumnResolver columnResolver = schemaUtils.getColumnResolver(aPO.get_TableName(), getCtx(info));
        Set<Integer> sensitive = sensitiveColumns(M_Table.get(getCtx(info), tableName));
        Set<String> assignedColumns = new HashSet<>();
        // Iterar por los campos del objeto, asignando los valores en cada matcheo
        for (Field field : fields) {
            String columnName = getFieldColumnName(field);
            String fieldName = schemaUtils.normalize(columnName);
            M_Column candidate = columnResolver.resolve(columnName);
            if (candidate != null && sensitive.contains(candidate.getAD_Column_ID())) {
                if (String.class == field.getType()) {
                    if (includeFields == null || includeFields.contains(fieldName)) {
                        field.setAccessible(true);
                        setValueToObject(info, object, field, candidate, confidentialMarker(aPO.get_Value(candidate.getColumnName())));
                    }
                    assignedColumns.add(getColumnIdentity(candidate));
                }
                continue;
            }
            M_Column assignedColumn = loadValueToEntity(info, aPO, columnResolver, columnName, fieldName, field, object, includeFields);
            if (assignedColumn != null)
                assignedColumns.add(getColumnIdentity(assignedColumn));
        }
        // Queda informacion por asignar por fuera de la estructura pre-establecida del objeto?
        try {
            if (includeFields==null || includeFields.contains(ADDITIONAL_VALUES_PROPERTY)) {
                Field field = object.getClass().getDeclaredField(ADDITIONAL_VALUES_PROPERTY);
                field.setAccessible(true);
                ArrayList<Propertiesmap> props = new ArrayList<>();
                M_Column[] columns = M_Table.get(getCtx(info), tableName).getColumns(false);
                for (M_Column column : columns) {
                    if (shouldSkipColumn(column))
                        continue;
                    String colName = column.getColumnName();
                    Object value = aPO.get_Value(colName);
                    if (sensitive.contains(column.getAD_Column_ID()))
                        value = confidentialMarker(value);
                    // Ya fue asignado previamente en las propiedades predefinidas? Omitir
                    if (assignedColumns.contains(getColumnIdentity(column)) || value == null)
                        continue;
                    addPropToProps(props, field, object, columnResolver.getApiName(column), value.toString());
                    // Las referencias fuera del schema tambien se informan en referencedvalues, igual que las
                    // predefinidas. Si se indicaron fields, solo las pedidas por nombre: cada una cuesta consultas
                    // extra por registro, y una tabla puede tener muchas columnas fuera del schema.
                    if (useReferencedValues(info) && value instanceof Integer &&
                            Integer.class == DisplayType.getClass(column.getAD_Reference_ID(), false) &&
                            (includeFields == null || includeFields.contains(schemaUtils.normalize(colName))))
                        setReferencedValue(object, value, column);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return (Optional<T>)Optional.of(object);
    }

    /** Mantiene compatibilidad con las PK compuestas exclusivamente por enteros. */
    protected <T> Optional<T> loadEntityFromPO(UserInfo info, int[] id, String tableName, String trxName, String filterFields, SpawnModelInstanceInterface target) throws ModelException, AuthException {
        Integer[] objectId = new Integer[id.length];
        for (int i = 0; i < id.length; i++)
            objectId[i] = id[i];
        return loadEntityFromPO(info, objectId, tableName, trxName, filterFields, target);
    }

    /**
     * Recupera un registro como un map columna -> valor, sin un DTO del modelo autogenerado (endpoint generico).
     * Mismas reglas que loadEntityFromPO: ClientOrgAuth, ID=0 valido si se lo pidio explicitamente, y se omiten
     * las columnas Binary/Image. Las claves son el nombre de columna en minuscula; los valores null se omiten,
     * igual que en los DTO; las fechas se informan como el toString() del Timestamp, igual que en los DTO.
     * @param keyColumn columna clave simple de la tabla (no siempre es NOMBRETABLA_ID, p. ej. en las vistas)
     * @param id valor de la clave
     * @param filterFields campos a considerar unicamente, o null para todos
     * @return un optional con el registro, vacio si no existe
     */
    protected Optional<Map<String, Object>> loadRecordFromPO(UserInfo info, String tableName, String keyColumn, int id, String trxName, String filterFields) throws ModelException, AuthException {
        return loadRecordFromPO(info, tableName, keyColumn, id, trxName, filterFields, false);
    }

    protected Optional<Map<String, Object>> loadRecordFromPO(UserInfo info, String tableName, String keyColumn, int id, String trxName, String filterFields, boolean includeBinarySizes) throws ModelException, AuthException {
        M_Table table = M_Table.get(getCtx(info), tableName);
        // getPO(int) interpreta ID=0 como registro nuevo, aunque puede ser un registro valido de sistema (ver getPO),
        // y PO.load(int) asume que la clave es NOMBRETABLA_ID, lo cual no se cumple en las vistas (RV_BPartner usa
        // C_BPartner_ID). En esos casos se recupera mediante clausula SQL, que determina la clave desde POInfo.
        boolean byID = id != 0 && keyColumn.equalsIgnoreCase(tableName + "_ID");
        PO aPO = ClientOrgAuth.validate(info, byID ? table.getPO(id, trxName) : table.getPO(keyColumn + "=" + id, trxName));
        if (aPO == null || (aPO.getID() == 0 && id != 0))
            return Optional.empty();

        return Optional.of(toGenericRecord(info, table, aPO, filterFields, includeBinarySizes));
    }

    /** Recupera un registro mediante una identidad explicita simple o compuesta. */
    protected Optional<Map<String, Object>> loadRecordFromPO(UserInfo info, String tableName, String[] keyColumns, Object[] id, String trxName, String filterFields) throws ModelException, AuthException {
        return loadRecordFromPO(info, tableName, keyColumns, id, trxName, filterFields, false);
    }

    protected Optional<Map<String, Object>> loadRecordFromPO(UserInfo info, String tableName, String[] keyColumns, Object[] id, String trxName, String filterFields, boolean includeBinarySizes) throws ModelException, AuthException {
        PO aPO = getPO(info, tableName, keyColumns, id, trxName);
        if (aPO == null)
            return Optional.empty();
        M_Table table = M_Table.get(getCtx(info), tableName);
        Set<Integer> sensitive = sensitiveColumns(table);
        Set<String> sensitiveNames = new HashSet<>();
        for (M_Column column : table.getColumns(false))
            if (sensitive.contains(column.getAD_Column_ID()))
                sensitiveNames.add(column.getColumnName().toLowerCase(Locale.ROOT));
        Map<String, Object> record = toGenericRecord(info, table, aPO, filterFields, includeBinarySizes);
        // La identidad prevalece sobre la proyeccion, pero no sobre la confidencialidad.
        for (Map.Entry<String, Object> key : getRecordIdentity(aPO, keyColumns).entrySet())
            if (!sensitiveNames.contains(key.getKey().toLowerCase(Locale.ROOT)))
                record.put(key.getKey().toLowerCase(Locale.ROOT), key.getValue());
        return Optional.of(record);
    }

    /** Transforma un PO recuperado en un registro generico, independientemente de su clave. */
    private Map<String, Object> toGenericRecord(UserInfo info, M_Table table, PO aPO, String filterFields, boolean includeBinarySizes) throws ModelException, AuthException {
        Set<String> includeFields = getFilterFields(filterFields);
        Set<Integer> sensitive = sensitiveColumns(table);
        Map<String, Object> record = new LinkedHashMap<>();
        List<Propertiesmap> referencedValues = new ArrayList<>();
        boolean includeReferencedValues = useReferencedValues(info) &&
                (includeFields == null || includeFields.contains(REFERENCED_VALUES_PROPERTY));
        for (M_Column column : table.getColumns(false)) {
            String columnName = column.getColumnName();
            if (includeFields != null && !includeFields.contains(schemaUtils.normalize(columnName)))
                continue;
            if (shouldSkipColumn(column)) {
                if (includeBinarySizes && column.getAD_Reference_ID() == DisplayType.Binary
                        && column.isActive() && !column.isVirtualColumn()
                        && !"AD_Attachment".equalsIgnoreCase(table.getTableName())
                        && !sensitive.contains(column.getAD_Column_ID())) {
                    Object binary = aPO.get_Value(columnName);
                    if (binary instanceof byte[])
                        record.put(getColumnIdentity(column), ((byte[]) binary).length);
                }
                continue;
            }
            Object value = aPO.get_Value(columnName);
            if (sensitive.contains(column.getAD_Column_ID()))
                value = confidentialMarker(value);
            if (value == null || value instanceof byte[])
                continue;
            record.put(getColumnIdentity(column), value instanceof Timestamp ? value.toString() : value);
            if (includeReferencedValues && value instanceof Integer &&
                    Integer.class == DisplayType.getClass(column.getAD_Reference_ID(), false))
                referencedValues.addAll(getReferencedValues(value, column));
        }
        if (!referencedValues.isEmpty())
            record.put(REFERENCED_VALUES_PROPERTY, referencedValues);
        return record;
    }

    /** Informa exclusivamente la presencia de un valor, sin revelar su contenido ni longitud. */
    private String confidentialMarker(Object value) {
        return value == null || value.toString().isEmpty() ? null : CONFIDENTIAL_VALUE;
    }

    /** Nomina de columnas que no deben incluirse en el entity a ser cargado a partir de un PO */
    protected boolean shouldSkipColumn(M_Column column) {
        return (column.getAD_Reference_ID() == DisplayType.Binary || column.getAD_Reference_ID() == DisplayType.Image);
    }

    /** Realiza el volcado de value para la propiedad fieldName en el PO aPO correspondiente, basandose en el resolver de columnas */
    protected M_Column loadValueToEntity(UserInfo info, PO aPO, SchemaUtils.ColumnResolver columnResolver, String columnName, String fieldName, Field field, Object object, Set<String> includeFields) throws ModelException {
        M_Column aColumn = columnResolver.resolve(columnName);
        if (aColumn != null && (includeFields == null || includeFields.contains(fieldName))) {
            field.setAccessible(true);
            setValueToObject(info, object, field, aColumn, aPO.get_Value(aColumn.getColumnName()));
        }
        return aColumn;
    }

    /**
     * Convierte el string separado por comas en un set de strings normalizado
     * @param criteria por ejemplo name,value
     * @return un set por ejemplo [name, value]
     */
    protected Set<String> getFilterFields(String criteria) {
        if (criteria == null)
            return null;
        String[] elements = criteria.replace("\"", "").replace(" ", "").split(",");
        for (int i = 0; i < elements.length; i++) {
            elements[i]=schemaUtils.normalize(elements[i]);
        }
        return new HashSet<>(Arrays.asList(elements));
    }

    /** Carga de valores por defecto */
    protected void loadPOInitialValues(UserInfo info, PO aPO, boolean inserting) {
        int userID = DB.getSQLValue(null, String.format("SELECT ad_user_id FROM ad_user where name = '%s'", info.getUserName()));
        // Inserting?
        if (inserting) {
            aPO.set_ValueNoCheck("AD_Client_ID", info.getClientID());
            aPO.set_ValueNoCheck("AD_Org_ID", info.getOrgID());
            aPO.set_ValueNoCheck("CreatedBy", userID);
        }
        // Updating siempre modifica el dato
        aPO.set_ValueNoCheck("UpdatedBy", userID);
    }

    /**
     * Setea el valor por defecto cargado en metadatos para la columna dada.
     * 		Unicamente para tipos de dato Entero y BigDecimal, si éstos NO contienen valores de tipo @expresion@
     * @param aColumn columna a setear valor
     * @param po objeto a asignar valor para la columna dada
     * @throws ModelException en caso de error
     */
    protected void setDefaultValue(M_Column aColumn, PO po) throws ModelException {
        Class<?> clazz = DisplayType.getClass(aColumn.getAD_Reference_ID(), false);
        String columnName = aColumn.getColumnName();
        String defaultValue = aColumn.getDefaultValue();
        // Un ID negativo es un placeholder de lookup, no una clave foranea persistible.
        if (DisplayType.isTableReference(aColumn.getAD_Reference_ID()) &&
                defaultValue != null && defaultValue.trim().matches("-\\d+")) {
            return;
        }
        try {
            // Solo para tipo Entero
            if (Integer.class == clazz &&
                    (po.get_Value(columnName) == null || "0".equals(po.get_ValueAsString(columnName))) &&
                    (aColumn.getDefaultValue() != null && aColumn.getDefaultValue().length() > 0 && !aColumn.getDefaultValue().trim().startsWith("@")))
                setValue(po, aColumn, getDefaultValue(aColumn), true);

            // Solo para tipo BigDecimal
            if (BigDecimal.class == clazz &&
                    (po.get_Value(columnName) == null || BigDecimal.ZERO.compareTo(new BigDecimal(po.get_ValueAsString(columnName))) == 0) &&
                    (aColumn.getDefaultValue() != null && aColumn.getDefaultValue().length() > 0 && !aColumn.getDefaultValue().trim().startsWith("@")))
                setValue(po, aColumn, getDefaultValue(aColumn), true);
        } catch (Exception e) {
            throw new ModelException("No es posible setear valor por defecto" + aColumn.getDefaultValue() + " en columna " + aColumn.getColumnName() + " de entidad " + po.get_TableName() + "(" + e.getMessage() + ")");
        }
    }

    /**  */
    String getDefaultValue(M_Column aColumn) {
        if (aColumn.getDefaultValue()==null || aColumn.getDefaultValue().equalsIgnoreCase("null"))
            return null;
        return aColumn.getDefaultValue();
    }

    /** Usar valores por defecto? */
    protected boolean useDefaults(UserInfo info) {
        try {
            return "Y".equalsIgnoreCase((String)info.getCtx().get("#USE_DEFAULTS"));
        } catch (Exception e) {
            return false;
        }
    }

    /** Usar valores referenciaos? */
    protected boolean useReferencedValues(UserInfo info) {
        try {
            return "Y".equalsIgnoreCase((String)info.getCtx().get("#USE_REFERENCED_VALUES"));
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Carga en un PO la informacion del objeto recibida
     * @param aPO el PO a cargar
     * @param source el objeto con las propiedades a volcar
     */
    protected void loadPOFromEntity(UserInfo info, PO aPO, Object source, boolean ignoreNulls, boolean inserting) throws ModelException {
        // Endpoint generico: el body es un map columna -> valor en lugar de un DTO del modelo autogenerado
        if (source instanceof Map) {
            loadPOFromMap(info, aPO, (Map<?, ?>) source, ignoreNulls, inserting);
            return;
        }
        // Instanciar objeto del modelo segun corresponda
        Field[] fields = source.getClass().getDeclaredFields();

        SchemaUtils.ColumnResolver columnResolver = schemaUtils.getColumnResolver(aPO.get_TableName(), getCtx(info));
        // Iterar por los campos matcheando segun el nombre de la propiedad.
        // NOTA: Swagger openapi respeta camelCase mientras que las columnas en BDD no siempre y ademas utiliza underscores
        for (Field field : fields) {
            Object value = null;
            try {
                field.setAccessible(true);
                value = field.get(source);
                if (value == null && ignoreNulls)
                    continue;
            } catch (Exception e) {
                e.printStackTrace();
            }
            String columnName = getFieldColumnName(field);

            // Informacion adicional contenida en la propiedad additionalvalues (informacion dinamica)
            if (ADDITIONAL_VALUES_PROPERTY.equalsIgnoreCase(field.getName()) && value!=null) {
                for (Propertiesmap map : (List<Propertiesmap>)value) {
                    loadValueToPO(info, aPO, columnResolver, map.getKey(), map.getValue(), inserting);
                }
                continue;
            }

            // Volcar value de la property al PO (informacion pre-establecida)
            loadValueToPO(info, aPO, columnResolver, columnName, value, field.getType(), inserting);
        }
    }

    /**
     * Carga en un PO la informacion recibida como un map columna -> valor (endpoint generico).
     * A diferencia de additionalvalues, que ignora lo que no resuelve, las claves son estrictas: sin un DTO no hay
     * nada que detecte un error de tipeo, y omitir la clave dejaria el registro incompleto sin error alguno.
     * La columna clave y referencedvalues se ignoran, para poder reenviar lo recibido en un GET.
     * @param source el map con los valores a volcar, indexado por nombre de columna (exacto o normalizado)
     */
    protected void loadPOFromMap(UserInfo info, PO aPO, Map<?, ?> source, boolean ignoreNulls, boolean inserting) throws ModelException {
        loadPOFromMap(info, aPO, source, ignoreNulls, inserting, Collections.emptySet());
    }

    /** Permite cargar claves asignadas por el cliente exclusivamente durante el alta explicita. */
    private void loadPOFromMap(UserInfo info, PO aPO, Map<?, ?> source, boolean ignoreNulls, boolean inserting, Set<String> assignedKeys) throws ModelException {
        String tableName = aPO.get_TableName();
        SchemaUtils.ColumnResolver columnResolver = schemaUtils.getColumnResolver(tableName, getCtx(info));
        // Validar todas las claves antes de volcar valor alguno, para informar todos los errores juntos
        Map<String, M_Column> columnsByKey = new LinkedHashMap<>();
        Map<String, String> keysByColumn = new HashMap<>();
        List<String> unknownKeys = new ArrayList<>();
        List<String> invalidKeys = new ArrayList<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (REFERENCED_VALUES_PROPERTY.equalsIgnoreCase(key))
                continue;
            M_Column aColumn = columnResolver.resolve(key);
            if (aColumn == null) {
                unknownKeys.add(key);
                continue;
            }
            if (aColumn.isKey() && !assignedKeys.contains(aColumn.getColumnName().toLowerCase(Locale.ROOT)))
                continue;
            if (aColumn.isVirtualColumn())
                invalidKeys.add(key + " (columna virtual)");
            else if (entry.getValue() instanceof Map || entry.getValue() instanceof Collection)
                invalidKeys.add(key + " (se esperaba un valor simple)");
            else if (keysByColumn.containsKey(aColumn.getColumnName()))
                invalidKeys.add(key + " (repite la columna de " + keysByColumn.get(aColumn.getColumnName()) + ")");
            keysByColumn.put(aColumn.getColumnName(), key);
            columnsByKey.put(key, aColumn);
        }
        if (!unknownKeys.isEmpty())
            throw new ModelException("Claves que no son columnas de " + tableName + ": " + String.join(", ", unknownKeys));
        if (!invalidKeys.isEmpty())
            throw new ModelException("Claves que no se pueden escribir en " + tableName + ": " + String.join(", ", invalidKeys));

        POInfo poInfo = POInfo.getPOInfo(getCtx(info), aPO.get_Table_ID());
        for (Map.Entry<String, M_Column> entry : columnsByKey.entrySet()) {
            Object value = source.get(entry.getKey());
            if (value == null && ignoreNulls)
                continue;
            M_Column aColumn = entry.getValue();
            // El tipo Java real del modelo tiene prioridad sobre el metadato (ver setValueToObject)
            int index = poInfo == null ? -1 : poInfo.getColumnIndex(aColumn.getColumnName());
            Class<?> columnClass = index < 0 ? null : poInfo.getColumnClass(index);
            if (Boolean.class == columnClass)
                value = toBoolean(aColumn, value);
            loadValueToPO(info, aPO, columnResolver, aColumn.getColumnName(), value, String.class == columnClass ? String.class : null, inserting);
        }

        // Paridad con los DTO, que recorren todas sus propiedades al insertar: aplicar los valores por defecto
        // tambien a las columnas que no vinieron en el body
        if (inserting && useDefaults(info)) {
            for (M_Column aColumn : M_Table.get(getCtx(info), tableName).getColumns(false)) {
                if (!aColumn.isKey() && !aColumn.isVirtualColumn() && !keysByColumn.containsKey(aColumn.getColumnName()))
                    setDefaultValue(aColumn, aPO);
            }
        }
    }

    /** Convierte a Boolean el valor de una columna Si/No. Acepta true/false y tambien Y/N. */
    protected Object toBoolean(M_Column aColumn, Object value) throws ModelException {
        if (value == null || value instanceof Boolean || schemaUtils.getNullValue().equals(value))
            return value;
        String str = value.toString().trim();
        if ("true".equalsIgnoreCase(str) || "Y".equalsIgnoreCase(str))
            return Boolean.TRUE;
        if ("false".equalsIgnoreCase(str) || "N".equalsIgnoreCase(str))
            return Boolean.FALSE;
        throw new ModelException("Valor " + value + " invalido para la columna " + aColumn.getColumnName() + ": se esperaba true o false");
    }

    /** Realiza el volcado de value para la propiedad fieldName en el PO aPO correspondiente, basandose en el resolver de columnas */
    protected void loadValueToPO(UserInfo info, PO aPO, SchemaUtils.ColumnResolver columnResolver, String fieldName, Object value, boolean inserting ) throws ModelException {
        loadValueToPO(info, aPO, columnResolver, fieldName, value, null, inserting);
    }

    /** Variante que utiliza el tipo declarado por el modelo para resolver metadatos ambiguos. */
    protected void loadValueToPO(UserInfo info, PO aPO, SchemaUtils.ColumnResolver columnResolver, String fieldName, Object value, Class<?> fieldType, boolean inserting ) throws ModelException {
        M_Column aColumn = columnResolver.resolve(fieldName);
        if (aColumn != null && !aColumn.isVirtualColumn()) {
            if (inserting && useDefaults(info)) {
                setDefaultValue(aColumn, aPO);
            }
            // El valor podría haber sido definido previamente al especificar los defaults
            if (aPO.get_Value(aColumn.getColumnName()) == null || value != null) {
                setValue(aPO, aColumn, value, fieldType, inserting);
            }
        }
    }

    /**
     * Setea el valor en PO dependiendo su tipo
     *
     * @param po      el PO a asignar el valor
     * @param aColumn columna a asignar
     * @param value   valor a asignar
     */
    protected boolean setValue(PO po, M_Column aColumn, Object value, boolean inserting) throws ModelException {
        return setValue(po, aColumn, value, null, inserting);
    }

    /** Setea el valor considerando también el tipo declarado por el modelo de entrada. */
    protected boolean setValue(PO po, M_Column aColumn, Object value, Class<?> fieldType, boolean inserting) throws ModelException {
        // El marcador de lectura nunca debe persistirse como valor confidencial.
        if (CONFIDENTIAL_VALUE.equals(value) &&
                sensitiveColumns(M_Table.get(Env.getCtx(), po.get_TableName())).contains(aColumn.getAD_Column_ID())) {
            if (inserting)
                throw new ModelException("No se admite el marcador de valor confidencial durante el alta: " + aColumn.getColumnName());
            return true;
        }
        try {
            boolean nullValue = null == value || schemaUtils.getNullValue().equals(value);
            Object convertedValue = nullValue ? null : convertValue(aColumn, value, fieldType);
            // Se esta insertando o se solicitó omitir el modelo?
            if (inserting || schemaUtils.shouldForceValues()) {
                return po.get_ColumnIndex(aColumn.getColumnName()) >= 0 &&
                        po.set_ValueNoCheck(aColumn.getColumnName(), convertedValue);
            }
            // Validar contra el modelo la actualizacion en cuestion
            checkAlwaysUpdatable(po, aColumn);
            boolean ok = po.get_ColumnIndex(aColumn.getColumnName()) >= 0 &&
                    po.set_ValueNoCheck(aColumn.getColumnName(), convertedValue);
            if (!ok) throw new Exception("Imposible actualizar.");
            return true;
        } catch (Exception e) {
            throw new ModelException("Error al setear valor " + (value == null ? "null" : value) + " en columna " + aColumn.getColumnName() + " de entidad " + po.get_TableName() + ". " + e);
        }
    }

    /** Convierte el valor al tipo persistente, priorizando el contrato del modelo. */
    protected Object convertValue(M_Column aColumn, Object value, Class<?> fieldType) {
        Class<?> displayClass = DisplayType.getClass(aColumn.getAD_Reference_ID(), false);

        // Date / DateTime / Time se persisten en CORE como Timestamp,
        // aunque el modelo OpenAPI los represente como String.
        if (Timestamp.class == displayClass) {
            String timestampValue = value.toString().trim().replace('T', ' ');

            // Date: yyyy-MM-dd
            if (timestampValue.matches("\\d{4}-\\d{2}-\\d{2}"))
                timestampValue += " 00:00:00";

                // DateTime: yyyy-MM-dd HH:mm
            else if (timestampValue.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"))
                timestampValue += ":00";

                // Time: HH:mm
            else if (timestampValue.matches("\\d{2}:\\d{2}"))
                timestampValue = "1970-01-01 " + timestampValue + ":00";

            return Timestamp.valueOf(timestampValue);
        }

        if (String.class == fieldType)
            return String.valueOf(value);
        if (String.class == displayClass)
            return value;
        if (Integer.class == displayClass)
            return Integer.parseInt(value.toString());
        if (BigDecimal.class == displayClass)
            return new BigDecimal(value.toString());

        return value;
    }

    /**
     * Logica de validación por "siempre actualizable" para columnas incluidas en tablas con lógica de documentos
     * @param po el objeto a intentar modificar
     * @param aColumn columna a intentar setear un nuevo valor.
     * @throws ModelException en caso de que el po se encuentra procesado y la columna no tiene setead isAlwaysUpdateable en true
     *
     * La logica NO generará excepciones si el documento puede ser actualizable, debido a alguna de las siguientes razones:
     * 		1) No existe el dato processed de po, con lo cual el valor isAlwaysUpdateable ya no es necesario
     * 		2) El dato processed de po se encuentra en false, con lo cual estamos en un escenario similar a 1
     * 		3) El dato processed de po se encuentra en true, pero la columna está configurada como isAlwaysUpdateable
     *
     */
    protected void checkAlwaysUpdatable(PO po, M_Column aColumn) throws ModelException {
        // Intentar recuperar el campo Processed
        Object oo = po.get_Value("Processed");
        // Si no hay campo processed, entonces solo hay que evaluar la logica de isUpdateable
        if (oo == null)
            return;
        // Determinar si el registro está procesado o no (similar al codigo generado en las clases X_
        boolean isProcessed = (oo instanceof Boolean) ? ((Boolean)oo).booleanValue() : "Y".equals(oo);
        // Si el registro no fue procesado, entonces no hay inconvenientes
        if (!isProcessed)
            return;
        // Si llegamos hasta aqui es debido a que solo se podrá actualizar si el campo isAlwaysUpdateable = Y
        if (!aColumn.isAlwaysUpdateable())
            throw new ModelException(" El documento se encuentra procesado, y la columna a setear no esta configurada como Siempre Actualizable.");
    }

    /**
     * Actualiza un PO en BDD
     * @param id id del registro a actualizar
     * @param tableName nombre de la tabla a actualizar
     * @param source objeto con la nueva informacion a actualizar
     * @throws ModelException si no es posible actualizar por logica de negocio
     * @throws NotFoundException si no existe el id especificado
     */
    protected void updateEntity(UserInfo info, int[] id, String tableName, Object source, boolean ignoreNulls) throws ModelException, NotFoundException, AuthException {
        updateEntity(info, id, tableName, source, ignoreNulls, null);
    }

    /** Variante para escrituras que participan de una Trx de CORE. */
    protected void updateEntity(UserInfo info, int[] id, String tableName, Object source,
            boolean ignoreNulls, String trxName) throws ModelException, NotFoundException, AuthException {
        // Recuperar el PO asociado en BDD
        PO aPO = getPO(info, tableName, id, trxName);
        if (aPO == null || aPO.getID() == 0) {
            throw new NotFoundException();
        }
        updateLoadedEntity(info, aPO, source, ignoreNulls);
    }

    /** Actualiza un PO recuperado mediante una identidad explicita, sin modificar su PK. */
    protected void updateEntity(UserInfo info, String tableName, String[] keyColumns, Object[] id, Map<?, ?> source, boolean ignoreNulls, String trxName) throws ModelException, NotFoundException, AuthException {
        PO aPO = getPO(info, tableName, keyColumns, id, trxName);
        if (aPO == null)
            throw new NotFoundException();
        validateExplicitWriteIdentity(aPO, keyColumns);
        SchemaUtils.ColumnResolver resolver = schemaUtils.getColumnResolver(tableName, getCtx(info));
        for (Object key : source.keySet()) {
            M_Column column = resolver.resolve(String.valueOf(key));
            if (column != null && Arrays.stream(keyColumns).anyMatch(k -> k.equalsIgnoreCase(column.getColumnName())))
                throw new ModelException("No se puede modificar la columna clave " + column.getColumnName());
        }
        updateLoadedEntity(info, aPO, source, ignoreNulls);
    }

    /** Evita operaciones que CORE podria interpretar como altas o eliminaciones sin efecto. */
    private void validateExplicitWriteIdentity(PO aPO, String[] keyColumns) throws ModelException {
        Map<String, Object> identity = getRecordIdentity(aPO, keyColumns);
        Object first = identity.values().iterator().next();
        if (first instanceof Number && new BigDecimal(first.toString()).signum() == 0)
            throw new ModelException("No se admite escritura con el primer componente de la clave igual a cero");
    }

    private void updateLoadedEntity(UserInfo info, PO aPO, Object source, boolean ignoreNulls) throws ModelException, AuthException {
        if (source instanceof Map)
            ClientOrgAuth.validateWrite(info, aPO, true);
        loadPOInitialValues(info, aPO, false);
        loadPOFromEntity(info, aPO, source, ignoreNulls, false);
        if (source instanceof Map)
            ClientOrgAuth.validateWrite(info, aPO, false);
        if (!aPO.save())
            throw new ModelException(parseErrorMsg(CLogger.retrieveErrorAsString()));
    }

    /**
     * Inserta un PO pasando por el modelo
     * @param tableName nombre de la tabla
     * @param source fuente de los datos a usar
     * @throws ModelException en caso de presentarse errores de modelo
     * @throws AuthException en caso de problemas de autorizacion
     * @return un String conteniendo el ID del objeto persistido
     */
    protected String insertEntity(UserInfo info, String tableName, Object source, String trxName) throws ModelException, AuthException {
        return getID(insertLoadedEntity(info, tableName, source, trxName, null, false));
    }

    /** Inserta un registro y retorna su identidad estructurada. */
    protected Map<String, Object> insertEntity(UserInfo info, String tableName, String[] keyColumns, boolean generatedKey, Map<?, ?> source, String trxName) throws ModelException, AuthException {
        if (keyColumns == null || keyColumns.length == 0 || (generatedKey && keyColumns.length != 1))
            throw new IllegalArgumentException("Definicion de clave invalida");
        return getRecordIdentity(insertLoadedEntity(info, tableName, source, trxName, keyColumns, generatedKey), keyColumns);
    }

    private PO insertLoadedEntity(UserInfo info, String tableName, Object source, String trxName, String[] keyColumns, boolean generatedKey) throws ModelException, AuthException {
        M_Table table = M_Table.get(getCtx(info), tableName);
        PO aPO = table == null ? null : table.getPO(0, trxName);
        if (aPO == null) {
            throw new ModelException("No se pudo crear un registro nuevo para " + tableName);
        }
        loadPOInitialValues(info, aPO, true);
        if (keyColumns != null && !generatedKey) {
            Set<String> assignedKeys = new HashSet<>();
            for (String column : keyColumns)
                assignedKeys.add(column.toLowerCase(Locale.ROOT));
            loadPOFromMap(info, aPO, (Map<?, ?>) source, false, true, assignedKeys);
            getRecordIdentity(aPO, keyColumns);
        } else {
            loadPOFromEntity(info, aPO, source, false, true);
        }
        if (source instanceof Map)
            ClientOrgAuth.validateWrite(info, aPO, false);
        // Se especificó una organizacion adecuada perteneciente a la compañía?
        if (aPO.getAD_Org_ID() > 0 && (MOrg.get(info.getCtx(), aPO.getAD_Org_ID()).getID()==0 || MOrg.get(info.getCtx(), aPO.getAD_Org_ID()).getAD_Client_ID()!= aPO.getAD_Client_ID())) {
            throw new ModelException("Organizacion " + aPO.getAD_Org_ID() + " inexistente para compañía " + info.getClientID());
        }
        if (!aPO.save())
            throw new ModelException(parseErrorMsg(CLogger.retrieveErrorAsString()));
        return aPO;
    }

    /**
     * Elimina una entrada
     * @param tableName nombre de la tabla en donde reside la entidad a eliminar
     * @param id de la entidad a eliminar
     * @throws ModelException si no es posible eliminar el registro
     * @throws NotFoundException si el registro no existe
     */
    protected void deleteEntity(UserInfo info, String tableName,  int[] id) throws ModelException, NotFoundException, AuthException {
        deleteEntity(info, tableName, id, null);
    }

    /** Variante para escrituras que participan de una Trx de CORE. */
    protected void deleteEntity(UserInfo info, String tableName, int[] id, String trxName)
            throws ModelException, NotFoundException, AuthException {
        PO aPO = getPO(info, tableName, id, trxName);
        // getPO retorna null si se solicita ID=0 y no existe
        if (aPO == null || aPO.getID()<=0)
            throw new NotFoundException();
        if (this instanceof GenericRepository)
            ClientOrgAuth.validateWrite(info, aPO, true);
        if (!aPO.delete(false))
            throw new ModelException(parseErrorMsg(CLogger.retrieveErrorAsString()));
    }

    /** Elimina un PO recuperado mediante una identidad explicita simple o compuesta. */
    protected void deleteEntity(UserInfo info, String tableName, String[] keyColumns, Object[] id, String trxName) throws ModelException, NotFoundException, AuthException {
        PO aPO = getPO(info, tableName, keyColumns, id, trxName);
        if (aPO == null)
            throw new NotFoundException();
        validateExplicitWriteIdentity(aPO, keyColumns);
        ClientOrgAuth.validateWrite(info, aPO, true);
        if (!aPO.delete(false))
            throw new ModelException(parseErrorMsg(CLogger.retrieveErrorAsString()));
    }

    /**
     * Gestiona el mensaje de error segun configuracion de detalle
     */
    protected String parseErrorMsg(String errorMsg) {
        // No hay mensaje de error alguno?
        if (errorMsg == null || errorMsg.length()==0)
            return "Error: Imposible realizar la operacin solicitada.";

        // Retornar el mensaje completo si la configuracion asi lo especifica
        if ("Y".equalsIgnoreCase(sqlDetailsOnError))
            return errorMsg;

        // Si el mensaje de error no contiene detalles de bajo nivel, propagarlo directamente
        int sqlDetailPos = errorMsg.indexOf("org.postgresql.util.PSQLException:");
        if (sqlDetailPos < 0)
            return errorMsg;

        // Si el mensaja de error contiene detalles de bajo nivel, determinar si solo contiene la cadena "Error: : - "?
        String shortErrorMsg = errorMsg.substring(0, sqlDetailPos);
        if ("error".equalsIgnoreCase(shortErrorMsg.replace(":", "").replace("-", "").trim())) {
            return "Error: Imposible realizar la operacin solicitada.";
        }
        // Enviar el mensaje de error sin detalles de bajo nivel
        return shortErrorMsg;
    }


    /**
     * Realiza el procesamiento de un documento
     * @param tableName tabla donde reside el documento (C_Invoice, C_Order, etc.)
     * @param id identificador del documento a procesasr
     * @param action accion a aplicar al documento (CO, CL, VO, etc.)
     * @param trx nombre de la transaccion. Si no se recibe se genera y gestiona la trx internamente
     *                                      Si se recibe un valor la trx no es gestionada internamente
     * @throws ModelException si no es posible eliminar el registro
     * @throws NotFoundException si el registro no existe
     */
    protected String processEntity(UserInfo info, String tableName, int[] id, String action, String trx) throws ModelException, NotFoundException, AuthException {
        String trxName;
        boolean handleTrx;
        if (trx!=null) {
            trxName = trx;
            handleTrx = false;
        } else {
            trxName = Trx.createTrx(Trx.createTrxName()).getTrxName();
            handleTrx = true;
        }
        PO aPO = getPO(info, tableName, id, trxName);
        try {
            // getPO retorna null si se solicita ID=0 y no existe
            if (aPO == null || aPO.getID() <= 0) {
                throw new NotFoundException();
            }
            loadPOInitialValues(info, aPO, false);
            // Si el status ya coincide con el action, entonces no hay nada por hacer
            if (action.equalsIgnoreCase(((DocAction)aPO).getDocStatus())) {
                throw new ModelException(String.format("Imposible procesar.  La accion %s a aplicar ya coincide con el estado actual %s", action.toUpperCase(), ((DocAction)aPO).getDocStatus()));
            }
            if (!DocumentEngine.processAndSave((DocAction) aPO, action.toUpperCase(), true)) {
                String err = Msg.parseTranslation(getCtx(info), ((DocAction) aPO).getProcessMsg());
                throw new ModelException(!Util.isEmpty(err) ? err : "Error al procesar la entidad (no hay mas detalles disponibles)");
            }
            // Validar si pudo cambiarse la nuevo estado, dado que DocumentEngine.processIt no realiza dicha actividad
            if (!action.equalsIgnoreCase(((DocAction)aPO).getDocStatus())) {
                throw new ModelException(String.format("Imposible procesar.  La accion %s no puede aplicarse al estado actual %s", action.toUpperCase(), ((DocAction)aPO).getDocStatus()));
            }
            if (handleTrx) {
                commitTransaction(trxName);
            }
            return ((DocAction)aPO).getProcessMsg();
        } catch (Exception e) {
            if (handleTrx) {
                rollbackTransaction(trxName);
            }
            throw e;
        } finally {
            if (handleTrx) {
                closeTransaction(trxName);
            }
        }
    }

    /* =========================== Metodos publicos  =========================== */

    /** Insercion de una entidad */
    public String insert(UserInfo info, Object payload) throws ModelException, AuthException {
        return insertEntity(info, tableName, payload, null);
    }

    /** Insercion de una entidad usando una TRX */
    public String insert(UserInfo info, Object payload, String trxName) throws ModelException, AuthException {
        return insertEntity(info, tableName, payload, trxName);
    }

    /** Eliminacion de una entidad con PK identificada por multiples columnas */
    public void delete(UserInfo info, int[] id) throws ModelException, NotFoundException, AuthException {
        deleteEntity(info, tableName, id);
    }

    /** Eliminacion de una entidad con PK identificada por una unica columna */
    public void delete(UserInfo info, int id) throws ModelException, NotFoundException, AuthException {
        deleteEntity(info, tableName, new int[]{id});
    }

    /** Actualizacion de una entidad con PK identificada por multiples columnas */
    public void update(UserInfo info, int[] id, Object payload) throws ModelException, NotFoundException, AuthException {
        updateEntity(info, id, tableName, payload, true);
    }

    /** Actualizacion de una entidad con PK v por una unica columna */
    public void update(UserInfo info, int id, Object payload) throws ModelException, NotFoundException, AuthException {
        updateEntity(info, new int[]{id}, tableName, payload, true);
    }

    /** Recuperacion de una entidad con PK identificada por una unica columna, con filtro de campos */
    public <T> Optional<T> retrieve(UserInfo info, int id, String trxName, String fields) throws ModelException, AuthException {
        return loadEntityFromPO(info, new int[]{id}, tableName, trxName, fields, iface);
    }

    /** Recuperacion de una entidad con PK identificada por multiples columnas, con filtro de campos */
    public <T> Optional<T> retrieve(UserInfo info, int[] id, String trxName, String fields) throws ModelException, AuthException {
        return loadEntityFromPO(info, id, tableName, trxName, fields, iface);
    }

    /** Recuperacion de una entidad con PK compuesta por valores de distintos tipos, con filtro de campos */
    public <T> Optional<T> retrieve(UserInfo info, Object[] id, String trxName, String fields) throws ModelException, AuthException {
        return loadEntityFromPO(info, id, tableName, trxName, fields, iface);
    }

    /** Recuperacion de una entidad con PK identificada por una unica columna columna */
    public <T> Optional<T> retrieve(UserInfo info, int id, String trxName) throws ModelException, AuthException {
        return retrieve(info, id, trxName, null);
    }

    /** Recuperacion de una entidad con PK identificada por multiples columnas */
    public <T> Optional<T> retrieve(UserInfo info, int[] id, String trxName) throws ModelException, AuthException {
        return retrieve(info, id, trxName, null);
    }

    /** Recuperacion de una entidad con PK compuesta por valores de distintos tipos */
    public <T> Optional<T> retrieve(UserInfo info, Object[] id, String trxName) throws ModelException, AuthException {
        return retrieve(info, id, trxName, null);
    }

    /** Recuperacion de una entidad con PK identificada por una unica columna */
    public <T> Optional<T> retrieve(UserInfo info, int id) throws ModelException, AuthException {
        return retrieve(info, id, null, null);
    }

    /** Recuperacion de una entidad con PK identificada por multiples columnas */
    public <T> Optional<T> retrieve(UserInfo info, int[] id) throws ModelException, AuthException {
        return retrieve(info, id, null, null);
    }

    /** Recuperacion de una entidad con PK compuesta por valores de distintos tipos */
    public <T> Optional<T> retrieve(UserInfo info, Object[] id) throws ModelException, AuthException {
        return retrieve(info, id, null, null);
    }

    /** Recuperacion de varias entidades */
    public <T> List<T> retrieveAll(UserInfo info, QueryParams params) throws ModelException, AuthException {
        return retrieveAllEntities(info, tableName, id -> retrieve(info, id, null, params.getFields()), params);
    }

    /** Recuperacion de varias entidades bajo una trx */
    public <T> List<T> retrieveAll(UserInfo info, String trxName, QueryParams params) throws ModelException, AuthException {
        return retrieveAllEntities(info, tableName, id -> retrieve(info, id, trxName, params.getFields()), params);
    }

    /** Procesado de una entidad */
    public String process(UserInfo info, int id, String action) throws ModelException, NotFoundException, AuthException {
        return processEntity(info, tableName, new int[]{id}, action, null);
    }

    /** Procesado de una entidad bajo una TRX en particular */
    public String process(UserInfo info, int id, String action, String trxName) throws ModelException, NotFoundException, AuthException {
        return processEntity(info, tableName, new int[]{id}, action, trxName);
    }


}
