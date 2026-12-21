package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * CreateFromRequest
 */
@Validated



public class CreateFromRequest   {
  /**
   * Gets or Sets source
   */
  public enum SourceEnum {
    ORDER("order"),
    
    INVOICE_ORDER("invoice-order"),
    
    INVOICE("invoice"),
    
    SHIPMENT("shipment");

    private String value;

    SourceEnum(String value) {
      this.value = value;
    }

    @Override
    @JsonValue
    public String toString() {
      return String.valueOf(value);
    }

    @JsonCreator
    public static SourceEnum fromValue(String text) {
      for (SourceEnum b : SourceEnum.values()) {
        if (String.valueOf(b.value).equals(text)) {
          return b;
        }
      }
      return null;
    }
  }
  @JsonProperty("source")
  private SourceEnum source = null;

  @JsonProperty("source_id")
  private Integer sourceId = null;

  @JsonProperty("locator_id")
  private Integer locatorId = null;

  @JsonProperty("line_ids")
  @Valid
  private List<Integer> lineIds = new ArrayList<>();

  public CreateFromRequest source(SourceEnum source) {
    this.source = source;
    return this;
  }

  /**
   * Get source
   * @return source
   **/
  @Schema(required = true, description = "")
      @NotNull

    public SourceEnum getSource() {
    return source;
  }

  public void setSource(SourceEnum source) {
    this.source = source;
  }

  public CreateFromRequest sourceId(Integer sourceId) {
    this.sourceId = sourceId;
    return this;
  }

  /**
   * Get sourceId
   * minimum: 1
   * @return sourceId
   **/
  @Schema(required = true, description = "")
      @NotNull

  @Min(1)  public Integer getSourceId() {
    return sourceId;
  }

  public void setSourceId(Integer sourceId) {
    this.sourceId = sourceId;
  }

  public CreateFromRequest locatorId(Integer locatorId) {
    this.locatorId = locatorId;
    return this;
  }

  /**
   * Ubicación requerida para remitos
   * minimum: 1
   * @return locatorId
   **/
  @Schema(description = "Ubicación requerida para remitos")
  
  @Min(1)  public Integer getLocatorId() {
    return locatorId;
  }

  public void setLocatorId(Integer locatorId) {
    this.locatorId = locatorId;
  }

  public CreateFromRequest lineIds(List<Integer> lineIds) {
    this.lineIds = lineIds;
    return this;
  }

  public CreateFromRequest addLineIdsItem(Integer lineIdsItem) {
    this.lineIds.add(lineIdsItem);
    return this;
  }

  /**
   * Get lineIds
   * @return lineIds
   **/
  @Schema(required = true, description = "")
      @NotNull

  @Size(min=1)   public List<Integer> getLineIds() {
    return lineIds;
  }

  public void setLineIds(List<Integer> lineIds) {
    this.lineIds = lineIds;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    CreateFromRequest createFromRequest = (CreateFromRequest) o;
    return Objects.equals(this.source, createFromRequest.source) &&
        Objects.equals(this.sourceId, createFromRequest.sourceId) &&
        Objects.equals(this.locatorId, createFromRequest.locatorId) &&
        Objects.equals(this.lineIds, createFromRequest.lineIds);
  }

  @Override
  public int hashCode() {
    return Objects.hash(source, sourceId, locatorId, lineIds);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class CreateFromRequest {\n");
    
    sb.append("    source: ").append(toIndentedString(source)).append("\n");
    sb.append("    sourceId: ").append(toIndentedString(sourceId)).append("\n");
    sb.append("    locatorId: ").append(toIndentedString(locatorId)).append("\n");
    sb.append("    lineIds: ").append(toIndentedString(lineIds)).append("\n");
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
