package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcCheckMedium
 */
@Validated



public class OprcCheckMedium   {
  @JsonProperty("id")
  private Integer id = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("normalized_bank")
  private Boolean normalizedBank = null;

  @JsonProperty("mandatory_bank")
  private Boolean mandatoryBank = null;

  @JsonProperty("bank_id")
  private Integer bankId = null;

  @JsonProperty("bank_name")
  private String bankName = null;

  @JsonProperty("check_deadline")
  private String checkDeadline = null;

  public OprcCheckMedium id(Integer id) {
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

  public OprcCheckMedium name(String name) {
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

  public OprcCheckMedium normalizedBank(Boolean normalizedBank) {
    this.normalizedBank = normalizedBank;
    return this;
  }

  /**
   * Get normalizedBank
   * @return normalizedBank
   **/
  @Schema(description = "")
  
    public Boolean isNormalizedBank() {
    return normalizedBank;
  }

  public void setNormalizedBank(Boolean normalizedBank) {
    this.normalizedBank = normalizedBank;
  }

  public OprcCheckMedium mandatoryBank(Boolean mandatoryBank) {
    this.mandatoryBank = mandatoryBank;
    return this;
  }

  /**
   * Get mandatoryBank
   * @return mandatoryBank
   **/
  @Schema(description = "")
  
    public Boolean isMandatoryBank() {
    return mandatoryBank;
  }

  public void setMandatoryBank(Boolean mandatoryBank) {
    this.mandatoryBank = mandatoryBank;
  }

  public OprcCheckMedium bankId(Integer bankId) {
    this.bankId = bankId;
    return this;
  }

  /**
   * Get bankId
   * @return bankId
   **/
  @Schema(description = "")
  
    public Integer getBankId() {
    return bankId;
  }

  public void setBankId(Integer bankId) {
    this.bankId = bankId;
  }

  public OprcCheckMedium bankName(String bankName) {
    this.bankName = bankName;
    return this;
  }

  /**
   * Get bankName
   * @return bankName
   **/
  @Schema(description = "")
  
    public String getBankName() {
    return bankName;
  }

  public void setBankName(String bankName) {
    this.bankName = bankName;
  }

  public OprcCheckMedium checkDeadline(String checkDeadline) {
    this.checkDeadline = checkDeadline;
    return this;
  }

  /**
   * Get checkDeadline
   * @return checkDeadline
   **/
  @Schema(description = "")
  
    public String getCheckDeadline() {
    return checkDeadline;
  }

  public void setCheckDeadline(String checkDeadline) {
    this.checkDeadline = checkDeadline;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcCheckMedium oprcCheckMedium = (OprcCheckMedium) o;
    return Objects.equals(this.id, oprcCheckMedium.id) &&
        Objects.equals(this.name, oprcCheckMedium.name) &&
        Objects.equals(this.normalizedBank, oprcCheckMedium.normalizedBank) &&
        Objects.equals(this.mandatoryBank, oprcCheckMedium.mandatoryBank) &&
        Objects.equals(this.bankId, oprcCheckMedium.bankId) &&
        Objects.equals(this.bankName, oprcCheckMedium.bankName) &&
        Objects.equals(this.checkDeadline, oprcCheckMedium.checkDeadline);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, normalizedBank, mandatoryBank, bankId, bankName, checkDeadline);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcCheckMedium {\n");
    
    sb.append("    id: ").append(toIndentedString(id)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    normalizedBank: ").append(toIndentedString(normalizedBank)).append("\n");
    sb.append("    mandatoryBank: ").append(toIndentedString(mandatoryBank)).append("\n");
    sb.append("    bankId: ").append(toIndentedString(bankId)).append("\n");
    sb.append("    bankName: ").append(toIndentedString(bankName)).append("\n");
    sb.append("    checkDeadline: ").append(toIndentedString(checkDeadline)).append("\n");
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
