package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.OprcCardPlan;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcCardMedium
 */
@Validated



public class OprcCardMedium   {
  @JsonProperty("id")
  private Integer id = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("financial_entity_id")
  private Integer financialEntityId = null;

  @JsonProperty("financial_entity_name")
  private String financialEntityName = null;

  @JsonProperty("bank_code")
  private String bankCode = null;

  @JsonProperty("plans")
  @Valid
  private List<OprcCardPlan> plans = null;

  public OprcCardMedium id(Integer id) {
    this.id = id;
    return this;
  }

  /**
   * Get id
   * @return id
   **/
  @Schema(description = "")
  
    public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public OprcCardMedium name(String name) {
    this.name = name;
    return this;
  }

  /**
   * Get name
   * @return name
   **/
  @Schema(description = "")
  
    public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public OprcCardMedium financialEntityId(Integer financialEntityId) {
    this.financialEntityId = financialEntityId;
    return this;
  }

  /**
   * Get financialEntityId
   * @return financialEntityId
   **/
  @Schema(description = "")
  
    public Integer getFinancialEntityId() {
    return financialEntityId;
  }

  public void setFinancialEntityId(Integer financialEntityId) {
    this.financialEntityId = financialEntityId;
  }

  public OprcCardMedium financialEntityName(String financialEntityName) {
    this.financialEntityName = financialEntityName;
    return this;
  }

  /**
   * Get financialEntityName
   * @return financialEntityName
   **/
  @Schema(description = "")
  
    public String getFinancialEntityName() {
    return financialEntityName;
  }

  public void setFinancialEntityName(String financialEntityName) {
    this.financialEntityName = financialEntityName;
  }

  public OprcCardMedium bankCode(String bankCode) {
    this.bankCode = bankCode;
    return this;
  }

  /**
   * Get bankCode
   * @return bankCode
   **/
  @Schema(description = "")
  
    public String getBankCode() {
    return bankCode;
  }

  public void setBankCode(String bankCode) {
    this.bankCode = bankCode;
  }

  public OprcCardMedium plans(List<OprcCardPlan> plans) {
    this.plans = plans;
    return this;
  }

  public OprcCardMedium addPlansItem(OprcCardPlan plansItem) {
    if (this.plans == null) {
      this.plans = new ArrayList<>();
    }
    this.plans.add(plansItem);
    return this;
  }

  /**
   * Get plans
   * @return plans
   **/
  @Schema(description = "")
      @Valid
    public List<OprcCardPlan> getPlans() {
    return plans;
  }

  public void setPlans(List<OprcCardPlan> plans) {
    this.plans = plans;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcCardMedium oprcCardMedium = (OprcCardMedium) o;
    return Objects.equals(this.id, oprcCardMedium.id) &&
        Objects.equals(this.name, oprcCardMedium.name) &&
        Objects.equals(this.financialEntityId, oprcCardMedium.financialEntityId) &&
        Objects.equals(this.financialEntityName, oprcCardMedium.financialEntityName) &&
        Objects.equals(this.bankCode, oprcCardMedium.bankCode) &&
        Objects.equals(this.plans, oprcCardMedium.plans);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, financialEntityId, financialEntityName, bankCode, plans);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcCardMedium {\n");
    
    sb.append("    id: ").append(toIndentedString(id)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    financialEntityId: ").append(toIndentedString(financialEntityId)).append("\n");
    sb.append("    financialEntityName: ").append(toIndentedString(financialEntityName)).append("\n");
    sb.append("    bankCode: ").append(toIndentedString(bankCode)).append("\n");
    sb.append("    plans: ").append(toIndentedString(plans)).append("\n");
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
