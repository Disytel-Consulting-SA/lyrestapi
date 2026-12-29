package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcPendingDocument
 */
@Validated



public class OprcPendingDocument   {
  @JsonProperty("invoice_id")
  private Integer invoiceId = null;

  @JsonProperty("schedule_id")
  private Integer scheduleId = null;

  @JsonProperty("document_no")
  private String documentNo = null;

  @JsonProperty("date_invoiced")
  private LocalDate dateInvoiced = null;

  @JsonProperty("due_date")
  private LocalDate dueDate = null;

  @JsonProperty("currency_id")
  private Integer currencyId = null;

  @JsonProperty("currency")
  private String currency = null;

  @JsonProperty("organization")
  private String organization = null;

  @JsonProperty("total_amount")
  private BigDecimal totalAmount = null;

  @JsonProperty("total_company_amount")
  private BigDecimal totalCompanyAmount = null;

  @JsonProperty("open_discount_company_amount")
  private BigDecimal openDiscountCompanyAmount = null;

  @JsonProperty("discount_company_amount")
  private BigDecimal discountCompanyAmount = null;

  @JsonProperty("total_company_at_invoice")
  private BigDecimal totalCompanyAtInvoice = null;

  @JsonProperty("open_company_at_invoice")
  private BigDecimal openCompanyAtInvoice = null;

  @JsonProperty("open_amount")
  private BigDecimal openAmount = null;

  @JsonProperty("open_company_amount")
  private BigDecimal openCompanyAmount = null;

  @JsonProperty("amount")
  private BigDecimal amount = null;

  @JsonProperty("company_amount")
  private BigDecimal companyAmount = null;

  public OprcPendingDocument invoiceId(Integer invoiceId) {
    this.invoiceId = invoiceId;
    return this;
  }

  /**
   * Get invoiceId
   * @return invoiceId
   **/
  @Schema(description = "")
  
    public Integer getInvoiceId() {
    return invoiceId;
  }

  public void setInvoiceId(Integer invoiceId) {
    this.invoiceId = invoiceId;
  }

  public OprcPendingDocument scheduleId(Integer scheduleId) {
    this.scheduleId = scheduleId;
    return this;
  }

  /**
   * Get scheduleId
   * @return scheduleId
   **/
  @Schema(description = "")
  
    public Integer getScheduleId() {
    return scheduleId;
  }

  public void setScheduleId(Integer scheduleId) {
    this.scheduleId = scheduleId;
  }

  public OprcPendingDocument documentNo(String documentNo) {
    this.documentNo = documentNo;
    return this;
  }

  /**
   * Get documentNo
   * @return documentNo
   **/
  @Schema(description = "")
  
    public String getDocumentNo() {
    return documentNo;
  }

  public void setDocumentNo(String documentNo) {
    this.documentNo = documentNo;
  }

  public OprcPendingDocument dateInvoiced(LocalDate dateInvoiced) {
    this.dateInvoiced = dateInvoiced;
    return this;
  }

  /**
   * Get dateInvoiced
   * @return dateInvoiced
   **/
  @Schema(description = "")
  
    @Valid
    public LocalDate getDateInvoiced() {
    return dateInvoiced;
  }

  public void setDateInvoiced(LocalDate dateInvoiced) {
    this.dateInvoiced = dateInvoiced;
  }

  public OprcPendingDocument dueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
    return this;
  }

  /**
   * Get dueDate
   * @return dueDate
   **/
  @Schema(description = "")
  
    @Valid
    public LocalDate getDueDate() {
    return dueDate;
  }

  public void setDueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
  }

  public OprcPendingDocument currencyId(Integer currencyId) {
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

  public OprcPendingDocument currency(String currency) {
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

  public OprcPendingDocument organization(String organization) {
    this.organization = organization;
    return this;
  }

  /**
   * Get organization
   * @return organization
   **/
  @Schema(description = "")
  
    public String getOrganization() {
    return organization;
  }

  public void setOrganization(String organization) {
    this.organization = organization;
  }

  public OprcPendingDocument totalAmount(BigDecimal totalAmount) {
    this.totalAmount = totalAmount;
    return this;
  }

  /**
   * Get totalAmount
   * @return totalAmount
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getTotalAmount() {
    return totalAmount;
  }

  public void setTotalAmount(BigDecimal totalAmount) {
    this.totalAmount = totalAmount;
  }

  public OprcPendingDocument totalCompanyAmount(BigDecimal totalCompanyAmount) {
    this.totalCompanyAmount = totalCompanyAmount;
    return this;
  }

  /**
   * Get totalCompanyAmount
   * @return totalCompanyAmount
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getTotalCompanyAmount() {
    return totalCompanyAmount;
  }

  public void setTotalCompanyAmount(BigDecimal totalCompanyAmount) {
    this.totalCompanyAmount = totalCompanyAmount;
  }

  public OprcPendingDocument openDiscountCompanyAmount(BigDecimal openDiscountCompanyAmount) {
    this.openDiscountCompanyAmount = openDiscountCompanyAmount;
    return this;
  }

  /**
   * Sólo OP
   * @return openDiscountCompanyAmount
   **/
  @Schema(description = "Sólo OP")
  
    @Valid
    public BigDecimal getOpenDiscountCompanyAmount() {
    return openDiscountCompanyAmount;
  }

  public void setOpenDiscountCompanyAmount(BigDecimal openDiscountCompanyAmount) {
    this.openDiscountCompanyAmount = openDiscountCompanyAmount;
  }

  public OprcPendingDocument discountCompanyAmount(BigDecimal discountCompanyAmount) {
    this.discountCompanyAmount = discountCompanyAmount;
    return this;
  }

  /**
   * Sólo RC
   * @return discountCompanyAmount
   **/
  @Schema(description = "Sólo RC")
  
    @Valid
    public BigDecimal getDiscountCompanyAmount() {
    return discountCompanyAmount;
  }

  public void setDiscountCompanyAmount(BigDecimal discountCompanyAmount) {
    this.discountCompanyAmount = discountCompanyAmount;
  }

  public OprcPendingDocument totalCompanyAtInvoice(BigDecimal totalCompanyAtInvoice) {
    this.totalCompanyAtInvoice = totalCompanyAtInvoice;
    return this;
  }

  /**
   * Sólo RC
   * @return totalCompanyAtInvoice
   **/
  @Schema(description = "Sólo RC")
  
    @Valid
    public BigDecimal getTotalCompanyAtInvoice() {
    return totalCompanyAtInvoice;
  }

  public void setTotalCompanyAtInvoice(BigDecimal totalCompanyAtInvoice) {
    this.totalCompanyAtInvoice = totalCompanyAtInvoice;
  }

  public OprcPendingDocument openCompanyAtInvoice(BigDecimal openCompanyAtInvoice) {
    this.openCompanyAtInvoice = openCompanyAtInvoice;
    return this;
  }

  /**
   * Sólo RC
   * @return openCompanyAtInvoice
   **/
  @Schema(description = "Sólo RC")
  
    @Valid
    public BigDecimal getOpenCompanyAtInvoice() {
    return openCompanyAtInvoice;
  }

  public void setOpenCompanyAtInvoice(BigDecimal openCompanyAtInvoice) {
    this.openCompanyAtInvoice = openCompanyAtInvoice;
  }

  public OprcPendingDocument openAmount(BigDecimal openAmount) {
    this.openAmount = openAmount;
    return this;
  }

  /**
   * Get openAmount
   * @return openAmount
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getOpenAmount() {
    return openAmount;
  }

  public void setOpenAmount(BigDecimal openAmount) {
    this.openAmount = openAmount;
  }

  public OprcPendingDocument openCompanyAmount(BigDecimal openCompanyAmount) {
    this.openCompanyAmount = openCompanyAmount;
    return this;
  }

  /**
   * Get openCompanyAmount
   * @return openCompanyAmount
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getOpenCompanyAmount() {
    return openCompanyAmount;
  }

  public void setOpenCompanyAmount(BigDecimal openCompanyAmount) {
    this.openCompanyAmount = openCompanyAmount;
  }

  public OprcPendingDocument amount(BigDecimal amount) {
    this.amount = amount;
    return this;
  }

  /**
   * Get amount
   * @return amount
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  public OprcPendingDocument companyAmount(BigDecimal companyAmount) {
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


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcPendingDocument oprcPendingDocument = (OprcPendingDocument) o;
    return Objects.equals(this.invoiceId, oprcPendingDocument.invoiceId) &&
        Objects.equals(this.scheduleId, oprcPendingDocument.scheduleId) &&
        Objects.equals(this.documentNo, oprcPendingDocument.documentNo) &&
        Objects.equals(this.dateInvoiced, oprcPendingDocument.dateInvoiced) &&
        Objects.equals(this.dueDate, oprcPendingDocument.dueDate) &&
        Objects.equals(this.currencyId, oprcPendingDocument.currencyId) &&
        Objects.equals(this.currency, oprcPendingDocument.currency) &&
        Objects.equals(this.organization, oprcPendingDocument.organization) &&
        Objects.equals(this.totalAmount, oprcPendingDocument.totalAmount) &&
        Objects.equals(this.totalCompanyAmount, oprcPendingDocument.totalCompanyAmount) &&
        Objects.equals(this.openDiscountCompanyAmount, oprcPendingDocument.openDiscountCompanyAmount) &&
        Objects.equals(this.discountCompanyAmount, oprcPendingDocument.discountCompanyAmount) &&
        Objects.equals(this.totalCompanyAtInvoice, oprcPendingDocument.totalCompanyAtInvoice) &&
        Objects.equals(this.openCompanyAtInvoice, oprcPendingDocument.openCompanyAtInvoice) &&
        Objects.equals(this.openAmount, oprcPendingDocument.openAmount) &&
        Objects.equals(this.openCompanyAmount, oprcPendingDocument.openCompanyAmount) &&
        Objects.equals(this.amount, oprcPendingDocument.amount) &&
        Objects.equals(this.companyAmount, oprcPendingDocument.companyAmount);
  }

  @Override
  public int hashCode() {
    return Objects.hash(invoiceId, scheduleId, documentNo, dateInvoiced, dueDate, currencyId, currency, organization, totalAmount, totalCompanyAmount, openDiscountCompanyAmount, discountCompanyAmount, totalCompanyAtInvoice, openCompanyAtInvoice, openAmount, openCompanyAmount, amount, companyAmount);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcPendingDocument {\n");
    
    sb.append("    invoiceId: ").append(toIndentedString(invoiceId)).append("\n");
    sb.append("    scheduleId: ").append(toIndentedString(scheduleId)).append("\n");
    sb.append("    documentNo: ").append(toIndentedString(documentNo)).append("\n");
    sb.append("    dateInvoiced: ").append(toIndentedString(dateInvoiced)).append("\n");
    sb.append("    dueDate: ").append(toIndentedString(dueDate)).append("\n");
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    currency: ").append(toIndentedString(currency)).append("\n");
    sb.append("    organization: ").append(toIndentedString(organization)).append("\n");
    sb.append("    totalAmount: ").append(toIndentedString(totalAmount)).append("\n");
    sb.append("    totalCompanyAmount: ").append(toIndentedString(totalCompanyAmount)).append("\n");
    sb.append("    openDiscountCompanyAmount: ").append(toIndentedString(openDiscountCompanyAmount)).append("\n");
    sb.append("    discountCompanyAmount: ").append(toIndentedString(discountCompanyAmount)).append("\n");
    sb.append("    totalCompanyAtInvoice: ").append(toIndentedString(totalCompanyAtInvoice)).append("\n");
    sb.append("    openCompanyAtInvoice: ").append(toIndentedString(openCompanyAtInvoice)).append("\n");
    sb.append("    openAmount: ").append(toIndentedString(openAmount)).append("\n");
    sb.append("    openCompanyAmount: ").append(toIndentedString(openCompanyAmount)).append("\n");
    sb.append("    amount: ").append(toIndentedString(amount)).append("\n");
    sb.append("    companyAmount: ").append(toIndentedString(companyAmount)).append("\n");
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
