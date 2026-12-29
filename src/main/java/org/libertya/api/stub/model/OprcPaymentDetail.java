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
 * OprcPaymentDetail
 */
@Validated



public class OprcPaymentDetail   {
  @JsonProperty("currency_id")
  private Integer currencyId = null;

  @JsonProperty("company_amount")
  private BigDecimal companyAmount = null;

  @JsonProperty("exchange_rate")
  private String exchangeRate = null;

  public OprcPaymentDetail currencyId(Integer currencyId) {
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

  public OprcPaymentDetail companyAmount(BigDecimal companyAmount) {
    this.companyAmount = companyAmount;
    return this;
  }

  /**
   * Get companyAmount
   * @return companyAmount
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getCompanyAmount() {
    return companyAmount;
  }

  public void setCompanyAmount(BigDecimal companyAmount) {
    this.companyAmount = companyAmount;
  }

  public OprcPaymentDetail exchangeRate(String exchangeRate) {
    this.exchangeRate = exchangeRate;
    return this;
  }

  /**
   * Get exchangeRate
   * @return exchangeRate
   **/
  @Schema(description = "")
  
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
    OprcPaymentDetail oprcPaymentDetail = (OprcPaymentDetail) o;
    return Objects.equals(this.currencyId, oprcPaymentDetail.currencyId) &&
        Objects.equals(this.companyAmount, oprcPaymentDetail.companyAmount) &&
        Objects.equals(this.exchangeRate, oprcPaymentDetail.exchangeRate);
  }

  @Override
  public int hashCode() {
    return Objects.hash(currencyId, companyAmount, exchangeRate);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcPaymentDetail {\n");
    
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    companyAmount: ").append(toIndentedString(companyAmount)).append("\n");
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
