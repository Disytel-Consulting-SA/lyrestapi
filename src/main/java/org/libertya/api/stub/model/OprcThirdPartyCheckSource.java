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
 * OprcThirdPartyCheckSource
 */
@Validated



public class OprcThirdPartyCheckSource   {
  @JsonProperty("id")
  private Integer id = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("account_id")
  private Integer accountId = null;

  @JsonProperty("available")
  private BigDecimal available = null;

  public OprcThirdPartyCheckSource id(Integer id) {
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

  public OprcThirdPartyCheckSource name(String name) {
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

  public OprcThirdPartyCheckSource accountId(Integer accountId) {
    this.accountId = accountId;
    return this;
  }

  /**
   * Get accountId
   * @return accountId
   **/
  @Schema(description = "")
  
    public Integer getAccountId() {
    return accountId;
  }

  public void setAccountId(Integer accountId) {
    this.accountId = accountId;
  }

  public OprcThirdPartyCheckSource available(BigDecimal available) {
    this.available = available;
    return this;
  }

  /**
   * Importe completo del cheque
   * @return available
   **/
  @Schema(description = "Importe completo del cheque")
  
    @Valid
    public BigDecimal getAvailable() {
    return available;
  }

  public void setAvailable(BigDecimal available) {
    this.available = available;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcThirdPartyCheckSource oprcThirdPartyCheckSource = (OprcThirdPartyCheckSource) o;
    return Objects.equals(this.id, oprcThirdPartyCheckSource.id) &&
        Objects.equals(this.name, oprcThirdPartyCheckSource.name) &&
        Objects.equals(this.accountId, oprcThirdPartyCheckSource.accountId) &&
        Objects.equals(this.available, oprcThirdPartyCheckSource.available);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, accountId, available);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcThirdPartyCheckSource {\n");
    
    sb.append("    id: ").append(toIndentedString(id)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    accountId: ").append(toIndentedString(accountId)).append("\n");
    sb.append("    available: ").append(toIndentedString(available)).append("\n");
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
