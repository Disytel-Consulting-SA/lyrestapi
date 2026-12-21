package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.libertya.api.stub.model.GenericRecord;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Estado actual del registro y cambio de campo que origina la ejecucion del callout. 
 */
@Schema(description = "Estado actual del registro y cambio de campo que origina la ejecucion del callout. ")
@Validated



public class WindowCalloutRequest   {
  @JsonProperty("ad_field_id")
  private Integer adFieldId = null;

  @JsonProperty("record_ids")
  @Valid
  private List<String> recordIds = null;

  @JsonProperty("ancestors")
  @Valid
  private Map<String, GenericRecord> ancestors = null;

  @JsonProperty("value")
  private Object value = null;

  @JsonProperty("values")
  @Valid
  private Map<String, Object> values = new HashMap<>();

  @JsonProperty("inserting")
  private Boolean inserting = false;

  public WindowCalloutRequest adFieldId(Integer adFieldId) {
    this.adFieldId = adFieldId;
    return this;
  }

  /**
   * ID del campo modificado.
   * @return adFieldId
   **/
  @Schema(required = true, description = "ID del campo modificado.")
      @NotNull

    public Integer getAdFieldId() {
    return adFieldId;
  }

  public void setAdFieldId(Integer adFieldId) {
    this.adFieldId = adFieldId;
  }

  public WindowCalloutRequest recordIds(List<String> recordIds) {
    this.recordIds = recordIds;
    return this;
  }

  public WindowCalloutRequest addRecordIdsItem(String recordIdsItem) {
    if (this.recordIds == null) {
      this.recordIds = new ArrayList<>();
    }
    this.recordIds.add(recordIdsItem);
    return this;
  }

  /**
   * Valores de la clave primaria del registro, en el orden definido por la metadata de la tabla.
   * @return recordIds
   **/
  @Schema(description = "Valores de la clave primaria del registro, en el orden definido por la metadata de la tabla.")
  
    public List<String> getRecordIds() {
    return recordIds;
  }

  public void setRecordIds(List<String> recordIds) {
    this.recordIds = recordIds;
  }

  public WindowCalloutRequest ancestors(Map<String, GenericRecord> ancestors) {
    this.ancestors = ancestors;
    return this;
  }

  public WindowCalloutRequest putAncestorsItem(String key, GenericRecord ancestorsItem) {
    if (this.ancestors == null) {
      this.ancestors = new HashMap<>();
    }
    this.ancestors.put(key, ancestorsItem);
    return this;
  }

  /**
   * Identidades completas de ancestros indexadas por AD_Tab_ID decimal. Obligatorio para pestañas hijas.
   * @return ancestors
   **/
  @Schema(description = "Identidades completas de ancestros indexadas por AD_Tab_ID decimal. Obligatorio para pestañas hijas.")
  
    @Valid
    public Map<String, GenericRecord> getAncestors() {
    return ancestors;
  }

  public void setAncestors(Map<String, GenericRecord> ancestors) {
    this.ancestors = ancestors;
  }

  public WindowCalloutRequest value(Object value) {
    this.value = value;
    return this;
  }

  /**
   * Nuevo valor asignado al campo.
   * @return value
   **/
  @Schema(description = "Nuevo valor asignado al campo.")
  
    public Object getValue() {
    return value;
  }

  public void setValue(Object value) {
    this.value = value;
  }

  public WindowCalloutRequest values(Map<String, Object> values) {
    this.values = values;
    return this;
  }

  public WindowCalloutRequest putValuesItem(String key, Object valuesItem) {
    this.values.put(key, valuesItem);
    return this;
  }

  /**
   * Valores actuales del registro indexados por nombre de columna.
   * @return values
   **/
  @Schema(required = true, description = "Valores actuales del registro indexados por nombre de columna.")
      @NotNull

    public Map<String, Object> getValues() {
    return values;
  }

  public void setValues(Map<String, Object> values) {
    this.values = values;
  }

  public WindowCalloutRequest inserting(Boolean inserting) {
    this.inserting = inserting;
    return this;
  }

  /**
   * Indica alta nueva; para edición se requiere record_ids.
   * @return inserting
   **/
  @Schema(description = "Indica alta nueva; para edición se requiere record_ids.")
  
    public Boolean isInserting() {
    return inserting;
  }

  public void setInserting(Boolean inserting) {
    this.inserting = inserting;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    WindowCalloutRequest windowCalloutRequest = (WindowCalloutRequest) o;
    return Objects.equals(this.adFieldId, windowCalloutRequest.adFieldId) &&
        Objects.equals(this.recordIds, windowCalloutRequest.recordIds) &&
        Objects.equals(this.ancestors, windowCalloutRequest.ancestors) &&
        Objects.equals(this.value, windowCalloutRequest.value) &&
        Objects.equals(this.values, windowCalloutRequest.values) &&
        Objects.equals(this.inserting, windowCalloutRequest.inserting);
  }

  @Override
  public int hashCode() {
    return Objects.hash(adFieldId, recordIds, ancestors, value, values, inserting);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class WindowCalloutRequest {\n");
    
    sb.append("    adFieldId: ").append(toIndentedString(adFieldId)).append("\n");
    sb.append("    recordIds: ").append(toIndentedString(recordIds)).append("\n");
    sb.append("    ancestors: ").append(toIndentedString(ancestors)).append("\n");
    sb.append("    value: ").append(toIndentedString(value)).append("\n");
    sb.append("    values: ").append(toIndentedString(values)).append("\n");
    sb.append("    inserting: ").append(toIndentedString(inserting)).append("\n");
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
