package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcCheckAccount
 */
@Validated



public class OprcCheckAccount   {
  @JsonProperty("id")
  private Integer id = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("next_number")
  private Integer nextNumber = null;

  @JsonProperty("manual_number")
  private Boolean manualNumber = null;

  @JsonProperty("start_number")
  private Integer startNumber = null;

  @JsonProperty("end_number")
  private Integer endNumber = null;

  public OprcCheckAccount id(Integer id) {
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

  public OprcCheckAccount name(String name) {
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

  public OprcCheckAccount nextNumber(Integer nextNumber) {
    this.nextNumber = nextNumber;
    return this;
  }

  /**
   * Próximo número provisorio para OP
   * @return nextNumber
   **/
  @Schema(description = "Próximo número provisorio para OP")
  
    public Integer getNextNumber() {
    return nextNumber;
  }

  public void setNextNumber(Integer nextNumber) {
    this.nextNumber = nextNumber;
  }

  public OprcCheckAccount manualNumber(Boolean manualNumber) {
    this.manualNumber = manualNumber;
    return this;
  }

  /**
   * Get manualNumber
   * @return manualNumber
   **/
  @Schema(description = "")
  
    public Boolean isManualNumber() {
    return manualNumber;
  }

  public void setManualNumber(Boolean manualNumber) {
    this.manualNumber = manualNumber;
  }

  public OprcCheckAccount startNumber(Integer startNumber) {
    this.startNumber = startNumber;
    return this;
  }

  /**
   * Get startNumber
   * @return startNumber
   **/
  @Schema(description = "")
  
    public Integer getStartNumber() {
    return startNumber;
  }

  public void setStartNumber(Integer startNumber) {
    this.startNumber = startNumber;
  }

  public OprcCheckAccount endNumber(Integer endNumber) {
    this.endNumber = endNumber;
    return this;
  }

  /**
   * Get endNumber
   * @return endNumber
   **/
  @Schema(description = "")
  
    public Integer getEndNumber() {
    return endNumber;
  }

  public void setEndNumber(Integer endNumber) {
    this.endNumber = endNumber;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcCheckAccount oprcCheckAccount = (OprcCheckAccount) o;
    return Objects.equals(this.id, oprcCheckAccount.id) &&
        Objects.equals(this.name, oprcCheckAccount.name) &&
        Objects.equals(this.nextNumber, oprcCheckAccount.nextNumber) &&
        Objects.equals(this.manualNumber, oprcCheckAccount.manualNumber) &&
        Objects.equals(this.startNumber, oprcCheckAccount.startNumber) &&
        Objects.equals(this.endNumber, oprcCheckAccount.endNumber);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, nextNumber, manualNumber, startNumber, endNumber);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcCheckAccount {\n");
    
    sb.append("    id: ").append(toIndentedString(id)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    nextNumber: ").append(toIndentedString(nextNumber)).append("\n");
    sb.append("    manualNumber: ").append(toIndentedString(manualNumber)).append("\n");
    sb.append("    startNumber: ").append(toIndentedString(startNumber)).append("\n");
    sb.append("    endNumber: ").append(toIndentedString(endNumber)).append("\n");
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
