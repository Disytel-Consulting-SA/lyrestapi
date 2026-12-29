package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.libertya.api.stub.model.OprcAutomaticWithholding;
import org.libertya.api.stub.model.OprcDocumentExchangeRateResult;
import org.libertya.api.stub.model.OprcExchangeOptions;
import org.libertya.api.stub.model.OprcGroupingResult;
import org.libertya.api.stub.model.OprcIssuance;
import org.libertya.api.stub.model.OprcPaymentCurrency;
import org.libertya.api.stub.model.OprcPaymentDetail;
import org.libertya.api.stub.model.OprcPaymentOptions;
import org.libertya.api.stub.model.OprcPaymentSuggestion;
import org.libertya.api.stub.model.OprcPendingDocument;
import org.libertya.api.stub.model.OprcReceiptPos;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcPreviewResponse
 */
@Validated



public class OprcPreviewResponse   {
  @JsonProperty("currency_id")
  private Integer currencyId = null;

  @JsonProperty("currency")
  private String currency = null;

  @JsonProperty("total")
  private BigDecimal total = null;

  @JsonProperty("receipt_pos")
  private OprcReceiptPos receiptPos = null;

  @JsonProperty("grouping")
  private OprcGroupingResult grouping = null;

  @JsonProperty("document_exchange_rate")
  private OprcDocumentExchangeRateResult documentExchangeRate = null;

  @JsonProperty("exchange_difference")
  private BigDecimal exchangeDifference = null;

  @JsonProperty("exchange_options")
  private OprcExchangeOptions exchangeOptions = null;

  @JsonProperty("issuance")
  private OprcIssuance issuance = null;

  @JsonProperty("payment_suggestion")
  private OprcPaymentSuggestion paymentSuggestion = null;

  @JsonProperty("payment_total")
  private BigDecimal paymentTotal = null;

  @JsonProperty("payment_balance")
  private BigDecimal paymentBalance = null;

  @JsonProperty("payment_discounts")
  private BigDecimal paymentDiscounts = null;

  @JsonProperty("withholding_total")
  private BigDecimal withholdingTotal = null;

  @JsonProperty("overdue_charge")
  private BigDecimal overdueCharge = null;

  @JsonProperty("automatic_withholdings")
  @Valid
  private List<OprcAutomaticWithholding> automaticWithholdings = null;

  @JsonProperty("payment_currencies")
  @Valid
  private List<OprcPaymentCurrency> paymentCurrencies = null;

  @JsonProperty("payment_details")
  @Valid
  private List<OprcPaymentDetail> paymentDetails = null;

  @JsonProperty("payment_options")
  private OprcPaymentOptions paymentOptions = null;

  @JsonProperty("payment_options_by_currency")
  @Valid
  private Map<String, OprcPaymentOptions> paymentOptionsByCurrency = null;

  @JsonProperty("rows")
  @Valid
  private List<OprcPendingDocument> rows = null;

  public OprcPreviewResponse currencyId(Integer currencyId) {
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

  public OprcPreviewResponse currency(String currency) {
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

  public OprcPreviewResponse total(BigDecimal total) {
    this.total = total;
    return this;
  }

  /**
   * Get total
   * @return total
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getTotal() {
    return total;
  }

  public void setTotal(BigDecimal total) {
    this.total = total;
  }

  public OprcPreviewResponse receiptPos(OprcReceiptPos receiptPos) {
    this.receiptPos = receiptPos;
    return this;
  }

  /**
   * Get receiptPos
   * @return receiptPos
   **/
  @Schema(description = "")
  
    @Valid
    public OprcReceiptPos getReceiptPos() {
    return receiptPos;
  }

  public void setReceiptPos(OprcReceiptPos receiptPos) {
    this.receiptPos = receiptPos;
  }

  public OprcPreviewResponse grouping(OprcGroupingResult grouping) {
    this.grouping = grouping;
    return this;
  }

  /**
   * Get grouping
   * @return grouping
   **/
  @Schema(description = "")
  
    @Valid
    public OprcGroupingResult getGrouping() {
    return grouping;
  }

  public void setGrouping(OprcGroupingResult grouping) {
    this.grouping = grouping;
  }

  public OprcPreviewResponse documentExchangeRate(OprcDocumentExchangeRateResult documentExchangeRate) {
    this.documentExchangeRate = documentExchangeRate;
    return this;
  }

  /**
   * Get documentExchangeRate
   * @return documentExchangeRate
   **/
  @Schema(description = "")
  
    @Valid
    public OprcDocumentExchangeRateResult getDocumentExchangeRate() {
    return documentExchangeRate;
  }

  public void setDocumentExchangeRate(OprcDocumentExchangeRateResult documentExchangeRate) {
    this.documentExchangeRate = documentExchangeRate;
  }

  public OprcPreviewResponse exchangeDifference(BigDecimal exchangeDifference) {
    this.exchangeDifference = exchangeDifference;
    return this;
  }

  /**
   * Diferencia de cambio informativa calculada por CORE en moneda de compañía; no se emiten documentos ni asientos
   * @return exchangeDifference
   **/
  @Schema(description = "Diferencia de cambio informativa calculada por CORE en moneda de compañía; no se emiten documentos ni asientos")
  
    @Valid
    public BigDecimal getExchangeDifference() {
    return exchangeDifference;
  }

  public void setExchangeDifference(BigDecimal exchangeDifference) {
    this.exchangeDifference = exchangeDifference;
  }

  public OprcPreviewResponse exchangeOptions(OprcExchangeOptions exchangeOptions) {
    this.exchangeOptions = exchangeOptions;
    return this;
  }

  /**
   * Get exchangeOptions
   * @return exchangeOptions
   **/
  @Schema(description = "")
  
    @Valid
    public OprcExchangeOptions getExchangeOptions() {
    return exchangeOptions;
  }

  public void setExchangeOptions(OprcExchangeOptions exchangeOptions) {
    this.exchangeOptions = exchangeOptions;
  }

  public OprcPreviewResponse issuance(OprcIssuance issuance) {
    this.issuance = issuance;
    return this;
  }

  /**
   * Get issuance
   * @return issuance
   **/
  @Schema(description = "")
  
    @Valid
    public OprcIssuance getIssuance() {
    return issuance;
  }

  public void setIssuance(OprcIssuance issuance) {
    this.issuance = issuance;
  }

  public OprcPreviewResponse paymentSuggestion(OprcPaymentSuggestion paymentSuggestion) {
    this.paymentSuggestion = paymentSuggestion;
    return this;
  }

  /**
   * Get paymentSuggestion
   * @return paymentSuggestion
   **/
  @Schema(description = "")
  
    @Valid
    public OprcPaymentSuggestion getPaymentSuggestion() {
    return paymentSuggestion;
  }

  public void setPaymentSuggestion(OprcPaymentSuggestion paymentSuggestion) {
    this.paymentSuggestion = paymentSuggestion;
  }

  public OprcPreviewResponse paymentTotal(BigDecimal paymentTotal) {
    this.paymentTotal = paymentTotal;
    return this;
  }

  /**
   * Suma de medios calculada por CORE
   * @return paymentTotal
   **/
  @Schema(description = "Suma de medios calculada por CORE")
  
    @Valid
    public BigDecimal getPaymentTotal() {
    return paymentTotal;
  }

  public void setPaymentTotal(BigDecimal paymentTotal) {
    this.paymentTotal = paymentTotal;
  }

  public OprcPreviewResponse paymentBalance(BigDecimal paymentBalance) {
    this.paymentBalance = paymentBalance;
    return this;
  }

  /**
   * Saldo provisorio según CORE incluyendo las retenciones y descuentos aplicables
   * @return paymentBalance
   **/
  @Schema(description = "Saldo provisorio según CORE incluyendo las retenciones y descuentos aplicables")
  
    @Valid
    public BigDecimal getPaymentBalance() {
    return paymentBalance;
  }

  public void setPaymentBalance(BigDecimal paymentBalance) {
    this.paymentBalance = paymentBalance;
  }

  public OprcPreviewResponse paymentDiscounts(BigDecimal paymentDiscounts) {
    this.paymentDiscounts = paymentDiscounts;
    return this;
  }

  /**
   * Descuentos de RC; valor negativo indica recargo
   * @return paymentDiscounts
   **/
  @Schema(description = "Descuentos de RC; valor negativo indica recargo")
  
    @Valid
    public BigDecimal getPaymentDiscounts() {
    return paymentDiscounts;
  }

  public void setPaymentDiscounts(BigDecimal paymentDiscounts) {
    this.paymentDiscounts = paymentDiscounts;
  }

  public OprcPreviewResponse withholdingTotal(BigDecimal withholdingTotal) {
    this.withholdingTotal = withholdingTotal;
    return this;
  }

  /**
   * Total de retenciones calculadas o sufridas en moneda de compañía; no incluido en payment_total
   * @return withholdingTotal
   **/
  @Schema(description = "Total de retenciones calculadas o sufridas en moneda de compañía; no incluido en payment_total")
  
    @Valid
    public BigDecimal getWithholdingTotal() {
    return withholdingTotal;
  }

  public void setWithholdingTotal(BigDecimal withholdingTotal) {
    this.withholdingTotal = withholdingTotal;
  }

  public OprcPreviewResponse overdueCharge(BigDecimal overdueCharge) {
    this.overdueCharge = overdueCharge;
    return this;
  }

  /**
   * Sólo RC; cargo de organización por vencimiento incluido en total
   * @return overdueCharge
   **/
  @Schema(description = "Sólo RC; cargo de organización por vencimiento incluido en total")
  
    @Valid
    public BigDecimal getOverdueCharge() {
    return overdueCharge;
  }

  public void setOverdueCharge(BigDecimal overdueCharge) {
    this.overdueCharge = overdueCharge;
  }

  public OprcPreviewResponse automaticWithholdings(List<OprcAutomaticWithholding> automaticWithholdings) {
    this.automaticWithholdings = automaticWithholdings;
    return this;
  }

  public OprcPreviewResponse addAutomaticWithholdingsItem(OprcAutomaticWithholding automaticWithholdingsItem) {
    if (this.automaticWithholdings == null) {
      this.automaticWithholdings = new ArrayList<>();
    }
    this.automaticWithholdings.add(automaticWithholdingsItem);
    return this;
  }

  /**
   * Retenciones automáticas de OP normal, no editables; se recalculan por CORE.
   * @return automaticWithholdings
   **/
  @Schema(description = "Retenciones automáticas de OP normal, no editables; se recalculan por CORE.")
      @Valid
    public List<OprcAutomaticWithholding> getAutomaticWithholdings() {
    return automaticWithholdings;
  }

  public void setAutomaticWithholdings(List<OprcAutomaticWithholding> automaticWithholdings) {
    this.automaticWithholdings = automaticWithholdings;
  }

  public OprcPreviewResponse paymentCurrencies(List<OprcPaymentCurrency> paymentCurrencies) {
    this.paymentCurrencies = paymentCurrencies;
    return this;
  }

  public OprcPreviewResponse addPaymentCurrenciesItem(OprcPaymentCurrency paymentCurrenciesItem) {
    if (this.paymentCurrencies == null) {
      this.paymentCurrencies = new ArrayList<>();
    }
    this.paymentCurrencies.add(paymentCurrenciesItem);
    return this;
  }

  /**
   * Monedas autorizadas según CORE y tasa del día propuesta por CORE.
   * @return paymentCurrencies
   **/
  @Schema(description = "Monedas autorizadas según CORE y tasa del día propuesta por CORE.")
      @Valid
    public List<OprcPaymentCurrency> getPaymentCurrencies() {
    return paymentCurrencies;
  }

  public void setPaymentCurrencies(List<OprcPaymentCurrency> paymentCurrencies) {
    this.paymentCurrencies = paymentCurrencies;
  }

  public OprcPreviewResponse paymentDetails(List<OprcPaymentDetail> paymentDetails) {
    this.paymentDetails = paymentDetails;
    return this;
  }

  public OprcPreviewResponse addPaymentDetailsItem(OprcPaymentDetail paymentDetailsItem) {
    if (this.paymentDetails == null) {
      this.paymentDetails = new ArrayList<>();
    }
    this.paymentDetails.add(paymentDetailsItem);
    return this;
  }

  /**
   * Equivalentes de los medios aceptados por CORE en el mismo orden del request, incluyendo las retenciones sufridas.
   * @return paymentDetails
   **/
  @Schema(description = "Equivalentes de los medios aceptados por CORE en el mismo orden del request, incluyendo las retenciones sufridas.")
      @Valid
    public List<OprcPaymentDetail> getPaymentDetails() {
    return paymentDetails;
  }

  public void setPaymentDetails(List<OprcPaymentDetail> paymentDetails) {
    this.paymentDetails = paymentDetails;
  }

  public OprcPreviewResponse paymentOptions(OprcPaymentOptions paymentOptions) {
    this.paymentOptions = paymentOptions;
    return this;
  }

  /**
   * Get paymentOptions
   * @return paymentOptions
   **/
  @Schema(description = "")
  
    @Valid
    public OprcPaymentOptions getPaymentOptions() {
    return paymentOptions;
  }

  public void setPaymentOptions(OprcPaymentOptions paymentOptions) {
    this.paymentOptions = paymentOptions;
  }

  public OprcPreviewResponse paymentOptionsByCurrency(Map<String, OprcPaymentOptions> paymentOptionsByCurrency) {
    this.paymentOptionsByCurrency = paymentOptionsByCurrency;
    return this;
  }

  public OprcPreviewResponse putPaymentOptionsByCurrencyItem(String key, OprcPaymentOptions paymentOptionsByCurrencyItem) {
    if (this.paymentOptionsByCurrency == null) {
      this.paymentOptionsByCurrency = new HashMap<>();
    }
    this.paymentOptionsByCurrency.put(key, paymentOptionsByCurrencyItem);
    return this;
  }

  /**
   * Opciones de las monedas utilizadas por el editor y los medios de pago existentes, indexadas por ID de moneda.
   * @return paymentOptionsByCurrency
   **/
  @Schema(description = "Opciones de las monedas utilizadas por el editor y los medios de pago existentes, indexadas por ID de moneda.")
      @Valid
    public Map<String, OprcPaymentOptions> getPaymentOptionsByCurrency() {
    return paymentOptionsByCurrency;
  }

  public void setPaymentOptionsByCurrency(Map<String, OprcPaymentOptions> paymentOptionsByCurrency) {
    this.paymentOptionsByCurrency = paymentOptionsByCurrency;
  }

  public OprcPreviewResponse rows(List<OprcPendingDocument> rows) {
    this.rows = rows;
    return this;
  }

  public OprcPreviewResponse addRowsItem(OprcPendingDocument rowsItem) {
    if (this.rows == null) {
      this.rows = new ArrayList<>();
    }
    this.rows.add(rowsItem);
    return this;
  }

  /**
   * Get rows
   * @return rows
   **/
  @Schema(description = "")
      @Valid
    public List<OprcPendingDocument> getRows() {
    return rows;
  }

  public void setRows(List<OprcPendingDocument> rows) {
    this.rows = rows;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcPreviewResponse oprcPreviewResponse = (OprcPreviewResponse) o;
    return Objects.equals(this.currencyId, oprcPreviewResponse.currencyId) &&
        Objects.equals(this.currency, oprcPreviewResponse.currency) &&
        Objects.equals(this.total, oprcPreviewResponse.total) &&
        Objects.equals(this.receiptPos, oprcPreviewResponse.receiptPos) &&
        Objects.equals(this.grouping, oprcPreviewResponse.grouping) &&
        Objects.equals(this.documentExchangeRate, oprcPreviewResponse.documentExchangeRate) &&
        Objects.equals(this.exchangeDifference, oprcPreviewResponse.exchangeDifference) &&
        Objects.equals(this.exchangeOptions, oprcPreviewResponse.exchangeOptions) &&
        Objects.equals(this.issuance, oprcPreviewResponse.issuance) &&
        Objects.equals(this.paymentSuggestion, oprcPreviewResponse.paymentSuggestion) &&
        Objects.equals(this.paymentTotal, oprcPreviewResponse.paymentTotal) &&
        Objects.equals(this.paymentBalance, oprcPreviewResponse.paymentBalance) &&
        Objects.equals(this.paymentDiscounts, oprcPreviewResponse.paymentDiscounts) &&
        Objects.equals(this.withholdingTotal, oprcPreviewResponse.withholdingTotal) &&
        Objects.equals(this.overdueCharge, oprcPreviewResponse.overdueCharge) &&
        Objects.equals(this.automaticWithholdings, oprcPreviewResponse.automaticWithholdings) &&
        Objects.equals(this.paymentCurrencies, oprcPreviewResponse.paymentCurrencies) &&
        Objects.equals(this.paymentDetails, oprcPreviewResponse.paymentDetails) &&
        Objects.equals(this.paymentOptions, oprcPreviewResponse.paymentOptions) &&
        Objects.equals(this.paymentOptionsByCurrency, oprcPreviewResponse.paymentOptionsByCurrency) &&
        Objects.equals(this.rows, oprcPreviewResponse.rows);
  }

  @Override
  public int hashCode() {
    return Objects.hash(currencyId, currency, total, receiptPos, grouping, documentExchangeRate, exchangeDifference, exchangeOptions, issuance, paymentSuggestion, paymentTotal, paymentBalance, paymentDiscounts, withholdingTotal, overdueCharge, automaticWithholdings, paymentCurrencies, paymentDetails, paymentOptions, paymentOptionsByCurrency, rows);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcPreviewResponse {\n");
    
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    currency: ").append(toIndentedString(currency)).append("\n");
    sb.append("    total: ").append(toIndentedString(total)).append("\n");
    sb.append("    receiptPos: ").append(toIndentedString(receiptPos)).append("\n");
    sb.append("    grouping: ").append(toIndentedString(grouping)).append("\n");
    sb.append("    documentExchangeRate: ").append(toIndentedString(documentExchangeRate)).append("\n");
    sb.append("    exchangeDifference: ").append(toIndentedString(exchangeDifference)).append("\n");
    sb.append("    exchangeOptions: ").append(toIndentedString(exchangeOptions)).append("\n");
    sb.append("    issuance: ").append(toIndentedString(issuance)).append("\n");
    sb.append("    paymentSuggestion: ").append(toIndentedString(paymentSuggestion)).append("\n");
    sb.append("    paymentTotal: ").append(toIndentedString(paymentTotal)).append("\n");
    sb.append("    paymentBalance: ").append(toIndentedString(paymentBalance)).append("\n");
    sb.append("    paymentDiscounts: ").append(toIndentedString(paymentDiscounts)).append("\n");
    sb.append("    withholdingTotal: ").append(toIndentedString(withholdingTotal)).append("\n");
    sb.append("    overdueCharge: ").append(toIndentedString(overdueCharge)).append("\n");
    sb.append("    automaticWithholdings: ").append(toIndentedString(automaticWithholdings)).append("\n");
    sb.append("    paymentCurrencies: ").append(toIndentedString(paymentCurrencies)).append("\n");
    sb.append("    paymentDetails: ").append(toIndentedString(paymentDetails)).append("\n");
    sb.append("    paymentOptions: ").append(toIndentedString(paymentOptions)).append("\n");
    sb.append("    paymentOptionsByCurrency: ").append(toIndentedString(paymentOptionsByCurrency)).append("\n");
    sb.append("    rows: ").append(toIndentedString(rows)).append("\n");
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
