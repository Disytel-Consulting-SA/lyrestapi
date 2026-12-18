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
 * InlineResponse2001
 */
@Validated



public class InlineResponse2001   {
  @JsonProperty("can_create")
  private Boolean canCreate = null;

  @JsonProperty("schema_id")
  private Integer schemaId = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("dimensions")
  @Valid
  private List<WindowSchemaField> dimensions = null;

  @JsonProperty("text_fields")
  @Valid
  private List<WindowSchemaField> textFields = null;

  @JsonProperty("context_values")
  @Valid
  private Map<String, String> contextValues = null;

  @JsonProperty("search_filter")
  private String searchFilter = null;

  @JsonProperty("current_record")
  private AllOfinlineResponse2001CurrentRecord currentRecord = null;

  public InlineResponse2001 canCreate(Boolean canCreate) {
    this.canCreate = canCreate;
    return this;
  }

  /**
   * Get canCreate
   * @return canCreate
   **/
  @Schema(description = "")
  
    public Boolean isCanCreate() {
    return canCreate;
  }

  public void setCanCreate(Boolean canCreate) {
    this.canCreate = canCreate;
  }

  public InlineResponse2001 schemaId(Integer schemaId) {
    this.schemaId = schemaId;
    return this;
  }

  /**
   * Get schemaId
   * @return schemaId
   **/
  @Schema(description = "")
  
    public Integer getSchemaId() {
    return schemaId;
  }

  public void setSchemaId(Integer schemaId) {
    this.schemaId = schemaId;
  }

  public InlineResponse2001 name(String name) {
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

  public InlineResponse2001 dimensions(List<WindowSchemaField> dimensions) {
    this.dimensions = dimensions;
    return this;
  }

  public InlineResponse2001 addDimensionsItem(WindowSchemaField dimensionsItem) {
    if (this.dimensions == null) {
      this.dimensions = new ArrayList<>();
    }
    this.dimensions.add(dimensionsItem);
    return this;
  }

  /**
   * Get dimensions
   * @return dimensions
   **/
  @Schema(description = "")
      @Valid
    public List<WindowSchemaField> getDimensions() {
    return dimensions;
  }

  public void setDimensions(List<WindowSchemaField> dimensions) {
    this.dimensions = dimensions;
  }

  public InlineResponse2001 textFields(List<WindowSchemaField> textFields) {
    this.textFields = textFields;
    return this;
  }

  public InlineResponse2001 addTextFieldsItem(WindowSchemaField textFieldsItem) {
    if (this.textFields == null) {
      this.textFields = new ArrayList<>();
    }
    this.textFields.add(textFieldsItem);
    return this;
  }

  /**
   * Get textFields
   * @return textFields
   **/
  @Schema(description = "")
      @Valid
    public List<WindowSchemaField> getTextFields() {
    return textFields;
  }

  public void setTextFields(List<WindowSchemaField> textFields) {
    this.textFields = textFields;
  }

  public InlineResponse2001 contextValues(Map<String, String> contextValues) {
    this.contextValues = contextValues;
    return this;
  }

  public InlineResponse2001 putContextValuesItem(String key, String contextValuesItem) {
    if (this.contextValues == null) {
      this.contextValues = new HashMap<>();
    }
    this.contextValues.put(key, contextValuesItem);
    return this;
  }

  /**
   * Get contextValues
   * @return contextValues
   **/
  @Schema(description = "")
  
    public Map<String, String> getContextValues() {
    return contextValues;
  }

  public void setContextValues(Map<String, String> contextValues) {
    this.contextValues = contextValues;
  }

  public InlineResponse2001 searchFilter(String searchFilter) {
    this.searchFilter = searchFilter;
    return this;
  }

  /**
   * Get searchFilter
   * @return searchFilter
   **/
  @Schema(description = "")
  
    public String getSearchFilter() {
    return searchFilter;
  }

  public void setSearchFilter(String searchFilter) {
    this.searchFilter = searchFilter;
  }

  public InlineResponse2001 currentRecord(AllOfinlineResponse2001CurrentRecord currentRecord) {
    this.currentRecord = currentRecord;
    return this;
  }

  /**
   * Get currentRecord
   * @return currentRecord
   **/
  @Schema(description = "")
  
    public AllOfinlineResponse2001CurrentRecord getCurrentRecord() {
    return currentRecord;
  }

  public void setCurrentRecord(AllOfinlineResponse2001CurrentRecord currentRecord) {
    this.currentRecord = currentRecord;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    InlineResponse2001 inlineResponse2001 = (InlineResponse2001) o;
    return Objects.equals(this.canCreate, inlineResponse2001.canCreate) &&
        Objects.equals(this.schemaId, inlineResponse2001.schemaId) &&
        Objects.equals(this.name, inlineResponse2001.name) &&
        Objects.equals(this.dimensions, inlineResponse2001.dimensions) &&
        Objects.equals(this.textFields, inlineResponse2001.textFields) &&
        Objects.equals(this.contextValues, inlineResponse2001.contextValues) &&
        Objects.equals(this.searchFilter, inlineResponse2001.searchFilter) &&
        Objects.equals(this.currentRecord, inlineResponse2001.currentRecord);
  }

  @Override
  public int hashCode() {
    return Objects.hash(canCreate, schemaId, name, dimensions, textFields, contextValues, searchFilter, currentRecord);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class InlineResponse2001 {\n");
    
    sb.append("    canCreate: ").append(toIndentedString(canCreate)).append("\n");
    sb.append("    schemaId: ").append(toIndentedString(schemaId)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    dimensions: ").append(toIndentedString(dimensions)).append("\n");
    sb.append("    textFields: ").append(toIndentedString(textFields)).append("\n");
    sb.append("    contextValues: ").append(toIndentedString(contextValues)).append("\n");
    sb.append("    searchFilter: ").append(toIndentedString(searchFilter)).append("\n");
    sb.append("    currentRecord: ").append(toIndentedString(currentRecord)).append("\n");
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
