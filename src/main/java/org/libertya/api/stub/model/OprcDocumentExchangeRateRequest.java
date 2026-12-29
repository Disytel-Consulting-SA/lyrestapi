package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Tasa manual opcional del comprobante, exclusivamente para la moneda extranjera determinada por CORE. Omitir para utilizar la tasa del día. No es la tasa del medio de pago.
 */
@Schema(description = "Tasa manual opcional del comprobante, exclusivamente para la moneda extranjera determinada por CORE. Omitir para utilizar la tasa del día. No es la tasa del medio de pago.")
@Validated



public class OprcDocumentExchangeRateRequest   {
  @JsonProperty("currency_id")
  private Integer currencyId = null;

  @JsonProperty("rate")
  private BigDecimal rate = null;

  public OprcDocumentExchangeRateRequest currencyId(Integer currencyId) {
    this.currencyId = currencyId;
    return this;
  }

  /**
   * Get currencyId
   * @return currencyId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getCurrencyId() {
    return currencyId;
  }

  public void setCurrencyId(Integer currencyId) {
    this.currencyId = currencyId;
  }

  public OprcDocumentExchangeRateRequest rate(BigDecimal rate) {
    this.rate = rate;
    return this;
  }

  /**
   * Get rate
   * minimum: 0
   * @return rate
   **/
  @Schema(required = true, description = "")
      @NotNull

    @Valid
  @DecimalMin("0")  public BigDecimal getRate() {
    return rate;
  }

  public void setRate(BigDecimal rate) {
    this.rate = rate;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcDocumentExchangeRateRequest oprcDocumentExchangeRateRequest = (OprcDocumentExchangeRateRequest) o;
    return Objects.equals(this.currencyId, oprcDocumentExchangeRateRequest.currencyId) &&
        Objects.equals(this.rate, oprcDocumentExchangeRateRequest.rate);
  }

  @Override
  public int hashCode() {
    return Objects.hash(currencyId, rate);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcDocumentExchangeRateRequest {\n");
    
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    rate: ").append(toIndentedString(rate)).append("\n");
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
