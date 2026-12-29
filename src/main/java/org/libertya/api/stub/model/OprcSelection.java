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
 * OprcSelection
 */
@Validated



public class OprcSelection   {
  @JsonProperty("invoice_id")
  private Integer invoiceId = null;

  @JsonProperty("schedule_id")
  private Integer scheduleId = null;

  @JsonProperty("company_currency")
  private Boolean companyCurrency = false;

  @JsonProperty("amount")
  private BigDecimal amount = null;

  public OprcSelection invoiceId(Integer invoiceId) {
    this.invoiceId = invoiceId;
    return this;
  }

  /**
   * Get invoiceId
   * @return invoiceId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getInvoiceId() {
    return invoiceId;
  }

  public void setInvoiceId(Integer invoiceId) {
    this.invoiceId = invoiceId;
  }

  public OprcSelection scheduleId(Integer scheduleId) {
    this.scheduleId = scheduleId;
    return this;
  }

  /**
   * Get scheduleId
   * @return scheduleId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getScheduleId() {
    return scheduleId;
  }

  public void setScheduleId(Integer scheduleId) {
    this.scheduleId = scheduleId;
  }

  public OprcSelection companyCurrency(Boolean companyCurrency) {
    this.companyCurrency = companyCurrency;
    return this;
  }

  /**
   * Get companyCurrency
   * @return companyCurrency
   **/
  @Schema(description = "")
  
    public Boolean isCompanyCurrency() {
    return companyCurrency;
  }

  public void setCompanyCurrency(Boolean companyCurrency) {
    this.companyCurrency = companyCurrency;
  }

  public OprcSelection amount(BigDecimal amount) {
    this.amount = amount;
    return this;
  }

  /**
   * Importe original o en moneda compañía según company_currency; null selecciona el saldo completo según CORE.
   * @return amount
   **/
  @Schema(description = "Importe original o en moneda compañía según company_currency; null selecciona el saldo completo según CORE.")
  
    @Valid
    public BigDecimal getAmount() {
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
    OprcSelection oprcSelection = (OprcSelection) o;
    return Objects.equals(this.invoiceId, oprcSelection.invoiceId) &&
        Objects.equals(this.scheduleId, oprcSelection.scheduleId) &&
        Objects.equals(this.companyCurrency, oprcSelection.companyCurrency) &&
        Objects.equals(this.amount, oprcSelection.amount);
  }

  @Override
  public int hashCode() {
    return Objects.hash(invoiceId, scheduleId, companyCurrency, amount);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcSelection {\n");
    
    sb.append("    invoiceId: ").append(toIndentedString(invoiceId)).append("\n");
    sb.append("    scheduleId: ").append(toIndentedString(scheduleId)).append("\n");
    sb.append("    companyCurrency: ").append(toIndentedString(companyCurrency)).append("\n");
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
