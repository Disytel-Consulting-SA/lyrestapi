package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Sólo para sugerir el importe del medio aún no incorporado. Requiere payment_media con los medios existentes (sin el medio que se está editando), y payment_currency_id de la moneda del candidato. No agrega el medio, no emite ni devuelve una confirmación de emisión. 
 */
@Schema(description = "Sólo para sugerir el importe del medio aún no incorporado. Requiere payment_media con los medios existentes (sin el medio que se está editando), y payment_currency_id de la moneda del candidato. No agrega el medio, no emite ni devuelve una confirmación de emisión. ")
@Validated



public class OprcSuggestPayment   {
  /**
   * Gets or Sets type
   */
  public enum TypeEnum {
    CASH("cash"),
    
    TRANSFER("transfer"),
    
    CREDIT("credit"),
    
    ADVANCE("advance"),
    
    CHECK("check"),
    
    CARD("card");

    private String value;

    TypeEnum(String value) {
      this.value = value;
    }

    @Override
    @JsonValue
    public String toString() {
      return String.valueOf(value);
    }

    @JsonCreator
    public static TypeEnum fromValue(String text) {
      for (TypeEnum b : TypeEnum.values()) {
        if (String.valueOf(b.value).equals(text)) {
          return b;
        }
      }
      return null;
    }
  }
  @JsonProperty("type")
  private TypeEnum type = null;

  @JsonProperty("currency_id")
  private Integer currencyId = null;

  @JsonProperty("exchange_rate")
  private BigDecimal exchangeRate = null;

  @JsonProperty("payment_medium_id")
  private Integer paymentMediumId = null;

  @JsonProperty("source_id")
  private Integer sourceId = null;

  /**
   * Gets or Sets sourceKind
   */
  public enum SourceKindEnum {
    PAYMENT("payment"),
    
    CASH("cash");

    private String value;

    SourceKindEnum(String value) {
      this.value = value;
    }

    @Override
    @JsonValue
    public String toString() {
      return String.valueOf(value);
    }

    @JsonCreator
    public static SourceKindEnum fromValue(String text) {
      for (SourceKindEnum b : SourceKindEnum.values()) {
        if (String.valueOf(b.value).equals(text)) {
          return b;
        }
      }
      return null;
    }
  }
  @JsonProperty("source_kind")
  private SourceKindEnum sourceKind = null;

  @JsonProperty("plan_id")
  private Integer planId = null;

  public OprcSuggestPayment type(TypeEnum type) {
    this.type = type;
    return this;
  }

  /**
   * Get type
   * @return type
   **/
  @Schema(required = true, description = "")
      @NotNull

    public TypeEnum getType() {
    return type;
  }

  public void setType(TypeEnum type) {
    this.type = type;
  }

  public OprcSuggestPayment currencyId(Integer currencyId) {
    this.currencyId = currencyId;
    return this;
  }

  /**
   * Si se informa debe coincidir con payment_currency_id
   * @return currencyId
   **/
  @Schema(description = "Si se informa debe coincidir con payment_currency_id")
  
    public Integer getCurrencyId() {
    return currencyId;
  }

  public void setCurrencyId(Integer currencyId) {
    this.currencyId = currencyId;
  }

  public OprcSuggestPayment exchangeRate(BigDecimal exchangeRate) {
    this.exchangeRate = exchangeRate;
    return this;
  }

  /**
   * Get exchangeRate
   * minimum: 0
   * @return exchangeRate
   **/
  @Schema(description = "")
  
    @Valid
  @DecimalMin("0")  public BigDecimal getExchangeRate() {
    return exchangeRate;
  }

  public void setExchangeRate(BigDecimal exchangeRate) {
    this.exchangeRate = exchangeRate;
  }

  public OprcSuggestPayment paymentMediumId(Integer paymentMediumId) {
    this.paymentMediumId = paymentMediumId;
    return this;
  }

  /**
   * Medio de cobro configurado para RC
   * @return paymentMediumId
   **/
  @Schema(description = "Medio de cobro configurado para RC")
  
    public Integer getPaymentMediumId() {
    return paymentMediumId;
  }

  public void setPaymentMediumId(Integer paymentMediumId) {
    this.paymentMediumId = paymentMediumId;
  }

  public OprcSuggestPayment sourceId(Integer sourceId) {
    this.sourceId = sourceId;
    return this;
  }

  /**
   * Nota de crédito o anticipo seleccionado
   * @return sourceId
   **/
  @Schema(description = "Nota de crédito o anticipo seleccionado")
  
    public Integer getSourceId() {
    return sourceId;
  }

  public void setSourceId(Integer sourceId) {
    this.sourceId = sourceId;
  }

  public OprcSuggestPayment sourceKind(SourceKindEnum sourceKind) {
    this.sourceKind = sourceKind;
    return this;
  }

  /**
   * Get sourceKind
   * @return sourceKind
   **/
  @Schema(description = "")
  
    public SourceKindEnum getSourceKind() {
    return sourceKind;
  }

  public void setSourceKind(SourceKindEnum sourceKind) {
    this.sourceKind = sourceKind;
  }

  public OprcSuggestPayment planId(Integer planId) {
    this.planId = planId;
    return this;
  }

  /**
   * Plan de tarjeta seleccionado
   * @return planId
   **/
  @Schema(description = "Plan de tarjeta seleccionado")
  
    public Integer getPlanId() {
    return planId;
  }

  public void setPlanId(Integer planId) {
    this.planId = planId;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcSuggestPayment oprcSuggestPayment = (OprcSuggestPayment) o;
    return Objects.equals(this.type, oprcSuggestPayment.type) &&
        Objects.equals(this.currencyId, oprcSuggestPayment.currencyId) &&
        Objects.equals(this.exchangeRate, oprcSuggestPayment.exchangeRate) &&
        Objects.equals(this.paymentMediumId, oprcSuggestPayment.paymentMediumId) &&
        Objects.equals(this.sourceId, oprcSuggestPayment.sourceId) &&
        Objects.equals(this.sourceKind, oprcSuggestPayment.sourceKind) &&
        Objects.equals(this.planId, oprcSuggestPayment.planId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(type, currencyId, exchangeRate, paymentMediumId, sourceId, sourceKind, planId);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcSuggestPayment {\n");
    
    sb.append("    type: ").append(toIndentedString(type)).append("\n");
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    exchangeRate: ").append(toIndentedString(exchangeRate)).append("\n");
    sb.append("    paymentMediumId: ").append(toIndentedString(paymentMediumId)).append("\n");
    sb.append("    sourceId: ").append(toIndentedString(sourceId)).append("\n");
    sb.append("    sourceKind: ").append(toIndentedString(sourceKind)).append("\n");
    sb.append("    planId: ").append(toIndentedString(planId)).append("\n");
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
