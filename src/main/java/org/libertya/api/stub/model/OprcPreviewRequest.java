package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.OprcDocumentExchangeRateRequest;
import org.libertya.api.stub.model.OprcExchangeResolution;
import org.libertya.api.stub.model.OprcGroupingRequest;
import org.libertya.api.stub.model.OprcPaymentMedium;
import org.libertya.api.stub.model.OprcSelection;
import org.libertya.api.stub.model.OprcSuggestPayment;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcPreviewRequest
 */
@Validated



public class OprcPreviewRequest   {
  @JsonProperty("partner_id")
  private Integer partnerId = null;

  @JsonProperty("date")
  private LocalDate date = null;

  @JsonProperty("all_invoices")
  private Boolean allInvoices = true;

  @JsonProperty("org_id")
  private Integer orgId = null;

  @JsonProperty("document_type_id")
  private Integer documentTypeId = null;

  @JsonProperty("description")
  private String description = null;

  @JsonProperty("payment_rule")
  private String paymentRule = null;

  @JsonProperty("due_date")
  private LocalDate dueDate = null;

  @JsonProperty("advance")
  private Boolean advance = false;

  @JsonProperty("advance_amount")
  private BigDecimal advanceAmount = new BigDecimal(0);

  @JsonProperty("receipt_pos")
  private Integer receiptPos = null;

  @JsonProperty("grouping")
  private OprcGroupingRequest grouping = null;

  @JsonProperty("selections")
  @Valid
  private List<OprcSelection> selections = null;

  @JsonProperty("campaign_id")
  private Integer campaignId = null;

  @JsonProperty("project_id")
  private Integer projectId = null;

  @JsonProperty("document_exchange_rate")
  private OprcDocumentExchangeRateRequest documentExchangeRate = null;

  @JsonProperty("payment_currency_id")
  private Integer paymentCurrencyId = null;

  @JsonProperty("exchange_resolution")
  private OprcExchangeResolution exchangeResolution = null;

  @JsonProperty("suggest_payment")
  private OprcSuggestPayment suggestPayment = null;

  @JsonProperty("payment_media")
  @Valid
  private List<OprcPaymentMedium> paymentMedia = null;

  public OprcPreviewRequest partnerId(Integer partnerId) {
    this.partnerId = partnerId;
    return this;
  }

  /**
   * Get partnerId
   * @return partnerId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getPartnerId() {
    return partnerId;
  }

  public void setPartnerId(Integer partnerId) {
    this.partnerId = partnerId;
  }

  public OprcPreviewRequest date(LocalDate date) {
    this.date = date;
    return this;
  }

  /**
   * Get date
   * @return date
   **/
  @Schema(required = true, description = "")
      @NotNull

    @Valid
    public LocalDate getDate() {
    return date;
  }

  public void setDate(LocalDate date) {
    this.date = date;
  }

  public OprcPreviewRequest allInvoices(Boolean allInvoices) {
    this.allInvoices = allInvoices;
    return this;
  }

  /**
   * Get allInvoices
   * @return allInvoices
   **/
  @Schema(description = "")
  
    public Boolean isAllInvoices() {
    return allInvoices;
  }

  public void setAllInvoices(Boolean allInvoices) {
    this.allInvoices = allInvoices;
  }

  public OprcPreviewRequest orgId(Integer orgId) {
    this.orgId = orgId;
    return this;
  }

  /**
   * Organización activa autorizada de la compañía; por defecto la del token
   * @return orgId
   **/
  @Schema(description = "Organización activa autorizada de la compañía; por defecto la del token")
  
    public Integer getOrgId() {
    return orgId;
  }

  public void setOrgId(Integer orgId) {
    this.orgId = orgId;
  }

  public OprcPreviewRequest documentTypeId(Integer documentTypeId) {
    this.documentTypeId = documentTypeId;
    return this;
  }

  /**
   * Tipo de documento admitido por CORE
   * @return documentTypeId
   **/
  @Schema(description = "Tipo de documento admitido por CORE")
  
    public Integer getDocumentTypeId() {
    return documentTypeId;
  }

  public void setDocumentTypeId(Integer documentTypeId) {
    this.documentTypeId = documentTypeId;
  }

  public OprcPreviewRequest description(String description) {
    this.description = description;
    return this;
  }

  /**
   * Get description
   * @return description
   **/
  @Schema(description = "")
  
  @Size(max=2000)   public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public OprcPreviewRequest paymentRule(String paymentRule) {
    this.paymentRule = paymentRule;
    return this;
  }

  /**
   * Condición disponible en el modelo CORE
   * @return paymentRule
   **/
  @Schema(description = "Condición disponible en el modelo CORE")
  
    public String getPaymentRule() {
    return paymentRule;
  }

  public void setPaymentRule(String paymentRule) {
    this.paymentRule = paymentRule;
  }

  public OprcPreviewRequest dueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
    return this;
  }

  /**
   * Fecha de corte; en RC coincide con fecha de operación
   * @return dueDate
   **/
  @Schema(description = "Fecha de corte; en RC coincide con fecha de operación")
  
    @Valid
    public LocalDate getDueDate() {
    return dueDate;
  }

  public void setDueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
  }

  public OprcPreviewRequest advance(Boolean advance) {
    this.advance = advance;
    return this;
  }

  /**
   * Get advance
   * @return advance
   **/
  @Schema(description = "")
  
    public Boolean isAdvance() {
    return advance;
  }

  public void setAdvance(Boolean advance) {
    this.advance = advance;
  }

  public OprcPreviewRequest advanceAmount(BigDecimal advanceAmount) {
    this.advanceAmount = advanceAmount;
    return this;
  }

  /**
   * Importe adelantado en moneda de la compañía
   * @return advanceAmount
   **/
  @Schema(description = "Importe adelantado en moneda de la compañía")
  
    @Valid
    public BigDecimal getAdvanceAmount() {
    return advanceAmount;
  }

  public void setAdvanceAmount(BigDecimal advanceAmount) {
    this.advanceAmount = advanceAmount;
  }

  public OprcPreviewRequest receiptPos(Integer receiptPos) {
    this.receiptPos = receiptPos;
    return this;
  }

  /**
   * Punto de venta manual de RC con locale fiscal activo, sólo si CORE no puede determinarlo automáticamente.
   * minimum: 1
   * @return receiptPos
   **/
  @Schema(description = "Punto de venta manual de RC con locale fiscal activo, sólo si CORE no puede determinarlo automáticamente.")
  
  @Min(1)  public Integer getReceiptPos() {
    return receiptPos;
  }

  public void setReceiptPos(Integer receiptPos) {
    this.receiptPos = receiptPos;
  }

  public OprcPreviewRequest grouping(OprcGroupingRequest grouping) {
    this.grouping = grouping;
    return this;
  }

  /**
   * Get grouping
   * @return grouping
   **/
  @Schema(description = "")
  
    @Valid
    public OprcGroupingRequest getGrouping() {
    return grouping;
  }

  public void setGrouping(OprcGroupingRequest grouping) {
    this.grouping = grouping;
  }

  public OprcPreviewRequest selections(List<OprcSelection> selections) {
    this.selections = selections;
    return this;
  }

  public OprcPreviewRequest addSelectionsItem(OprcSelection selectionsItem) {
    if (this.selections == null) {
      this.selections = new ArrayList<>();
    }
    this.selections.add(selectionsItem);
    return this;
  }

  /**
   * Get selections
   * @return selections
   **/
  @Schema(description = "")
      @Valid
    public List<OprcSelection> getSelections() {
    return selections;
  }

  public void setSelections(List<OprcSelection> selections) {
    this.selections = selections;
  }

  public OprcPreviewRequest campaignId(Integer campaignId) {
    this.campaignId = campaignId;
    return this;
  }

  /**
   * Campaña opcional de la operación; requiere dimensión activa y payment_media
   * @return campaignId
   **/
  @Schema(description = "Campaña opcional de la operación; requiere dimensión activa y payment_media")
  
    public Integer getCampaignId() {
    return campaignId;
  }

  public void setCampaignId(Integer campaignId) {
    this.campaignId = campaignId;
  }

  public OprcPreviewRequest projectId(Integer projectId) {
    this.projectId = projectId;
    return this;
  }

  /**
   * Proyecto opcional de la operación; requiere dimensión activa y payment_media
   * @return projectId
   **/
  @Schema(description = "Proyecto opcional de la operación; requiere dimensión activa y payment_media")
  
    public Integer getProjectId() {
    return projectId;
  }

  public void setProjectId(Integer projectId) {
    this.projectId = projectId;
  }

  public OprcPreviewRequest documentExchangeRate(OprcDocumentExchangeRateRequest documentExchangeRate) {
    this.documentExchangeRate = documentExchangeRate;
    return this;
  }

  /**
   * Get documentExchangeRate
   * @return documentExchangeRate
   **/
  @Schema(description = "")
  
    @Valid
    public OprcDocumentExchangeRateRequest getDocumentExchangeRate() {
    return documentExchangeRate;
  }

  public void setDocumentExchangeRate(OprcDocumentExchangeRateRequest documentExchangeRate) {
    this.documentExchangeRate = documentExchangeRate;
  }

  public OprcPreviewRequest paymentCurrencyId(Integer paymentCurrencyId) {
    this.paymentCurrencyId = paymentCurrencyId;
    return this;
  }

  /**
   * Moneda del editor de medios; por defecto la moneda de compañía. No altera los medios ya cargados.
   * @return paymentCurrencyId
   **/
  @Schema(description = "Moneda del editor de medios; por defecto la moneda de compañía. No altera los medios ya cargados.")
  
    public Integer getPaymentCurrencyId() {
    return paymentCurrencyId;
  }

  public void setPaymentCurrencyId(Integer paymentCurrencyId) {
    this.paymentCurrencyId = paymentCurrencyId;
  }

  public OprcPreviewRequest exchangeResolution(OprcExchangeResolution exchangeResolution) {
    this.exchangeResolution = exchangeResolution;
    return this;
  }

  /**
   * Get exchangeResolution
   * @return exchangeResolution
   **/
  @Schema(description = "")
  
    @Valid
    public OprcExchangeResolution getExchangeResolution() {
    return exchangeResolution;
  }

  public void setExchangeResolution(OprcExchangeResolution exchangeResolution) {
    this.exchangeResolution = exchangeResolution;
  }

  public OprcPreviewRequest suggestPayment(OprcSuggestPayment suggestPayment) {
    this.suggestPayment = suggestPayment;
    return this;
  }

  /**
   * Get suggestPayment
   * @return suggestPayment
   **/
  @Schema(description = "")
  
    @Valid
    public OprcSuggestPayment getSuggestPayment() {
    return suggestPayment;
  }

  public void setSuggestPayment(OprcSuggestPayment suggestPayment) {
    this.suggestPayment = suggestPayment;
  }

  public OprcPreviewRequest paymentMedia(List<OprcPaymentMedium> paymentMedia) {
    this.paymentMedia = paymentMedia;
    return this;
  }

  public OprcPreviewRequest addPaymentMediaItem(OprcPaymentMedium paymentMediaItem) {
    if (this.paymentMedia == null) {
      this.paymentMedia = new ArrayList<>();
    }
    this.paymentMedia.add(paymentMediaItem);
    return this;
  }

  /**
   * Omitir para conservar la consulta original; enviar [] para recuperar las opciones de pago. Cada medio puede indicar su moneda; si se omite se conserva la moneda de compañía. Sin persistencia. 
   * @return paymentMedia
   **/
  @Schema(description = "Omitir para conservar la consulta original; enviar [] para recuperar las opciones de pago. Cada medio puede indicar su moneda; si se omite se conserva la moneda de compañía. Sin persistencia. ")
      @Valid
  @Size(max=100)   public List<OprcPaymentMedium> getPaymentMedia() {
    return paymentMedia;
  }

  public void setPaymentMedia(List<OprcPaymentMedium> paymentMedia) {
    this.paymentMedia = paymentMedia;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcPreviewRequest oprcPreviewRequest = (OprcPreviewRequest) o;
    return Objects.equals(this.partnerId, oprcPreviewRequest.partnerId) &&
        Objects.equals(this.date, oprcPreviewRequest.date) &&
        Objects.equals(this.allInvoices, oprcPreviewRequest.allInvoices) &&
        Objects.equals(this.orgId, oprcPreviewRequest.orgId) &&
        Objects.equals(this.documentTypeId, oprcPreviewRequest.documentTypeId) &&
        Objects.equals(this.description, oprcPreviewRequest.description) &&
        Objects.equals(this.paymentRule, oprcPreviewRequest.paymentRule) &&
        Objects.equals(this.dueDate, oprcPreviewRequest.dueDate) &&
        Objects.equals(this.advance, oprcPreviewRequest.advance) &&
        Objects.equals(this.advanceAmount, oprcPreviewRequest.advanceAmount) &&
        Objects.equals(this.receiptPos, oprcPreviewRequest.receiptPos) &&
        Objects.equals(this.grouping, oprcPreviewRequest.grouping) &&
        Objects.equals(this.selections, oprcPreviewRequest.selections) &&
        Objects.equals(this.campaignId, oprcPreviewRequest.campaignId) &&
        Objects.equals(this.projectId, oprcPreviewRequest.projectId) &&
        Objects.equals(this.documentExchangeRate, oprcPreviewRequest.documentExchangeRate) &&
        Objects.equals(this.paymentCurrencyId, oprcPreviewRequest.paymentCurrencyId) &&
        Objects.equals(this.exchangeResolution, oprcPreviewRequest.exchangeResolution) &&
        Objects.equals(this.suggestPayment, oprcPreviewRequest.suggestPayment) &&
        Objects.equals(this.paymentMedia, oprcPreviewRequest.paymentMedia);
  }

  @Override
  public int hashCode() {
    return Objects.hash(partnerId, date, allInvoices, orgId, documentTypeId, description, paymentRule, dueDate, advance, advanceAmount, receiptPos, grouping, selections, campaignId, projectId, documentExchangeRate, paymentCurrencyId, exchangeResolution, suggestPayment, paymentMedia);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcPreviewRequest {\n");
    
    sb.append("    partnerId: ").append(toIndentedString(partnerId)).append("\n");
    sb.append("    date: ").append(toIndentedString(date)).append("\n");
    sb.append("    allInvoices: ").append(toIndentedString(allInvoices)).append("\n");
    sb.append("    orgId: ").append(toIndentedString(orgId)).append("\n");
    sb.append("    documentTypeId: ").append(toIndentedString(documentTypeId)).append("\n");
    sb.append("    description: ").append(toIndentedString(description)).append("\n");
    sb.append("    paymentRule: ").append(toIndentedString(paymentRule)).append("\n");
    sb.append("    dueDate: ").append(toIndentedString(dueDate)).append("\n");
    sb.append("    advance: ").append(toIndentedString(advance)).append("\n");
    sb.append("    advanceAmount: ").append(toIndentedString(advanceAmount)).append("\n");
    sb.append("    receiptPos: ").append(toIndentedString(receiptPos)).append("\n");
    sb.append("    grouping: ").append(toIndentedString(grouping)).append("\n");
    sb.append("    selections: ").append(toIndentedString(selections)).append("\n");
    sb.append("    campaignId: ").append(toIndentedString(campaignId)).append("\n");
    sb.append("    projectId: ").append(toIndentedString(projectId)).append("\n");
    sb.append("    documentExchangeRate: ").append(toIndentedString(documentExchangeRate)).append("\n");
    sb.append("    paymentCurrencyId: ").append(toIndentedString(paymentCurrencyId)).append("\n");
    sb.append("    exchangeResolution: ").append(toIndentedString(exchangeResolution)).append("\n");
    sb.append("    suggestPayment: ").append(toIndentedString(suggestPayment)).append("\n");
    sb.append("    paymentMedia: ").append(toIndentedString(paymentMedia)).append("\n");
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
