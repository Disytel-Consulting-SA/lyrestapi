package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.OprcIdNameOption;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcExchangeOptions
 */
@Validated



public class OprcExchangeOptions   {
  @JsonProperty("required")
  private Boolean required = null;

  @JsonProperty("confirmed")
  private Boolean confirmed = null;

  @JsonProperty("amount")
  private BigDecimal amount = null;

  @JsonProperty("percent")
  private BigDecimal percent = null;

  @JsonProperty("amount_limit")
  private BigDecimal amountLimit = null;

  @JsonProperty("percent_limit")
  private BigDecimal percentLimit = null;

  @JsonProperty("suggested_emit")
  private Boolean suggestedEmit = null;

  @JsonProperty("emit")
  private Boolean emit = null;

  @JsonProperty("include")
  private Boolean include = null;

  @JsonProperty("document_type_id")
  private Integer documentTypeId = null;

  @JsonProperty("document_types")
  @Valid
  private List<OprcIdNameOption> documentTypes = null;

  public OprcExchangeOptions required(Boolean required) {
    this.required = required;
    return this;
  }

  /**
   * Get required
   * @return required
   **/
  @Schema(description = "")
  
    public Boolean isRequired() {
    return required;
  }

  public void setRequired(Boolean required) {
    this.required = required;
  }

  public OprcExchangeOptions confirmed(Boolean confirmed) {
    this.confirmed = confirmed;
    return this;
  }

  /**
   * Get confirmed
   * @return confirmed
   **/
  @Schema(description = "")
  
    public Boolean isConfirmed() {
    return confirmed;
  }

  public void setConfirmed(Boolean confirmed) {
    this.confirmed = confirmed;
  }

  public OprcExchangeOptions amount(BigDecimal amount) {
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

  public OprcExchangeOptions percent(BigDecimal percent) {
    this.percent = percent;
    return this;
  }

  /**
   * Get percent
   * @return percent
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getPercent() {
    return percent;
  }

  public void setPercent(BigDecimal percent) {
    this.percent = percent;
  }

  public OprcExchangeOptions amountLimit(BigDecimal amountLimit) {
    this.amountLimit = amountLimit;
    return this;
  }

  /**
   * Get amountLimit
   * @return amountLimit
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getAmountLimit() {
    return amountLimit;
  }

  public void setAmountLimit(BigDecimal amountLimit) {
    this.amountLimit = amountLimit;
  }

  public OprcExchangeOptions percentLimit(BigDecimal percentLimit) {
    this.percentLimit = percentLimit;
    return this;
  }

  /**
   * Get percentLimit
   * @return percentLimit
   **/
  @Schema(description = "")
  
    @Valid
    public BigDecimal getPercentLimit() {
    return percentLimit;
  }

  public void setPercentLimit(BigDecimal percentLimit) {
    this.percentLimit = percentLimit;
  }

  public OprcExchangeOptions suggestedEmit(Boolean suggestedEmit) {
    this.suggestedEmit = suggestedEmit;
    return this;
  }

  /**
   * Get suggestedEmit
   * @return suggestedEmit
   **/
  @Schema(description = "")
  
    public Boolean isSuggestedEmit() {
    return suggestedEmit;
  }

  public void setSuggestedEmit(Boolean suggestedEmit) {
    this.suggestedEmit = suggestedEmit;
  }

  public OprcExchangeOptions emit(Boolean emit) {
    this.emit = emit;
    return this;
  }

  /**
   * Get emit
   * @return emit
   **/
  @Schema(description = "")
  
    public Boolean isEmit() {
    return emit;
  }

  public void setEmit(Boolean emit) {
    this.emit = emit;
  }

  public OprcExchangeOptions include(Boolean include) {
    this.include = include;
    return this;
  }

  /**
   * Get include
   * @return include
   **/
  @Schema(description = "")
  
    public Boolean isInclude() {
    return include;
  }

  public void setInclude(Boolean include) {
    this.include = include;
  }

  public OprcExchangeOptions documentTypeId(Integer documentTypeId) {
    this.documentTypeId = documentTypeId;
    return this;
  }

  /**
   * Get documentTypeId
   * @return documentTypeId
   **/
  @Schema(description = "")
  
    public Integer getDocumentTypeId() {
    return documentTypeId;
  }

  public void setDocumentTypeId(Integer documentTypeId) {
    this.documentTypeId = documentTypeId;
  }

  public OprcExchangeOptions documentTypes(List<OprcIdNameOption> documentTypes) {
    this.documentTypes = documentTypes;
    return this;
  }

  public OprcExchangeOptions addDocumentTypesItem(OprcIdNameOption documentTypesItem) {
    if (this.documentTypes == null) {
      this.documentTypes = new ArrayList<>();
    }
    this.documentTypes.add(documentTypesItem);
    return this;
  }

  /**
   * Get documentTypes
   * @return documentTypes
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getDocumentTypes() {
    return documentTypes;
  }

  public void setDocumentTypes(List<OprcIdNameOption> documentTypes) {
    this.documentTypes = documentTypes;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcExchangeOptions oprcExchangeOptions = (OprcExchangeOptions) o;
    return Objects.equals(this.required, oprcExchangeOptions.required) &&
        Objects.equals(this.confirmed, oprcExchangeOptions.confirmed) &&
        Objects.equals(this.amount, oprcExchangeOptions.amount) &&
        Objects.equals(this.percent, oprcExchangeOptions.percent) &&
        Objects.equals(this.amountLimit, oprcExchangeOptions.amountLimit) &&
        Objects.equals(this.percentLimit, oprcExchangeOptions.percentLimit) &&
        Objects.equals(this.suggestedEmit, oprcExchangeOptions.suggestedEmit) &&
        Objects.equals(this.emit, oprcExchangeOptions.emit) &&
        Objects.equals(this.include, oprcExchangeOptions.include) &&
        Objects.equals(this.documentTypeId, oprcExchangeOptions.documentTypeId) &&
        Objects.equals(this.documentTypes, oprcExchangeOptions.documentTypes);
  }

  @Override
  public int hashCode() {
    return Objects.hash(required, confirmed, amount, percent, amountLimit, percentLimit, suggestedEmit, emit, include, documentTypeId, documentTypes);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcExchangeOptions {\n");
    
    sb.append("    required: ").append(toIndentedString(required)).append("\n");
    sb.append("    confirmed: ").append(toIndentedString(confirmed)).append("\n");
    sb.append("    amount: ").append(toIndentedString(amount)).append("\n");
    sb.append("    percent: ").append(toIndentedString(percent)).append("\n");
    sb.append("    amountLimit: ").append(toIndentedString(amountLimit)).append("\n");
    sb.append("    percentLimit: ").append(toIndentedString(percentLimit)).append("\n");
    sb.append("    suggestedEmit: ").append(toIndentedString(suggestedEmit)).append("\n");
    sb.append("    emit: ").append(toIndentedString(emit)).append("\n");
    sb.append("    include: ").append(toIndentedString(include)).append("\n");
    sb.append("    documentTypeId: ").append(toIndentedString(documentTypeId)).append("\n");
    sb.append("    documentTypes: ").append(toIndentedString(documentTypes)).append("\n");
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
