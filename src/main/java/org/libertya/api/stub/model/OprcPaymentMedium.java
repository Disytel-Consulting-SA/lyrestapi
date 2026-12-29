package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcPaymentMedium
 */
@Validated



public class OprcPaymentMedium   {
  /**
   * Gets or Sets type
   */
  public enum TypeEnum {
    CASH("cash"),
    
    TRANSFER("transfer"),
    
    CREDIT("credit"),
    
    ADVANCE("advance"),
    
    CHECK("check"),
    
    THIRD_PARTY_CHECK("third_party_check"),
    
    CARD("card"),
    
    WITHHOLDING("withholding");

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

  @JsonProperty("account_id")
  private Integer accountId = null;

  @JsonProperty("source_id")
  private Integer sourceId = null;

  /**
   * Obligatorio para advance; identifica C_Payment o C_CashLine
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

  @JsonProperty("payment_medium_id")
  private Integer paymentMediumId = null;

  @JsonProperty("withholding_schema_id")
  private Integer withholdingSchemaId = null;

  @JsonProperty("amount")
  private BigDecimal amount = null;

  @JsonProperty("reference")
  private String reference = null;

  @JsonProperty("date")
  private LocalDate date = null;

  @JsonProperty("due_date")
  private LocalDate dueDate = null;

  @JsonProperty("payee")
  private String payee = null;

  @JsonProperty("bank_name")
  private String bankName = null;

  @JsonProperty("bank_id")
  private Integer bankId = null;

  @JsonProperty("plan_id")
  private Integer planId = null;

  @JsonProperty("card_bank_code")
  private String cardBankCode = null;

  @JsonProperty("card_last4")
  private String cardLast4 = null;

  @JsonProperty("coupon_batch")
  private String couponBatch = null;

  @JsonProperty("drawer_tax_id")
  private String drawerTaxId = null;

  @JsonProperty("description")
  private String description = null;

  public OprcPaymentMedium type(TypeEnum type) {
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

  public OprcPaymentMedium currencyId(Integer currencyId) {
    this.currencyId = currencyId;
    return this;
  }

  /**
   * Moneda original del medio; por defecto compañía
   * @return currencyId
   **/
  @Schema(description = "Moneda original del medio; por defecto compañía")
  
    public Integer getCurrencyId() {
    return currencyId;
  }

  public void setCurrencyId(Integer currencyId) {
    this.currencyId = currencyId;
  }

  public OprcPaymentMedium exchangeRate(BigDecimal exchangeRate) {
    this.exchangeRate = exchangeRate;
    return this;
  }

  /**
   * Tasa propia opcional sólo para efectivo, transferencia y cheque de OP en moneda extranjera. Los anticipos bancarios utilizan su tasa histórica de CORE.
   * minimum: 0
   * @return exchangeRate
   **/
  @Schema(description = "Tasa propia opcional sólo para efectivo, transferencia y cheque de OP en moneda extranjera. Los anticipos bancarios utilizan su tasa histórica de CORE.")
  
    @Valid
  @DecimalMin("0")  public BigDecimal getExchangeRate() {
    return exchangeRate;
  }

  public void setExchangeRate(BigDecimal exchangeRate) {
    this.exchangeRate = exchangeRate;
  }

  public OprcPaymentMedium accountId(Integer accountId) {
    this.accountId = accountId;
    return this;
  }

  /**
   * C_Cash_ID, C_BankAccount_ID o C_BankAccountDoc_ID según tipo y circuito
   * @return accountId
   **/
  @Schema(description = "C_Cash_ID, C_BankAccount_ID o C_BankAccountDoc_ID según tipo y circuito")
  
    public Integer getAccountId() {
    return accountId;
  }

  public void setAccountId(Integer accountId) {
    this.accountId = accountId;
  }

  public OprcPaymentMedium sourceId(Integer sourceId) {
    this.sourceId = sourceId;
    return this;
  }

  /**
   * C_Invoice_ID para credit, identificador del anticipo para advance o C_Payment_ID para third_party_check
   * @return sourceId
   **/
  @Schema(description = "C_Invoice_ID para credit, identificador del anticipo para advance o C_Payment_ID para third_party_check")
  
    public Integer getSourceId() {
    return sourceId;
  }

  public void setSourceId(Integer sourceId) {
    this.sourceId = sourceId;
  }

  public OprcPaymentMedium sourceKind(SourceKindEnum sourceKind) {
    this.sourceKind = sourceKind;
    return this;
  }

  /**
   * Obligatorio para advance; identifica C_Payment o C_CashLine
   * @return sourceKind
   **/
  @Schema(description = "Obligatorio para advance; identifica C_Payment o C_CashLine")
  
    public SourceKindEnum getSourceKind() {
    return sourceKind;
  }

  public void setSourceKind(SourceKindEnum sourceKind) {
    this.sourceKind = sourceKind;
  }

  public OprcPaymentMedium paymentMediumId(Integer paymentMediumId) {
    this.paymentMediumId = paymentMediumId;
    return this;
  }

  /**
   * C_POSPaymentMedium_ID requerido para RC
   * @return paymentMediumId
   **/
  @Schema(description = "C_POSPaymentMedium_ID requerido para RC")
  
    public Integer getPaymentMediumId() {
    return paymentMediumId;
  }

  public void setPaymentMediumId(Integer paymentMediumId) {
    this.paymentMediumId = paymentMediumId;
  }

  public OprcPaymentMedium withholdingSchemaId(Integer withholdingSchemaId) {
    this.withholdingSchemaId = withholdingSchemaId;
    return this;
  }

  /**
   * C_RetencionSchema_ID de retención sufrida; obligatorio para withholding en RC y moneda de compañía
   * @return withholdingSchemaId
   **/
  @Schema(description = "C_RetencionSchema_ID de retención sufrida; obligatorio para withholding en RC y moneda de compañía")
  
    public Integer getWithholdingSchemaId() {
    return withholdingSchemaId;
  }

  public void setWithholdingSchemaId(Integer withholdingSchemaId) {
    this.withholdingSchemaId = withholdingSchemaId;
  }

  public OprcPaymentMedium amount(BigDecimal amount) {
    this.amount = amount;
    return this;
  }

  /**
   * Importe en la moneda original del medio
   * minimum: 0
   * @return amount
   **/
  @Schema(required = true, description = "Importe en la moneda original del medio")
      @NotNull

    @Valid
  @DecimalMin("0")  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  public OprcPaymentMedium reference(String reference) {
    this.reference = reference;
    return this;
  }

  /**
   * Obligatorio para transferencia y cheque manual; máximo 20 caracteres para cheque, numeración automática sin reserva; cupón opcional de hasta 30 caracteres para tarjeta; obligatorio y hasta 60 caracteres para certificado de retención
   * @return reference
   **/
  @Schema(description = "Obligatorio para transferencia y cheque manual; máximo 20 caracteres para cheque, numeración automática sin reserva; cupón opcional de hasta 30 caracteres para tarjeta; obligatorio y hasta 60 caracteres para certificado de retención")
  
  @Size(max=255)   public String getReference() {
    return reference;
  }

  public void setReference(String reference) {
    this.reference = reference;
  }

  public OprcPaymentMedium date(LocalDate date) {
    this.date = date;
    return this;
  }

  /**
   * Fecha de transferencia, emisión de cheque o certificado de retención
   * @return date
   **/
  @Schema(description = "Fecha de transferencia, emisión de cheque o certificado de retención")
  
    @Valid
    public LocalDate getDate() {
    return date;
  }

  public void setDate(LocalDate date) {
    this.date = date;
  }

  public OprcPaymentMedium dueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
    return this;
  }

  /**
   * Vencimiento de cheque
   * @return dueDate
   **/
  @Schema(description = "Vencimiento de cheque")
  
    @Valid
    public LocalDate getDueDate() {
    return dueDate;
  }

  public void setDueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
  }

  public OprcPaymentMedium payee(String payee) {
    this.payee = payee;
    return this;
  }

  /**
   * Get payee
   * @return payee
   **/
  @Schema(description = "")
  
  @Size(max=60)   public String getPayee() {
    return payee;
  }

  public void setPayee(String payee) {
    this.payee = payee;
  }

  public OprcPaymentMedium bankName(String bankName) {
    this.bankName = bankName;
    return this;
  }

  /**
   * Get bankName
   * @return bankName
   **/
  @Schema(description = "")
  
  @Size(max=255)   public String getBankName() {
    return bankName;
  }

  public void setBankName(String bankName) {
    this.bankName = bankName;
  }

  public OprcPaymentMedium bankId(Integer bankId) {
    this.bankId = bankId;
    return this;
  }

  /**
   * Banco normalizado para RC
   * @return bankId
   **/
  @Schema(description = "Banco normalizado para RC")
  
    public Integer getBankId() {
    return bankId;
  }

  public void setBankId(Integer bankId) {
    this.bankId = bankId;
  }

  public OprcPaymentMedium planId(Integer planId) {
    this.planId = planId;
    return this;
  }

  /**
   * Plan vigente de la entidad financiera del medio de tarjeta (RC)
   * @return planId
   **/
  @Schema(description = "Plan vigente de la entidad financiera del medio de tarjeta (RC)")
  
    public Integer getPlanId() {
    return planId;
  }

  public void setPlanId(Integer planId) {
    this.planId = planId;
  }

  public OprcPaymentMedium cardBankCode(String cardBankCode) {
    this.cardBankCode = cardBankCode;
    return this;
  }

  /**
   * Banco de la referencia CORE para tarjeta
   * @return cardBankCode
   **/
  @Schema(description = "Banco de la referencia CORE para tarjeta")
  
    public String getCardBankCode() {
    return cardBankCode;
  }

  public void setCardBankCode(String cardBankCode) {
    this.cardBankCode = cardBankCode;
  }

  public OprcPaymentMedium cardLast4(String cardLast4) {
    this.cardLast4 = cardLast4;
    return this;
  }

  /**
   * Sólo los últimos cuatro dígitos opcionales
   * @return cardLast4
   **/
  @Schema(description = "Sólo los últimos cuatro dígitos opcionales")
  
  @Pattern(regexp="^(?:[0-9]{4})?$")   public String getCardLast4() {
    return cardLast4;
  }

  public void setCardLast4(String cardLast4) {
    this.cardLast4 = cardLast4;
  }

  public OprcPaymentMedium couponBatch(String couponBatch) {
    this.couponBatch = couponBatch;
    return this;
  }

  /**
   * Lote del cupón de tarjeta
   * @return couponBatch
   **/
  @Schema(description = "Lote del cupón de tarjeta")
  
  @Size(max=30)   public String getCouponBatch() {
    return couponBatch;
  }

  public void setCouponBatch(String couponBatch) {
    this.couponBatch = couponBatch;
  }

  public OprcPaymentMedium drawerTaxId(String drawerTaxId) {
    this.drawerTaxId = drawerTaxId;
    return this;
  }

  /**
   * Get drawerTaxId
   * @return drawerTaxId
   **/
  @Schema(description = "")
  
  @Size(max=255)   public String getDrawerTaxId() {
    return drawerTaxId;
  }

  public void setDrawerTaxId(String drawerTaxId) {
    this.drawerTaxId = drawerTaxId;
  }

  public OprcPaymentMedium description(String description) {
    this.description = description;
    return this;
  }

  /**
   * Get description
   * @return description
   **/
  @Schema(description = "")
  
  @Size(max=255)   public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcPaymentMedium oprcPaymentMedium = (OprcPaymentMedium) o;
    return Objects.equals(this.type, oprcPaymentMedium.type) &&
        Objects.equals(this.currencyId, oprcPaymentMedium.currencyId) &&
        Objects.equals(this.exchangeRate, oprcPaymentMedium.exchangeRate) &&
        Objects.equals(this.accountId, oprcPaymentMedium.accountId) &&
        Objects.equals(this.sourceId, oprcPaymentMedium.sourceId) &&
        Objects.equals(this.sourceKind, oprcPaymentMedium.sourceKind) &&
        Objects.equals(this.paymentMediumId, oprcPaymentMedium.paymentMediumId) &&
        Objects.equals(this.withholdingSchemaId, oprcPaymentMedium.withholdingSchemaId) &&
        Objects.equals(this.amount, oprcPaymentMedium.amount) &&
        Objects.equals(this.reference, oprcPaymentMedium.reference) &&
        Objects.equals(this.date, oprcPaymentMedium.date) &&
        Objects.equals(this.dueDate, oprcPaymentMedium.dueDate) &&
        Objects.equals(this.payee, oprcPaymentMedium.payee) &&
        Objects.equals(this.bankName, oprcPaymentMedium.bankName) &&
        Objects.equals(this.bankId, oprcPaymentMedium.bankId) &&
        Objects.equals(this.planId, oprcPaymentMedium.planId) &&
        Objects.equals(this.cardBankCode, oprcPaymentMedium.cardBankCode) &&
        Objects.equals(this.cardLast4, oprcPaymentMedium.cardLast4) &&
        Objects.equals(this.couponBatch, oprcPaymentMedium.couponBatch) &&
        Objects.equals(this.drawerTaxId, oprcPaymentMedium.drawerTaxId) &&
        Objects.equals(this.description, oprcPaymentMedium.description);
  }

  @Override
  public int hashCode() {
    return Objects.hash(type, currencyId, exchangeRate, accountId, sourceId, sourceKind, paymentMediumId, withholdingSchemaId, amount, reference, date, dueDate, payee, bankName, bankId, planId, cardBankCode, cardLast4, couponBatch, drawerTaxId, description);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcPaymentMedium {\n");
    
    sb.append("    type: ").append(toIndentedString(type)).append("\n");
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    exchangeRate: ").append(toIndentedString(exchangeRate)).append("\n");
    sb.append("    accountId: ").append(toIndentedString(accountId)).append("\n");
    sb.append("    sourceId: ").append(toIndentedString(sourceId)).append("\n");
    sb.append("    sourceKind: ").append(toIndentedString(sourceKind)).append("\n");
    sb.append("    paymentMediumId: ").append(toIndentedString(paymentMediumId)).append("\n");
    sb.append("    withholdingSchemaId: ").append(toIndentedString(withholdingSchemaId)).append("\n");
    sb.append("    amount: ").append(toIndentedString(amount)).append("\n");
    sb.append("    reference: ").append(toIndentedString(reference)).append("\n");
    sb.append("    date: ").append(toIndentedString(date)).append("\n");
    sb.append("    dueDate: ").append(toIndentedString(dueDate)).append("\n");
    sb.append("    payee: ").append(toIndentedString(payee)).append("\n");
    sb.append("    bankName: ").append(toIndentedString(bankName)).append("\n");
    sb.append("    bankId: ").append(toIndentedString(bankId)).append("\n");
    sb.append("    planId: ").append(toIndentedString(planId)).append("\n");
    sb.append("    cardBankCode: ").append(toIndentedString(cardBankCode)).append("\n");
    sb.append("    cardLast4: ").append(toIndentedString(cardLast4)).append("\n");
    sb.append("    couponBatch: ").append(toIndentedString(couponBatch)).append("\n");
    sb.append("    drawerTaxId: ").append(toIndentedString(drawerTaxId)).append("\n");
    sb.append("    description: ").append(toIndentedString(description)).append("\n");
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
