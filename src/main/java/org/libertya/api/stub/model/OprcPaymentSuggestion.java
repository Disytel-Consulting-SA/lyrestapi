package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Sólo cuando se solicita suggest_payment; importe decimal sugerido en la moneda del medio.
 */
@Schema(description = "Sólo cuando se solicita suggest_payment; importe decimal sugerido en la moneda del medio.")
@Validated



public class OprcPaymentSuggestion   {
  @JsonProperty("currency_id")
  private Integer currencyId = null;

  @JsonProperty("amount")
  private String amount = null;

  @JsonProperty("exchange_rate")
  private String exchangeRate = null;

  public OprcPaymentSuggestion currencyId(Integer currencyId) {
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

  public OprcPaymentSuggestion amount(String amount) {
    this.amount = amount;
    return this;
  }

  /**
   * Get amount
   * @return amount
   **/
  @Schema(required = true, description = "")
      @NotNull

    public String getAmount() {
    return amount;
  }

  public void setAmount(String amount) {
    this.amount = amount;
  }

  public OprcPaymentSuggestion exchangeRate(String exchangeRate) {
    this.exchangeRate = exchangeRate;
    return this;
  }

  /**
   * Get exchangeRate
   * @return exchangeRate
   **/
  @Schema(required = true, description = "")
      @NotNull

    public String getExchangeRate() {
    return exchangeRate;
  }

  public void setExchangeRate(String exchangeRate) {
    this.exchangeRate = exchangeRate;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcPaymentSuggestion oprcPaymentSuggestion = (OprcPaymentSuggestion) o;
    return Objects.equals(this.currencyId, oprcPaymentSuggestion.currencyId) &&
        Objects.equals(this.amount, oprcPaymentSuggestion.amount) &&
        Objects.equals(this.exchangeRate, oprcPaymentSuggestion.exchangeRate);
  }

  @Override
  public int hashCode() {
    return Objects.hash(currencyId, amount, exchangeRate);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcPaymentSuggestion {\n");
    
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    amount: ").append(toIndentedString(amount)).append("\n");
    sb.append("    exchangeRate: ").append(toIndentedString(exchangeRate)).append("\n");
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
