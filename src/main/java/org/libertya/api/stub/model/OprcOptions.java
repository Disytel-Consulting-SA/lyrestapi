package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.OprcDocumentTypeOption;
import org.libertya.api.stub.model.OprcIdNameOption;
import org.libertya.api.stub.model.OprcValueNameOption;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcOptions
 */
@Validated



public class OprcOptions   {
  @JsonProperty("org_id")
  private Integer orgId = null;

  @JsonProperty("organizations")
  @Valid
  private List<OprcIdNameOption> organizations = null;

  @JsonProperty("document_types")
  @Valid
  private List<OprcDocumentTypeOption> documentTypes = null;

  @JsonProperty("default_document_type_id")
  private Integer defaultDocumentTypeId = null;

  @JsonProperty("payment_rules")
  @Valid
  private List<OprcValueNameOption> paymentRules = null;

  @JsonProperty("default_payment_rule")
  private String defaultPaymentRule = null;

  @JsonProperty("currency_id")
  private Integer currencyId = null;

  @JsonProperty("currency")
  private String currency = null;

  @JsonProperty("independent_due_date")
  private Boolean independentDueDate = null;

  public OprcOptions orgId(Integer orgId) {
    this.orgId = orgId;
    return this;
  }

  /**
   * Get orgId
   * @return orgId
   **/
  @Schema(description = "")
  
    public Integer getOrgId() {
    return orgId;
  }

  public void setOrgId(Integer orgId) {
    this.orgId = orgId;
  }

  public OprcOptions organizations(List<OprcIdNameOption> organizations) {
    this.organizations = organizations;
    return this;
  }

  public OprcOptions addOrganizationsItem(OprcIdNameOption organizationsItem) {
    if (this.organizations == null) {
      this.organizations = new ArrayList<>();
    }
    this.organizations.add(organizationsItem);
    return this;
  }

  /**
   * Get organizations
   * @return organizations
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getOrganizations() {
    return organizations;
  }

  public void setOrganizations(List<OprcIdNameOption> organizations) {
    this.organizations = organizations;
  }

  public OprcOptions documentTypes(List<OprcDocumentTypeOption> documentTypes) {
    this.documentTypes = documentTypes;
    return this;
  }

  public OprcOptions addDocumentTypesItem(OprcDocumentTypeOption documentTypesItem) {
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
    public List<OprcDocumentTypeOption> getDocumentTypes() {
    return documentTypes;
  }

  public void setDocumentTypes(List<OprcDocumentTypeOption> documentTypes) {
    this.documentTypes = documentTypes;
  }

  public OprcOptions defaultDocumentTypeId(Integer defaultDocumentTypeId) {
    this.defaultDocumentTypeId = defaultDocumentTypeId;
    return this;
  }

  /**
   * Get defaultDocumentTypeId
   * @return defaultDocumentTypeId
   **/
  @Schema(description = "")
  
    public Integer getDefaultDocumentTypeId() {
    return defaultDocumentTypeId;
  }

  public void setDefaultDocumentTypeId(Integer defaultDocumentTypeId) {
    this.defaultDocumentTypeId = defaultDocumentTypeId;
  }

  public OprcOptions paymentRules(List<OprcValueNameOption> paymentRules) {
    this.paymentRules = paymentRules;
    return this;
  }

  public OprcOptions addPaymentRulesItem(OprcValueNameOption paymentRulesItem) {
    if (this.paymentRules == null) {
      this.paymentRules = new ArrayList<>();
    }
    this.paymentRules.add(paymentRulesItem);
    return this;
  }

  /**
   * Get paymentRules
   * @return paymentRules
   **/
  @Schema(description = "")
      @Valid
    public List<OprcValueNameOption> getPaymentRules() {
    return paymentRules;
  }

  public void setPaymentRules(List<OprcValueNameOption> paymentRules) {
    this.paymentRules = paymentRules;
  }

  public OprcOptions defaultPaymentRule(String defaultPaymentRule) {
    this.defaultPaymentRule = defaultPaymentRule;
    return this;
  }

  /**
   * Get defaultPaymentRule
   * @return defaultPaymentRule
   **/
  @Schema(description = "")
  
    public String getDefaultPaymentRule() {
    return defaultPaymentRule;
  }

  public void setDefaultPaymentRule(String defaultPaymentRule) {
    this.defaultPaymentRule = defaultPaymentRule;
  }

  public OprcOptions currencyId(Integer currencyId) {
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

  public OprcOptions currency(String currency) {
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

  public OprcOptions independentDueDate(Boolean independentDueDate) {
    this.independentDueDate = independentDueDate;
    return this;
  }

  /**
   * Get independentDueDate
   * @return independentDueDate
   **/
  @Schema(description = "")
  
    public Boolean isIndependentDueDate() {
    return independentDueDate;
  }

  public void setIndependentDueDate(Boolean independentDueDate) {
    this.independentDueDate = independentDueDate;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcOptions oprcOptions = (OprcOptions) o;
    return Objects.equals(this.orgId, oprcOptions.orgId) &&
        Objects.equals(this.organizations, oprcOptions.organizations) &&
        Objects.equals(this.documentTypes, oprcOptions.documentTypes) &&
        Objects.equals(this.defaultDocumentTypeId, oprcOptions.defaultDocumentTypeId) &&
        Objects.equals(this.paymentRules, oprcOptions.paymentRules) &&
        Objects.equals(this.defaultPaymentRule, oprcOptions.defaultPaymentRule) &&
        Objects.equals(this.currencyId, oprcOptions.currencyId) &&
        Objects.equals(this.currency, oprcOptions.currency) &&
        Objects.equals(this.independentDueDate, oprcOptions.independentDueDate);
  }

  @Override
  public int hashCode() {
    return Objects.hash(orgId, organizations, documentTypes, defaultDocumentTypeId, paymentRules, defaultPaymentRule, currencyId, currency, independentDueDate);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcOptions {\n");
    
    sb.append("    orgId: ").append(toIndentedString(orgId)).append("\n");
    sb.append("    organizations: ").append(toIndentedString(organizations)).append("\n");
    sb.append("    documentTypes: ").append(toIndentedString(documentTypes)).append("\n");
    sb.append("    defaultDocumentTypeId: ").append(toIndentedString(defaultDocumentTypeId)).append("\n");
    sb.append("    paymentRules: ").append(toIndentedString(paymentRules)).append("\n");
    sb.append("    defaultPaymentRule: ").append(toIndentedString(defaultPaymentRule)).append("\n");
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    currency: ").append(toIndentedString(currency)).append("\n");
    sb.append("    independentDueDate: ").append(toIndentedString(independentDueDate)).append("\n");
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
