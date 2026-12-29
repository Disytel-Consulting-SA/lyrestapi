package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Presente en RC con locale fiscal activo. Se reconstruye en cada operación.
 */
@Schema(description = "Presente en RC con locale fiscal activo. Se reconstruye en cada operación.")
@Validated



public class OprcReceiptPos   {
  @JsonProperty("number")
  private Integer number = null;

  @JsonProperty("automatic")
  private Boolean automatic = null;

  public OprcReceiptPos number(Integer number) {
    this.number = number;
    return this;
  }

  /**
   * Get number
   * @return number
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getNumber() {
    return number;
  }

  public void setNumber(Integer number) {
    this.number = number;
  }

  public OprcReceiptPos automatic(Boolean automatic) {
    this.automatic = automatic;
    return this;
  }

  /**
   * Sólo lectura cuando CORE encuentra el punto de venta
   * @return automatic
   **/
  @Schema(required = true, description = "Sólo lectura cuando CORE encuentra el punto de venta")
      @NotNull

    public Boolean isAutomatic() {
    return automatic;
  }

  public void setAutomatic(Boolean automatic) {
    this.automatic = automatic;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcReceiptPos oprcReceiptPos = (OprcReceiptPos) o;
    return Objects.equals(this.number, oprcReceiptPos.number) &&
        Objects.equals(this.automatic, oprcReceiptPos.automatic);
  }

  @Override
  public int hashCode() {
    return Objects.hash(number, automatic);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcReceiptPos {\n");
    
    sb.append("    number: ").append(toIndentedString(number)).append("\n");
    sb.append("    automatic: ").append(toIndentedString(automatic)).append("\n");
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
