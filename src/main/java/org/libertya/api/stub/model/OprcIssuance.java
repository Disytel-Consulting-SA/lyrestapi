package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.libertya.api.stub.model.OprcAuthorizationRequirement;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Presente en la etapa de medios de pago salvo al solicitar suggest_payment. Habilitación y confirmación de la emisión sin reservar numeración.
 */
@Schema(description = "Presente en la etapa de medios de pago salvo al solicitar suggest_payment. Habilitación y confirmación de la emisión sin reservar numeración.")
@Validated



public class OprcIssuance   {
  @JsonProperty("eligible")
  private Boolean eligible = null;

  @JsonProperty("reason")
  private String reason = null;

  @JsonProperty("document_no")
  private String documentNo = null;

  @JsonProperty("fingerprint")
  private String fingerprint = null;

  @JsonProperty("partial_payment")
  private Boolean partialPayment = null;

  @JsonProperty("bank_warning")
  private Boolean bankWarning = null;

  @JsonProperty("balance_difference")
  private Boolean balanceDifference = null;

  @JsonProperty("authorization")
  private OprcAuthorizationRequirement authorization = null;

  public OprcIssuance eligible(Boolean eligible) {
    this.eligible = eligible;
    return this;
  }

  /**
   * Get eligible
   * @return eligible
   **/
  @Schema(description = "")
  
    public Boolean isEligible() {
    return eligible;
  }

  public void setEligible(Boolean eligible) {
    this.eligible = eligible;
  }

  public OprcIssuance reason(String reason) {
    this.reason = reason;
    return this;
  }

  /**
   * Get reason
   * @return reason
   **/
  @Schema(description = "")
  
    public String getReason() {
    return reason;
  }

  public void setReason(String reason) {
    this.reason = reason;
  }

  public OprcIssuance documentNo(String documentNo) {
    this.documentNo = documentNo;
    return this;
  }

  /**
   * Número provisorio a confirmar; no reservado
   * @return documentNo
   **/
  @Schema(description = "Número provisorio a confirmar; no reservado")
  
    public String getDocumentNo() {
    return documentNo;
  }

  public void setDocumentNo(String documentNo) {
    this.documentNo = documentNo;
  }

  public OprcIssuance fingerprint(String fingerprint) {
    this.fingerprint = fingerprint;
    return this;
  }

  /**
   * Identificador de la simulación a confirmar
   * @return fingerprint
   **/
  @Schema(description = "Identificador de la simulación a confirmar")
  
    public String getFingerprint() {
    return fingerprint;
  }

  public void setFingerprint(String fingerprint) {
    this.fingerprint = fingerprint;
  }

  public OprcIssuance partialPayment(Boolean partialPayment) {
    this.partialPayment = partialPayment;
    return this;
  }

  /**
   * Requiere confirmar pago parcial según configuración de la entidad
   * @return partialPayment
   **/
  @Schema(description = "Requiere confirmar pago parcial según configuración de la entidad")
  
    public Boolean isPartialPayment() {
    return partialPayment;
  }

  public void setPartialPayment(Boolean partialPayment) {
    this.partialPayment = partialPayment;
  }

  public OprcIssuance bankWarning(Boolean bankWarning) {
    this.bankWarning = bankWarning;
    return this;
  }

  /**
   * Requiere aceptar advertencia de cuenta de pago electrónico
   * @return bankWarning
   **/
  @Schema(description = "Requiere aceptar advertencia de cuenta de pago electrónico")
  
    public Boolean isBankWarning() {
    return bankWarning;
  }

  public void setBankWarning(Boolean bankWarning) {
    this.bankWarning = bankWarning;
  }

  public OprcIssuance balanceDifference(Boolean balanceDifference) {
    this.balanceDifference = balanceDifference;
    return this;
  }

  /**
   * Requiere confirmar diferencia dentro de la tolerancia configurada
   * @return balanceDifference
   **/
  @Schema(description = "Requiere confirmar diferencia dentro de la tolerancia configurada")
  
    public Boolean isBalanceDifference() {
    return balanceDifference;
  }

  public void setBalanceDifference(Boolean balanceDifference) {
    this.balanceDifference = balanceDifference;
  }

  public OprcIssuance authorization(OprcAuthorizationRequirement authorization) {
    this.authorization = authorization;
    return this;
  }

  /**
   * Get authorization
   * @return authorization
   **/
  @Schema(description = "")
  
    @Valid
    public OprcAuthorizationRequirement getAuthorization() {
    return authorization;
  }

  public void setAuthorization(OprcAuthorizationRequirement authorization) {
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
    OprcIssuance oprcIssuance = (OprcIssuance) o;
    return Objects.equals(this.eligible, oprcIssuance.eligible) &&
        Objects.equals(this.reason, oprcIssuance.reason) &&
        Objects.equals(this.documentNo, oprcIssuance.documentNo) &&
        Objects.equals(this.fingerprint, oprcIssuance.fingerprint) &&
        Objects.equals(this.partialPayment, oprcIssuance.partialPayment) &&
        Objects.equals(this.bankWarning, oprcIssuance.bankWarning) &&
        Objects.equals(this.balanceDifference, oprcIssuance.balanceDifference) &&
        Objects.equals(this.authorization, oprcIssuance.authorization);
  }

  @Override
  public int hashCode() {
    return Objects.hash(eligible, reason, documentNo, fingerprint, partialPayment, bankWarning, balanceDifference, authorization);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcIssuance {\n");
    
    sb.append("    eligible: ").append(toIndentedString(eligible)).append("\n");
    sb.append("    reason: ").append(toIndentedString(reason)).append("\n");
    sb.append("    documentNo: ").append(toIndentedString(documentNo)).append("\n");
    sb.append("    fingerprint: ").append(toIndentedString(fingerprint)).append("\n");
    sb.append("    partialPayment: ").append(toIndentedString(partialPayment)).append("\n");
    sb.append("    bankWarning: ").append(toIndentedString(bankWarning)).append("\n");
    sb.append("    balanceDifference: ").append(toIndentedString(balanceDifference)).append("\n");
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
