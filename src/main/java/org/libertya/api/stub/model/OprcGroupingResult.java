package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Presente si se solicitó agrupación de un cliente configurado para agrupar.
 */
@Schema(description = "Presente si se solicitó agrupación de un cliente configurado para agrupar.")
@Validated



public class OprcGroupingResult   {
  /**
   * Gets or Sets mode
   */
  public enum ModeEnum {
    DEFAULT("default"),
    
    AMOUNT("amount"),
    
    ALL("all");

    private String value;

    ModeEnum(String value) {
      this.value = value;
    }

    @Override
    @JsonValue
    public String toString() {
      return String.valueOf(value);
    }

    @JsonCreator
    public static ModeEnum fromValue(String text) {
      for (ModeEnum b : ModeEnum.values()) {
        if (String.valueOf(b.value).equals(text)) {
          return b;
        }
      }
      return null;
    }
  }
  @JsonProperty("mode")
  private ModeEnum mode = null;

  @JsonProperty("amount")
  private String amount = null;

  @JsonProperty("error")
  private String error = null;

  public OprcGroupingResult mode(ModeEnum mode) {
    this.mode = mode;
    return this;
  }

  /**
   * Get mode
   * @return mode
   **/
  @Schema(required = true, description = "")
      @NotNull

    public ModeEnum getMode() {
    return mode;
  }

  public void setMode(ModeEnum mode) {
    this.mode = mode;
  }

  public OprcGroupingResult amount(String amount) {
    this.amount = amount;
    return this;
  }

  /**
   * Importe decimal global en moneda compañía
   * @return amount
   **/
  @Schema(required = true, description = "Importe decimal global en moneda compañía")
      @NotNull

    public String getAmount() {
    return amount;
  }

  public void setAmount(String amount) {
    this.amount = amount;
  }

  public OprcGroupingResult error(String error) {
    this.error = error;
    return this;
  }

  /**
   * Error de conversión en carga inicial; no hay selección aplicable
   * @return error
   **/
  @Schema(description = "Error de conversión en carga inicial; no hay selección aplicable")
  
    public String getError() {
    return error;
  }

  public void setError(String error) {
    this.error = error;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcGroupingResult oprcGroupingResult = (OprcGroupingResult) o;
    return Objects.equals(this.mode, oprcGroupingResult.mode) &&
        Objects.equals(this.amount, oprcGroupingResult.amount) &&
        Objects.equals(this.error, oprcGroupingResult.error);
  }

  @Override
  public int hashCode() {
    return Objects.hash(mode, amount, error);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcGroupingResult {\n");
    
    sb.append("    mode: ").append(toIndentedString(mode)).append("\n");
    sb.append("    amount: ").append(toIndentedString(amount)).append("\n");
    sb.append("    error: ").append(toIndentedString(error)).append("\n");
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
