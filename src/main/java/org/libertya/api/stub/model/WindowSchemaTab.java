package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.libertya.api.stub.model.WindowSchemaField;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * WindowSchemaTab
 */
@Validated



public class WindowSchemaTab   {
  @JsonProperty("ad_tab_id")
  private Integer adTabId = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("description")
  private String description = null;

  @JsonProperty("seqno")
  private Integer seqno = null;

  @JsonProperty("tablevel")
  private Integer tablevel = null;

  @JsonProperty("parent_ad_tab_id")
  private Integer parentAdTabId = null;

  @JsonProperty("link_columnname")
  private String linkColumnname = null;

  @JsonProperty("ad_table_id")
  private Integer adTableId = null;

  @JsonProperty("tablename")
  private String tablename = null;

  @JsonProperty("data_endpoint")
  private String dataEndpoint = null;

  @JsonProperty("data_endpoint_error")
  private String dataEndpointError = null;

  @JsonProperty("pk_columns")
  @Valid
  private List<String> pkColumns = null;

  @JsonProperty("whereclause")
  private String whereclause = null;

  @JsonProperty("orderbyclause")
  private String orderbyclause = null;

  @JsonProperty("isreadonly")
  private Boolean isreadonly = null;

  @JsonProperty("isinsertrecord")
  private Boolean isinsertrecord = null;

  @JsonProperty("create_endpoint")
  private String createEndpoint = null;

  @JsonProperty("crud_endpoints")
  @Valid
  private Map<String, String> crudEndpoints = null;

  @JsonProperty("fields")
  @Valid
  private List<WindowSchemaField> fields = null;

  public WindowSchemaTab adTabId(Integer adTabId) {
    this.adTabId = adTabId;
    return this;
  }

  /**
   * Get adTabId
   * @return adTabId
   **/
  @Schema(description = "")
  
    public Integer getAdTabId() {
    return adTabId;
  }

  public void setAdTabId(Integer adTabId) {
    this.adTabId = adTabId;
  }

  public WindowSchemaTab name(String name) {
    this.name = name;
    return this;
  }

  /**
   * Get name
   * @return name
   **/
  @Schema(description = "")
  
    public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public WindowSchemaTab description(String description) {
    this.description = description;
    return this;
  }

  /**
   * Get description
   * @return description
   **/
  @Schema(description = "")
  
    public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public WindowSchemaTab seqno(Integer seqno) {
    this.seqno = seqno;
    return this;
  }

  /**
   * Get seqno
   * @return seqno
   **/
  @Schema(description = "")
  
    public Integer getSeqno() {
    return seqno;
  }

  public void setSeqno(Integer seqno) {
    this.seqno = seqno;
  }

  public WindowSchemaTab tablevel(Integer tablevel) {
    this.tablevel = tablevel;
    return this;
  }

  /**
   * Get tablevel
   * @return tablevel
   **/
  @Schema(description = "")
  
    public Integer getTablevel() {
    return tablevel;
  }

  public void setTablevel(Integer tablevel) {
    this.tablevel = tablevel;
  }

  public WindowSchemaTab parentAdTabId(Integer parentAdTabId) {
    this.parentAdTabId = parentAdTabId;
    return this;
  }

  /**
   * Get parentAdTabId
   * @return parentAdTabId
   **/
  @Schema(description = "")
  
    public Integer getParentAdTabId() {
    return parentAdTabId;
  }

  public void setParentAdTabId(Integer parentAdTabId) {
    this.parentAdTabId = parentAdTabId;
  }

  public WindowSchemaTab linkColumnname(String linkColumnname) {
    this.linkColumnname = linkColumnname;
    return this;
  }

  /**
   * Get linkColumnname
   * @return linkColumnname
   **/
  @Schema(description = "")
  
    public String getLinkColumnname() {
    return linkColumnname;
  }

  public void setLinkColumnname(String linkColumnname) {
    this.linkColumnname = linkColumnname;
  }

  public WindowSchemaTab adTableId(Integer adTableId) {
    this.adTableId = adTableId;
    return this;
  }

  /**
   * Get adTableId
   * @return adTableId
   **/
  @Schema(description = "")
  
    public Integer getAdTableId() {
    return adTableId;
  }

  public void setAdTableId(Integer adTableId) {
    this.adTableId = adTableId;
  }

  public WindowSchemaTab tablename(String tablename) {
    this.tablename = tablename;
    return this;
  }

  /**
   * Get tablename
   * @return tablename
   **/
  @Schema(description = "")
  
    public String getTablename() {
    return tablename;
  }

  public void setTablename(String tablename) {
    this.tablename = tablename;
  }

  public WindowSchemaTab dataEndpoint(String dataEndpoint) {
    this.dataEndpoint = dataEndpoint;
    return this;
  }

  /**
   * Get dataEndpoint
   * @return dataEndpoint
   **/
  @Schema(description = "")
  
    public String getDataEndpoint() {
    return dataEndpoint;
  }

  public void setDataEndpoint(String dataEndpoint) {
    this.dataEndpoint = dataEndpoint;
  }

  public WindowSchemaTab dataEndpointError(String dataEndpointError) {
    this.dataEndpointError = dataEndpointError;
    return this;
  }

  /**
   * Motivo por el cual no está disponible el acceso REST a la pestaña
   * @return dataEndpointError
   **/
  @Schema(description = "Motivo por el cual no está disponible el acceso REST a la pestaña")
  
    public String getDataEndpointError() {
    return dataEndpointError;
  }

  public void setDataEndpointError(String dataEndpointError) {
    this.dataEndpointError = dataEndpointError;
  }

  public WindowSchemaTab pkColumns(List<String> pkColumns) {
    this.pkColumns = pkColumns;
    return this;
  }

  public WindowSchemaTab addPkColumnsItem(String pkColumnsItem) {
    if (this.pkColumns == null) {
      this.pkColumns = new ArrayList<>();
    }
    this.pkColumns.add(pkColumnsItem);
    return this;
  }

  /**
   * Columnas que conforman la clave primaria de la entidad, en el orden requerido por el endpoint REST
   * @return pkColumns
   **/
  @Schema(description = "Columnas que conforman la clave primaria de la entidad, en el orden requerido por el endpoint REST")
  
    public List<String> getPkColumns() {
    return pkColumns;
  }

  public void setPkColumns(List<String> pkColumns) {
    this.pkColumns = pkColumns;
  }

  public WindowSchemaTab whereclause(String whereclause) {
    this.whereclause = whereclause;
    return this;
  }

  /**
   * Get whereclause
   * @return whereclause
   **/
  @Schema(description = "")
  
    public String getWhereclause() {
    return whereclause;
  }

  public void setWhereclause(String whereclause) {
    this.whereclause = whereclause;
  }

  public WindowSchemaTab orderbyclause(String orderbyclause) {
    this.orderbyclause = orderbyclause;
    return this;
  }

  /**
   * Get orderbyclause
   * @return orderbyclause
   **/
  @Schema(description = "")
  
    public String getOrderbyclause() {
    return orderbyclause;
  }

  public void setOrderbyclause(String orderbyclause) {
    this.orderbyclause = orderbyclause;
  }

  public WindowSchemaTab isreadonly(Boolean isreadonly) {
    this.isreadonly = isreadonly;
    return this;
  }

  /**
   * Get isreadonly
   * @return isreadonly
   **/
  @Schema(description = "")
  
    public Boolean isIsreadonly() {
    return isreadonly;
  }

  public void setIsreadonly(Boolean isreadonly) {
    this.isreadonly = isreadonly;
  }

  public WindowSchemaTab isinsertrecord(Boolean isinsertrecord) {
    this.isinsertrecord = isinsertrecord;
    return this;
  }

  /**
   * Indica si la pestaña permite insertar nuevos registros
   * @return isinsertrecord
   **/
  @Schema(description = "Indica si la pestaña permite insertar nuevos registros")
  
    public Boolean isIsinsertrecord() {
    return isinsertrecord;
  }

  public void setIsinsertrecord(Boolean isinsertrecord) {
    this.isinsertrecord = isinsertrecord;
  }

  public WindowSchemaTab createEndpoint(String createEndpoint) {
    this.createEndpoint = createEndpoint;
    return this;
  }

  /**
   * Endpoint REST alternativo utilizado para crear nuevos registros
   * @return createEndpoint
   **/
  @Schema(description = "Endpoint REST alternativo utilizado para crear nuevos registros")
  
    public String getCreateEndpoint() {
    return createEndpoint;
  }

  public void setCreateEndpoint(String createEndpoint) {
    this.createEndpoint = createEndpoint;
  }

  public WindowSchemaTab crudEndpoints(Map<String, String> crudEndpoints) {
    this.crudEndpoints = crudEndpoints;
    return this;
  }

  public WindowSchemaTab putCrudEndpointsItem(String key, String crudEndpointsItem) {
    if (this.crudEndpoints == null) {
      this.crudEndpoints = new HashMap<>();
    }
    this.crudEndpoints.put(key, crudEndpointsItem);
    return this;
  }

  /**
   * Endpoints disponibles por operación (GET, POST, PUT, DELETE). La ausencia de una operación indica que no se anuncia como disponible.
   * @return crudEndpoints
   **/
  @Schema(description = "Endpoints disponibles por operación (GET, POST, PUT, DELETE). La ausencia de una operación indica que no se anuncia como disponible.")
  
    public Map<String, String> getCrudEndpoints() {
    return crudEndpoints;
  }

  public void setCrudEndpoints(Map<String, String> crudEndpoints) {
    this.crudEndpoints = crudEndpoints;
  }

  public WindowSchemaTab fields(List<WindowSchemaField> fields) {
    this.fields = fields;
    return this;
  }

  public WindowSchemaTab addFieldsItem(WindowSchemaField fieldsItem) {
    if (this.fields == null) {
      this.fields = new ArrayList<>();
    }
    this.fields.add(fieldsItem);
    return this;
  }

  /**
   * Get fields
   * @return fields
   **/
  @Schema(description = "")
      @Valid
    public List<WindowSchemaField> getFields() {
    return fields;
  }

  public void setFields(List<WindowSchemaField> fields) {
    this.fields = fields;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    WindowSchemaTab windowSchemaTab = (WindowSchemaTab) o;
    return Objects.equals(this.adTabId, windowSchemaTab.adTabId) &&
        Objects.equals(this.name, windowSchemaTab.name) &&
        Objects.equals(this.description, windowSchemaTab.description) &&
        Objects.equals(this.seqno, windowSchemaTab.seqno) &&
        Objects.equals(this.tablevel, windowSchemaTab.tablevel) &&
        Objects.equals(this.parentAdTabId, windowSchemaTab.parentAdTabId) &&
        Objects.equals(this.linkColumnname, windowSchemaTab.linkColumnname) &&
        Objects.equals(this.adTableId, windowSchemaTab.adTableId) &&
        Objects.equals(this.tablename, windowSchemaTab.tablename) &&
        Objects.equals(this.dataEndpoint, windowSchemaTab.dataEndpoint) &&
        Objects.equals(this.dataEndpointError, windowSchemaTab.dataEndpointError) &&
        Objects.equals(this.pkColumns, windowSchemaTab.pkColumns) &&
        Objects.equals(this.whereclause, windowSchemaTab.whereclause) &&
        Objects.equals(this.orderbyclause, windowSchemaTab.orderbyclause) &&
        Objects.equals(this.isreadonly, windowSchemaTab.isreadonly) &&
        Objects.equals(this.isinsertrecord, windowSchemaTab.isinsertrecord) &&
        Objects.equals(this.createEndpoint, windowSchemaTab.createEndpoint) &&
        Objects.equals(this.crudEndpoints, windowSchemaTab.crudEndpoints) &&
        Objects.equals(this.fields, windowSchemaTab.fields);
  }

  @Override
  public int hashCode() {
    return Objects.hash(adTabId, name, description, seqno, tablevel, parentAdTabId, linkColumnname, adTableId, tablename, dataEndpoint, dataEndpointError, pkColumns, whereclause, orderbyclause, isreadonly, isinsertrecord, createEndpoint, crudEndpoints, fields);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class WindowSchemaTab {\n");
    
    sb.append("    adTabId: ").append(toIndentedString(adTabId)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    description: ").append(toIndentedString(description)).append("\n");
    sb.append("    seqno: ").append(toIndentedString(seqno)).append("\n");
    sb.append("    tablevel: ").append(toIndentedString(tablevel)).append("\n");
    sb.append("    parentAdTabId: ").append(toIndentedString(parentAdTabId)).append("\n");
    sb.append("    linkColumnname: ").append(toIndentedString(linkColumnname)).append("\n");
    sb.append("    adTableId: ").append(toIndentedString(adTableId)).append("\n");
    sb.append("    tablename: ").append(toIndentedString(tablename)).append("\n");
    sb.append("    dataEndpoint: ").append(toIndentedString(dataEndpoint)).append("\n");
    sb.append("    dataEndpointError: ").append(toIndentedString(dataEndpointError)).append("\n");
    sb.append("    pkColumns: ").append(toIndentedString(pkColumns)).append("\n");
    sb.append("    whereclause: ").append(toIndentedString(whereclause)).append("\n");
    sb.append("    orderbyclause: ").append(toIndentedString(orderbyclause)).append("\n");
    sb.append("    isreadonly: ").append(toIndentedString(isreadonly)).append("\n");
    sb.append("    isinsertrecord: ").append(toIndentedString(isinsertrecord)).append("\n");
    sb.append("    createEndpoint: ").append(toIndentedString(createEndpoint)).append("\n");
    sb.append("    crudEndpoints: ").append(toIndentedString(crudEndpoints)).append("\n");
    sb.append("    fields: ").append(toIndentedString(fields)).append("\n");
    sb.append("}");
    return sb.toString();
  }

  /**
   * Convert the given object to string with each line indented by 4 spaces
   * (except the first line).
   */
  private String toIndentedString(java.lang.Object o) {
    if (o == null) {
      return "null";
    }
    return o.toString().replace("\n", "\n    ");
  }
}
