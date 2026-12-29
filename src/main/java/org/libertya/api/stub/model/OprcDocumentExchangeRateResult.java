package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Presente si CORE determina una moneda extranjera para el comprobante; rate puede ser null si falta la tasa del día.
 */
@Schema(description = "Presente si CORE determina una moneda extranjera para el comprobante; rate puede ser null si falta la tasa del día.")
@Validated



public class OprcDocumentExchangeRateResult   {
  @JsonProperty("currency_id")
  private Integer currencyId = null;

  @JsonProperty("currency")
  private String currency = null;

  @JsonProperty("rate")
  private String rate = null;

  @JsonProperty("manual")
  private Boolean manual = null;

  public OprcDocumentExchangeRateResult currencyId(Integer currencyId) {
    this.currencyId = currencyId;
    return this;
  }

  /**
   * Get currencyId
   * @return currencyId
   **/
  @Schema(description = "")
  
    public Integer getCurrencyId() {
    return currencyId;
  }

  public void setCurrencyId(Integer currencyId) {
    this.currencyId = currencyId;
  }

  public OprcDocumentExchangeRateResult currency(String currency) {
    this.currency = currency;
    return this;
  }

  /**
   * Get currency
   * @return currency
   **/
  @Schema(description = "")
  
    public String getCurrency() {
    return currency;
  }

  public void setCurrency(String currency) {
    this.currency = currency;
  }

  public OprcDocumentExchangeRateResult rate(String rate) {
    this.rate = rate;
    return this;
  }

  /**
   * Decimal exacto sin pérdida de precisión
   * @return rate
   **/
  @Schema(description = "Decimal exacto sin pérdida de precisión")
  
    public String getRate() {
    return rate;
  }

  public void setRate(String rate) {
    this.rate = rate;
  }

  public OprcDocumentExchangeRateResult manual(Boolean manual) {
    this.manual = manual;
    return this;
  }

  /**
   * Get manual
   * @return manual
   **/
  @Schema(description = "")
  
    public Boolean isManual() {
    return manual;
  }

  public void setManual(Boolean manual) {
    this.manual = manual;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcDocumentExchangeRateResult oprcDocumentExchangeRateResult = (OprcDocumentExchangeRateResult) o;
    return Objects.equals(this.currencyId, oprcDocumentExchangeRateResult.currencyId) &&
        Objects.equals(this.currency, oprcDocumentExchangeRateResult.currency) &&
        Objects.equals(this.rate, oprcDocumentExchangeRateResult.rate) &&
        Objects.equals(this.manual, oprcDocumentExchangeRateResult.manual);
  }

  @Override
  public int hashCode() {
    return Objects.hash(currencyId, currency, rate, manual);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcDocumentExchangeRateResult {\n");
    
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    currency: ").append(toIndentedString(currency)).append("\n");
    sb.append("    rate: ").append(toIndentedString(rate)).append("\n");
    sb.append("    manual: ").append(toIndentedString(manual)).append("\n");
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
