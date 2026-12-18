package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * ValidcombinationsResolveBody
 */
@Validated



public class ValidcombinationsResolveBody   {
  @JsonProperty("schema_id")
  private Integer schemaId = null;

  @JsonProperty("dimensions")
  @Valid
  private Map<String, String> dimensions = new HashMap<>();

  @JsonProperty("alias")
  private String alias = null;

  public ValidcombinationsResolveBody schemaId(Integer schemaId) {
    this.schemaId = schemaId;
    return this;
  }

  /**
   * Get schemaId
   * @return schemaId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getSchemaId() {
    return schemaId;
  }

  public void setSchemaId(Integer schemaId) {
    this.schemaId = schemaId;
  }

  public ValidcombinationsResolveBody dimensions(Map<String, String> dimensions) {
    this.dimensions = dimensions;
    return this;
  }

  public ValidcombinationsResolveBody putDimensionsItem(String key, String dimensionsItem) {
    this.dimensions.put(key, dimensionsItem);
    return this;
  }

  /**
   * Get dimensions
   * @return dimensions
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Map<String, String> getDimensions() {
    return dimensions;
  }

  public void setDimensions(Map<String, String> dimensions) {
    this.dimensions = dimensions;
  }

  public ValidcombinationsResolveBody alias(String alias) {
    this.alias = alias;
    return this;
  }

  /**
   * Get alias
   * @return alias
   **/
  @Schema(description = "")
  
    public String getAlias() {
    return alias;
  }

  public void setAlias(String alias) {
    this.alias = alias;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ValidcombinationsResolveBody validcombinationsResolveBody = (ValidcombinationsResolveBody) o;
    return Objects.equals(this.schemaId, validcombinationsResolveBody.schemaId) &&
        Objects.equals(this.dimensions, validcombinationsResolveBody.dimensions) &&
        Objects.equals(this.alias, validcombinationsResolveBody.alias);
  }

  @Override
  public int hashCode() {
    return Objects.hash(schemaId, dimensions, alias);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class ValidcombinationsResolveBody {\n");
    
    sb.append("    schemaId: ").append(toIndentedString(schemaId)).append("\n");
    sb.append("    dimensions: ").append(toIndentedString(dimensions)).append("\n");
    sb.append("    alias: ").append(toIndentedString(alias)).append("\n");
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
