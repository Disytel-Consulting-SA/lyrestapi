package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.libertya.api.stub.model.OprcAuthorizationCredentials;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcIssueConfirmation
 */
@Validated



public class OprcIssueConfirmation   {
  @JsonProperty("expected_document_no")
  private String expectedDocumentNo = null;

  @JsonProperty("expected_fingerprint")
  private String expectedFingerprint = null;

  @JsonProperty("confirm_partial")
  private Boolean confirmPartial = false;

  @JsonProperty("confirm_bank_warning")
  private Boolean confirmBankWarning = false;

  @JsonProperty("confirm_balance_difference")
  private Boolean confirmBalanceDifference = false;

  @JsonProperty("authorization")
  private OprcAuthorizationCredentials authorization = null;

  public OprcIssueConfirmation expectedDocumentNo(String expectedDocumentNo) {
    this.expectedDocumentNo = expectedDocumentNo;
    return this;
  }

  /**
   * Get expectedDocumentNo
   * @return expectedDocumentNo
   **/
  @Schema(required = true, description = "")
      @NotNull

  @Size(max=120)   public String getExpectedDocumentNo() {
    return expectedDocumentNo;
  }

  public void setExpectedDocumentNo(String expectedDocumentNo) {
    this.expectedDocumentNo = expectedDocumentNo;
  }

  public OprcIssueConfirmation expectedFingerprint(String expectedFingerprint) {
    this.expectedFingerprint = expectedFingerprint;
    return this;
  }

  /**
   * Get expectedFingerprint
   * @return expectedFingerprint
   **/
  @Schema(required = true, description = "")
      @NotNull

  @Pattern(regexp="^[A-Za-z0-9_-]{43}$")   public String getExpectedFingerprint() {
    return expectedFingerprint;
  }

  public void setExpectedFingerprint(String expectedFingerprint) {
    this.expectedFingerprint = expectedFingerprint;
  }

  public OprcIssueConfirmation confirmPartial(Boolean confirmPartial) {
    this.confirmPartial = confirmPartial;
    return this;
  }

  /**
   * Get confirmPartial
   * @return confirmPartial
   **/
  @Schema(description = "")
  
    public Boolean isConfirmPartial() {
    return confirmPartial;
  }

  public void setConfirmPartial(Boolean confirmPartial) {
    this.confirmPartial = confirmPartial;
  }

  public OprcIssueConfirmation confirmBankWarning(Boolean confirmBankWarning) {
    this.confirmBankWarning = confirmBankWarning;
    return this;
  }

  /**
   * Get confirmBankWarning
   * @return confirmBankWarning
   **/
  @Schema(description = "")
  
    public Boolean isConfirmBankWarning() {
    return confirmBankWarning;
  }

  public void setConfirmBankWarning(Boolean confirmBankWarning) {
    this.confirmBankWarning = confirmBankWarning;
  }

  public OprcIssueConfirmation confirmBalanceDifference(Boolean confirmBalanceDifference) {
    this.confirmBalanceDifference = confirmBalanceDifference;
    return this;
  }

  /**
   * Get confirmBalanceDifference
   * @return confirmBalanceDifference
   **/
  @Schema(description = "")
  
    public Boolean isConfirmBalanceDifference() {
    return confirmBalanceDifference;
  }

  public void setConfirmBalanceDifference(Boolean confirmBalanceDifference) {
    this.confirmBalanceDifference = confirmBalanceDifference;
  }

  public OprcIssueConfirmation authorization(OprcAuthorizationCredentials authorization) {
    this.authorization = authorization;
    return this;
  }

  /**
   * Get authorization
   * @return authorization
   **/
  @Schema(description = "")
  
    @Valid
    public OprcAuthorizationCredentials getAuthorization() {
    return authorization;
  }

  public void setAuthorization(OprcAuthorizationCredentials authorization) {
    this.authorization = authorization;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcIssueConfirmation oprcIssueConfirmation = (OprcIssueConfirmation) o;
    return Objects.equals(this.expectedDocumentNo, oprcIssueConfirmation.expectedDocumentNo) &&
        Objects.equals(this.expectedFingerprint, oprcIssueConfirmation.expectedFingerprint) &&
        Objects.equals(this.confirmPartial, oprcIssueConfirmation.confirmPartial) &&
        Objects.equals(this.confirmBankWarning, oprcIssueConfirmation.confirmBankWarning) &&
        Objects.equals(this.confirmBalanceDifference, oprcIssueConfirmation.confirmBalanceDifference) &&
        Objects.equals(this.authorization, oprcIssueConfirmation.authorization);
  }

  @Override
  public int hashCode() {
    return Objects.hash(expectedDocumentNo, expectedFingerprint, confirmPartial, confirmBankWarning, confirmBalanceDifference, authorization);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcIssueConfirmation {\n");
    
    sb.append("    expectedDocumentNo: ").append(toIndentedString(expectedDocumentNo)).append("\n");
    sb.append("    expectedFingerprint: ").append(toIndentedString(expectedFingerprint)).append("\n");
    sb.append("    confirmPartial: ").append(toIndentedString(confirmPartial)).append("\n");
    sb.append("    confirmBankWarning: ").append(toIndentedString(confirmBankWarning)).append("\n");
    sb.append("    confirmBalanceDifference: ").append(toIndentedString(confirmBalanceDifference)).append("\n");
    sb.append("    authorization: ").append(toIndentedString(authorization)).append("\n");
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
