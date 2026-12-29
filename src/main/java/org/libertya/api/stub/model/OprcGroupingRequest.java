package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Selección global de RC normal para clientes con agrupación activa. No combinar con selections no vacía. Default propone el monto de CORE; amount distribuye un importe en moneda compañía; all cobra todos los comprobantes. Default en la carga inicial de un cliente no agrupado se ignora. Omitir mantiene el contrato anterior. 
 */
@Schema(description = "Selección global de RC normal para clientes con agrupación activa. No combinar con selections no vacía. Default propone el monto de CORE; amount distribuye un importe en moneda compañía; all cobra todos los comprobantes. Default en la carga inicial de un cliente no agrupado se ignora. Omitir mantiene el contrato anterior. ")
@Validated



public class OprcGroupingRequest   {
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
  private BigDecimal amount = null;

  public OprcGroupingRequest mode(ModeEnum mode) {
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

  public OprcGroupingRequest amount(BigDecimal amount) {
    this.amount = amount;
    return this;
  }

  /**
   * Obligatorio exclusivamente en modo amount
   * minimum: 0
   * @return amount
   **/
  @Schema(description = "Obligatorio exclusivamente en modo amount")
  
    @Valid
  @DecimalMin("0")  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcGroupingRequest oprcGroupingRequest = (OprcGroupingRequest) o;
    return Objects.equals(this.mode, oprcGroupingRequest.mode) &&
        Objects.equals(this.amount, oprcGroupingRequest.amount);
  }

  @Override
  public int hashCode() {
    return Objects.hash(mode, amount);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcGroupingRequest {\n");
    
    sb.append("    mode: ").append(toIndentedString(mode)).append("\n");
    sb.append("    amount: ").append(toIndentedString(amount)).append("\n");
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
