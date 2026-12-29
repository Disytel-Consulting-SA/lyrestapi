package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcCardPlan
 */
@Validated



public class OprcCardPlan   {
  @JsonProperty("id")
  private Integer id = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("installments")
  private Integer installments = null;

  @JsonProperty("has_discount")
  private Boolean hasDiscount = null;

  public OprcCardPlan id(Integer id) {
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

  public OprcCardPlan name(String name) {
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

  public OprcCardPlan installments(Integer installments) {
    this.installments = installments;
    return this;
  }

  /**
   * Get installments
   * @return installments
   **/
  @Schema(description = "")
  
    public Integer getInstallments() {
    return installments;
  }

  public void setInstallments(Integer installments) {
    this.installments = installments;
  }

  public OprcCardPlan hasDiscount(Boolean hasDiscount) {
    this.hasDiscount = hasDiscount;
    return this;
  }

  /**
   * Get hasDiscount
   * @return hasDiscount
   **/
  @Schema(description = "")
  
    public Boolean isHasDiscount() {
    return hasDiscount;
  }

  public void setHasDiscount(Boolean hasDiscount) {
    this.hasDiscount = hasDiscount;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcCardPlan oprcCardPlan = (OprcCardPlan) o;
    return Objects.equals(this.id, oprcCardPlan.id) &&
        Objects.equals(this.name, oprcCardPlan.name) &&
        Objects.equals(this.installments, oprcCardPlan.installments) &&
        Objects.equals(this.hasDiscount, oprcCardPlan.hasDiscount);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, installments, hasDiscount);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcCardPlan {\n");
    
    sb.append("    id: ").append(toIndentedString(id)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    installments: ").append(toIndentedString(installments)).append("\n");
    sb.append("    hasDiscount: ").append(toIndentedString(hasDiscount)).append("\n");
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
