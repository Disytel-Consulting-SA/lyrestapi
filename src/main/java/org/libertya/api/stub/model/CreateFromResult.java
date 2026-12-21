package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * CreateFromResult
 */
@Validated



public class CreateFromResult   {
  @JsonProperty("created_count")
  private Integer createdCount = null;

  @JsonProperty("line_ids")
  @Valid
  private List<Integer> lineIds = new ArrayList<>();

  public CreateFromResult createdCount(Integer createdCount) {
    this.createdCount = createdCount;
    return this;
  }

  /**
   * Get createdCount
   * minimum: 0
   * @return createdCount
   **/
  @Schema(required = true, description = "")
      @NotNull

  @Min(0)  public Integer getCreatedCount() {
    return createdCount;
  }

  public void setCreatedCount(Integer createdCount) {
    this.createdCount = createdCount;
  }

  public CreateFromResult lineIds(List<Integer> lineIds) {
    this.lineIds = lineIds;
    return this;
  }

  public CreateFromResult addLineIdsItem(Integer lineIdsItem) {
    this.lineIds.add(lineIdsItem);
    return this;
  }

  /**
   * Identidades de las líneas creadas en el documento destino
   * @return lineIds
   **/
  @Schema(required = true, description = "Identidades de las líneas creadas en el documento destino")
      @NotNull

    public List<Integer> getLineIds() {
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
    CreateFromResult createFromResult = (CreateFromResult) o;
    return Objects.equals(this.createdCount, createFromResult.createdCount) &&
        Objects.equals(this.lineIds, createFromResult.lineIds);
  }

  @Override
  public int hashCode() {
    return Objects.hash(createdCount, lineIds);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class CreateFromResult {\n");
    
    sb.append("    createdCount: ").append(toIndentedString(createdCount)).append("\n");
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
