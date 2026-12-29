package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.OprcAccountingDimensions;
import org.libertya.api.stub.model.OprcAvailableSource;
import org.libertya.api.stub.model.OprcCardMedium;
import org.libertya.api.stub.model.OprcCheckAccount;
import org.libertya.api.stub.model.OprcCheckMedium;
import org.libertya.api.stub.model.OprcIdNameOption;
import org.libertya.api.stub.model.OprcThirdPartyCheckSource;
import org.libertya.api.stub.model.OprcValueNameOption;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Presente únicamente cuando se informa payment_media
 */
@Schema(description = "Presente únicamente cuando se informa payment_media")
@Validated



public class OprcPaymentOptions   {
  @JsonProperty("currency_id")
  private Integer currencyId = null;

  @JsonProperty("dimensions")
  private OprcAccountingDimensions dimensions = null;

  /**
   * Gets or Sets availableTypes
   */
  public enum AvailableTypesEnum {
    CASH("cash"),
    
    TRANSFER("transfer"),
    
    CREDIT("credit"),
    
    ADVANCE("advance"),
    
    CHECK("check"),
    
    THIRD_PARTY_CHECK("third_party_check"),
    
    CARD("card"),
    
    WITHHOLDING("withholding");

    private String value;

    AvailableTypesEnum(String value) {
      this.value = value;
    }

    @Override
    @JsonValue
    public String toString() {
      return String.valueOf(value);
    }

    @JsonCreator
    public static AvailableTypesEnum fromValue(String text) {
      for (AvailableTypesEnum b : AvailableTypesEnum.values()) {
        if (String.valueOf(b.value).equals(text)) {
          return b;
        }
      }
      return null;
    }
  }
  @JsonProperty("available_types")
  @Valid
  private List<AvailableTypesEnum> availableTypes = null;

  @JsonProperty("cash_accounts")
  @Valid
  private List<OprcIdNameOption> cashAccounts = null;

  @JsonProperty("bank_accounts")
  @Valid
  private List<OprcIdNameOption> bankAccounts = null;

  @JsonProperty("cash_media")
  @Valid
  private List<OprcIdNameOption> cashMedia = null;

  @JsonProperty("transfer_media")
  @Valid
  private List<OprcIdNameOption> transferMedia = null;

  @JsonProperty("credit_media")
  @Valid
  private List<OprcIdNameOption> creditMedia = null;

  @JsonProperty("advance_media")
  @Valid
  private List<OprcIdNameOption> advanceMedia = null;

  @JsonProperty("credit_sources")
  @Valid
  private List<OprcAvailableSource> creditSources = null;

  @JsonProperty("advance_payment_sources")
  @Valid
  private List<OprcAvailableSource> advancePaymentSources = null;

  @JsonProperty("advance_cash_sources")
  @Valid
  private List<OprcAvailableSource> advanceCashSources = null;

  @JsonProperty("check_accounts")
  @Valid
  private List<OprcCheckAccount> checkAccounts = null;

  @JsonProperty("check_banks")
  @Valid
  private List<OprcIdNameOption> checkBanks = null;

  @JsonProperty("check_media")
  @Valid
  private List<OprcCheckMedium> checkMedia = null;

  @JsonProperty("withholding_media")
  @Valid
  private List<OprcIdNameOption> withholdingMedia = null;

  @JsonProperty("withholding_schemas")
  @Valid
  private List<OprcIdNameOption> withholdingSchemas = null;

  @JsonProperty("card_media")
  @Valid
  private List<OprcCardMedium> cardMedia = null;

  @JsonProperty("card_banks")
  @Valid
  private List<OprcValueNameOption> cardBanks = null;

  @JsonProperty("third_party_check_sources")
  @Valid
  private List<OprcThirdPartyCheckSource> thirdPartyCheckSources = null;

  public OprcPaymentOptions currencyId(Integer currencyId) {
    this.currencyId = currencyId;
    return this;
  }

  /**
   * Moneda a la que pertenecen estas opciones
   * @return currencyId
   **/
  @Schema(description = "Moneda a la que pertenecen estas opciones")
  
    public Integer getCurrencyId() {
    return currencyId;
  }

  public void setCurrencyId(Integer currencyId) {
    this.currencyId = currencyId;
  }

  public OprcPaymentOptions dimensions(OprcAccountingDimensions dimensions) {
    this.dimensions = dimensions;
    return this;
  }

  /**
   * Get dimensions
   * @return dimensions
   **/
  @Schema(description = "")
  
    @Valid
    public OprcAccountingDimensions getDimensions() {
    return dimensions;
  }

  public void setDimensions(OprcAccountingDimensions dimensions) {
    this.dimensions = dimensions;
  }

  public OprcPaymentOptions availableTypes(List<AvailableTypesEnum> availableTypes) {
    this.availableTypes = availableTypes;
    return this;
  }

  public OprcPaymentOptions addAvailableTypesItem(AvailableTypesEnum availableTypesItem) {
    if (this.availableTypes == null) {
      this.availableTypes = new ArrayList<>();
    }
    this.availableTypes.add(availableTypesItem);
    return this;
  }

  /**
   * Tipos implementados y habilitados según el modelo, contexto y perfil.
   * @return availableTypes
   **/
  @Schema(description = "Tipos implementados y habilitados según el modelo, contexto y perfil.")
  
    public List<AvailableTypesEnum> getAvailableTypes() {
    return availableTypes;
  }

  public void setAvailableTypes(List<AvailableTypesEnum> availableTypes) {
    this.availableTypes = availableTypes;
  }

  public OprcPaymentOptions cashAccounts(List<OprcIdNameOption> cashAccounts) {
    this.cashAccounts = cashAccounts;
    return this;
  }

  public OprcPaymentOptions addCashAccountsItem(OprcIdNameOption cashAccountsItem) {
    if (this.cashAccounts == null) {
      this.cashAccounts = new ArrayList<>();
    }
    this.cashAccounts.add(cashAccountsItem);
    return this;
  }

  /**
   * Get cashAccounts
   * @return cashAccounts
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getCashAccounts() {
    return cashAccounts;
  }

  public void setCashAccounts(List<OprcIdNameOption> cashAccounts) {
    this.cashAccounts = cashAccounts;
  }

  public OprcPaymentOptions bankAccounts(List<OprcIdNameOption> bankAccounts) {
    this.bankAccounts = bankAccounts;
    return this;
  }

  public OprcPaymentOptions addBankAccountsItem(OprcIdNameOption bankAccountsItem) {
    if (this.bankAccounts == null) {
      this.bankAccounts = new ArrayList<>();
    }
    this.bankAccounts.add(bankAccountsItem);
    return this;
  }

  /**
   * Get bankAccounts
   * @return bankAccounts
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getBankAccounts() {
    return bankAccounts;
  }

  public void setBankAccounts(List<OprcIdNameOption> bankAccounts) {
    this.bankAccounts = bankAccounts;
  }

  public OprcPaymentOptions cashMedia(List<OprcIdNameOption> cashMedia) {
    this.cashMedia = cashMedia;
    return this;
  }

  public OprcPaymentOptions addCashMediaItem(OprcIdNameOption cashMediaItem) {
    if (this.cashMedia == null) {
      this.cashMedia = new ArrayList<>();
    }
    this.cashMedia.add(cashMediaItem);
    return this;
  }

  /**
   * Get cashMedia
   * @return cashMedia
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getCashMedia() {
    return cashMedia;
  }

  public void setCashMedia(List<OprcIdNameOption> cashMedia) {
    this.cashMedia = cashMedia;
  }

  public OprcPaymentOptions transferMedia(List<OprcIdNameOption> transferMedia) {
    this.transferMedia = transferMedia;
    return this;
  }

  public OprcPaymentOptions addTransferMediaItem(OprcIdNameOption transferMediaItem) {
    if (this.transferMedia == null) {
      this.transferMedia = new ArrayList<>();
    }
    this.transferMedia.add(transferMediaItem);
    return this;
  }

  /**
   * Get transferMedia
   * @return transferMedia
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getTransferMedia() {
    return transferMedia;
  }

  public void setTransferMedia(List<OprcIdNameOption> transferMedia) {
    this.transferMedia = transferMedia;
  }

  public OprcPaymentOptions creditMedia(List<OprcIdNameOption> creditMedia) {
    this.creditMedia = creditMedia;
    return this;
  }

  public OprcPaymentOptions addCreditMediaItem(OprcIdNameOption creditMediaItem) {
    if (this.creditMedia == null) {
      this.creditMedia = new ArrayList<>();
    }
    this.creditMedia.add(creditMediaItem);
    return this;
  }

  /**
   * Get creditMedia
   * @return creditMedia
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getCreditMedia() {
    return creditMedia;
  }

  public void setCreditMedia(List<OprcIdNameOption> creditMedia) {
    this.creditMedia = creditMedia;
  }

  public OprcPaymentOptions advanceMedia(List<OprcIdNameOption> advanceMedia) {
    this.advanceMedia = advanceMedia;
    return this;
  }

  public OprcPaymentOptions addAdvanceMediaItem(OprcIdNameOption advanceMediaItem) {
    if (this.advanceMedia == null) {
      this.advanceMedia = new ArrayList<>();
    }
    this.advanceMedia.add(advanceMediaItem);
    return this;
  }

  /**
   * Get advanceMedia
   * @return advanceMedia
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getAdvanceMedia() {
    return advanceMedia;
  }

  public void setAdvanceMedia(List<OprcIdNameOption> advanceMedia) {
    this.advanceMedia = advanceMedia;
  }

  public OprcPaymentOptions creditSources(List<OprcAvailableSource> creditSources) {
    this.creditSources = creditSources;
    return this;
  }

  public OprcPaymentOptions addCreditSourcesItem(OprcAvailableSource creditSourcesItem) {
    if (this.creditSources == null) {
      this.creditSources = new ArrayList<>();
    }
    this.creditSources.add(creditSourcesItem);
    return this;
  }

  /**
   * Get creditSources
   * @return creditSources
   **/
  @Schema(description = "")
      @Valid
    public List<OprcAvailableSource> getCreditSources() {
    return creditSources;
  }

  public void setCreditSources(List<OprcAvailableSource> creditSources) {
    this.creditSources = creditSources;
  }

  public OprcPaymentOptions advancePaymentSources(List<OprcAvailableSource> advancePaymentSources) {
    this.advancePaymentSources = advancePaymentSources;
    return this;
  }

  public OprcPaymentOptions addAdvancePaymentSourcesItem(OprcAvailableSource advancePaymentSourcesItem) {
    if (this.advancePaymentSources == null) {
      this.advancePaymentSources = new ArrayList<>();
    }
    this.advancePaymentSources.add(advancePaymentSourcesItem);
    return this;
  }

  /**
   * Get advancePaymentSources
   * @return advancePaymentSources
   **/
  @Schema(description = "")
      @Valid
    public List<OprcAvailableSource> getAdvancePaymentSources() {
    return advancePaymentSources;
  }

  public void setAdvancePaymentSources(List<OprcAvailableSource> advancePaymentSources) {
    this.advancePaymentSources = advancePaymentSources;
  }

  public OprcPaymentOptions advanceCashSources(List<OprcAvailableSource> advanceCashSources) {
    this.advanceCashSources = advanceCashSources;
    return this;
  }

  public OprcPaymentOptions addAdvanceCashSourcesItem(OprcAvailableSource advanceCashSourcesItem) {
    if (this.advanceCashSources == null) {
      this.advanceCashSources = new ArrayList<>();
    }
    this.advanceCashSources.add(advanceCashSourcesItem);
    return this;
  }

  /**
   * Get advanceCashSources
   * @return advanceCashSources
   **/
  @Schema(description = "")
      @Valid
    public List<OprcAvailableSource> getAdvanceCashSources() {
    return advanceCashSources;
  }

  public void setAdvanceCashSources(List<OprcAvailableSource> advanceCashSources) {
    this.advanceCashSources = advanceCashSources;
  }

  public OprcPaymentOptions checkAccounts(List<OprcCheckAccount> checkAccounts) {
    this.checkAccounts = checkAccounts;
    return this;
  }

  public OprcPaymentOptions addCheckAccountsItem(OprcCheckAccount checkAccountsItem) {
    if (this.checkAccounts == null) {
      this.checkAccounts = new ArrayList<>();
    }
    this.checkAccounts.add(checkAccountsItem);
    return this;
  }

  /**
   * Get checkAccounts
   * @return checkAccounts
   **/
  @Schema(description = "")
      @Valid
    public List<OprcCheckAccount> getCheckAccounts() {
    return checkAccounts;
  }

  public void setCheckAccounts(List<OprcCheckAccount> checkAccounts) {
    this.checkAccounts = checkAccounts;
  }

  public OprcPaymentOptions checkBanks(List<OprcIdNameOption> checkBanks) {
    this.checkBanks = checkBanks;
    return this;
  }

  public OprcPaymentOptions addCheckBanksItem(OprcIdNameOption checkBanksItem) {
    if (this.checkBanks == null) {
      this.checkBanks = new ArrayList<>();
    }
    this.checkBanks.add(checkBanksItem);
    return this;
  }

  /**
   * Get checkBanks
   * @return checkBanks
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getCheckBanks() {
    return checkBanks;
  }

  public void setCheckBanks(List<OprcIdNameOption> checkBanks) {
    this.checkBanks = checkBanks;
  }

  public OprcPaymentOptions checkMedia(List<OprcCheckMedium> checkMedia) {
    this.checkMedia = checkMedia;
    return this;
  }

  public OprcPaymentOptions addCheckMediaItem(OprcCheckMedium checkMediaItem) {
    if (this.checkMedia == null) {
      this.checkMedia = new ArrayList<>();
    }
    this.checkMedia.add(checkMediaItem);
    return this;
  }

  /**
   * Get checkMedia
   * @return checkMedia
   **/
  @Schema(description = "")
      @Valid
    public List<OprcCheckMedium> getCheckMedia() {
    return checkMedia;
  }

  public void setCheckMedia(List<OprcCheckMedium> checkMedia) {
    this.checkMedia = checkMedia;
  }

  public OprcPaymentOptions withholdingMedia(List<OprcIdNameOption> withholdingMedia) {
    this.withholdingMedia = withholdingMedia;
    return this;
  }

  public OprcPaymentOptions addWithholdingMediaItem(OprcIdNameOption withholdingMediaItem) {
    if (this.withholdingMedia == null) {
      this.withholdingMedia = new ArrayList<>();
    }
    this.withholdingMedia.add(withholdingMediaItem);
    return this;
  }

  /**
   * Get withholdingMedia
   * @return withholdingMedia
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getWithholdingMedia() {
    return withholdingMedia;
  }

  public void setWithholdingMedia(List<OprcIdNameOption> withholdingMedia) {
    this.withholdingMedia = withholdingMedia;
  }

  public OprcPaymentOptions withholdingSchemas(List<OprcIdNameOption> withholdingSchemas) {
    this.withholdingSchemas = withholdingSchemas;
    return this;
  }

  public OprcPaymentOptions addWithholdingSchemasItem(OprcIdNameOption withholdingSchemasItem) {
    if (this.withholdingSchemas == null) {
      this.withholdingSchemas = new ArrayList<>();
    }
    this.withholdingSchemas.add(withholdingSchemasItem);
    return this;
  }

  /**
   * Get withholdingSchemas
   * @return withholdingSchemas
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getWithholdingSchemas() {
    return withholdingSchemas;
  }

  public void setWithholdingSchemas(List<OprcIdNameOption> withholdingSchemas) {
    this.withholdingSchemas = withholdingSchemas;
  }

  public OprcPaymentOptions cardMedia(List<OprcCardMedium> cardMedia) {
    this.cardMedia = cardMedia;
    return this;
  }

  public OprcPaymentOptions addCardMediaItem(OprcCardMedium cardMediaItem) {
    if (this.cardMedia == null) {
      this.cardMedia = new ArrayList<>();
    }
    this.cardMedia.add(cardMediaItem);
    return this;
  }

  /**
   * Medios de tarjeta autorizados configurados para RC
   * @return cardMedia
   **/
  @Schema(description = "Medios de tarjeta autorizados configurados para RC")
      @Valid
    public List<OprcCardMedium> getCardMedia() {
    return cardMedia;
  }

  public void setCardMedia(List<OprcCardMedium> cardMedia) {
    this.cardMedia = cardMedia;
  }

  public OprcPaymentOptions cardBanks(List<OprcValueNameOption> cardBanks) {
    this.cardBanks = cardBanks;
    return this;
  }

  public OprcPaymentOptions addCardBanksItem(OprcValueNameOption cardBanksItem) {
    if (this.cardBanks == null) {
      this.cardBanks = new ArrayList<>();
    }
    this.cardBanks.add(cardBanksItem);
    return this;
  }

  /**
   * Get cardBanks
   * @return cardBanks
   **/
  @Schema(description = "")
      @Valid
    public List<OprcValueNameOption> getCardBanks() {
    return cardBanks;
  }

  public void setCardBanks(List<OprcValueNameOption> cardBanks) {
    this.cardBanks = cardBanks;
  }

  public OprcPaymentOptions thirdPartyCheckSources(List<OprcThirdPartyCheckSource> thirdPartyCheckSources) {
    this.thirdPartyCheckSources = thirdPartyCheckSources;
    return this;
  }

  public OprcPaymentOptions addThirdPartyCheckSourcesItem(OprcThirdPartyCheckSource thirdPartyCheckSourcesItem) {
    if (this.thirdPartyCheckSources == null) {
      this.thirdPartyCheckSources = new ArrayList<>();
    }
    this.thirdPartyCheckSources.add(thirdPartyCheckSourcesItem);
    return this;
  }

  /**
   * Get thirdPartyCheckSources
   * @return thirdPartyCheckSources
   **/
  @Schema(description = "")
      @Valid
    public List<OprcThirdPartyCheckSource> getThirdPartyCheckSources() {
    return thirdPartyCheckSources;
  }

  public void setThirdPartyCheckSources(List<OprcThirdPartyCheckSource> thirdPartyCheckSources) {
    this.thirdPartyCheckSources = thirdPartyCheckSources;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcPaymentOptions oprcPaymentOptions = (OprcPaymentOptions) o;
    return Objects.equals(this.currencyId, oprcPaymentOptions.currencyId) &&
        Objects.equals(this.dimensions, oprcPaymentOptions.dimensions) &&
        Objects.equals(this.availableTypes, oprcPaymentOptions.availableTypes) &&
        Objects.equals(this.cashAccounts, oprcPaymentOptions.cashAccounts) &&
        Objects.equals(this.bankAccounts, oprcPaymentOptions.bankAccounts) &&
        Objects.equals(this.cashMedia, oprcPaymentOptions.cashMedia) &&
        Objects.equals(this.transferMedia, oprcPaymentOptions.transferMedia) &&
        Objects.equals(this.creditMedia, oprcPaymentOptions.creditMedia) &&
        Objects.equals(this.advanceMedia, oprcPaymentOptions.advanceMedia) &&
        Objects.equals(this.creditSources, oprcPaymentOptions.creditSources) &&
        Objects.equals(this.advancePaymentSources, oprcPaymentOptions.advancePaymentSources) &&
        Objects.equals(this.advanceCashSources, oprcPaymentOptions.advanceCashSources) &&
        Objects.equals(this.checkAccounts, oprcPaymentOptions.checkAccounts) &&
        Objects.equals(this.checkBanks, oprcPaymentOptions.checkBanks) &&
        Objects.equals(this.checkMedia, oprcPaymentOptions.checkMedia) &&
        Objects.equals(this.withholdingMedia, oprcPaymentOptions.withholdingMedia) &&
        Objects.equals(this.withholdingSchemas, oprcPaymentOptions.withholdingSchemas) &&
        Objects.equals(this.cardMedia, oprcPaymentOptions.cardMedia) &&
        Objects.equals(this.cardBanks, oprcPaymentOptions.cardBanks) &&
        Objects.equals(this.thirdPartyCheckSources, oprcPaymentOptions.thirdPartyCheckSources);
  }

  @Override
  public int hashCode() {
    return Objects.hash(currencyId, dimensions, availableTypes, cashAccounts, bankAccounts, cashMedia, transferMedia, creditMedia, advanceMedia, creditSources, advancePaymentSources, advanceCashSources, checkAccounts, checkBanks, checkMedia, withholdingMedia, withholdingSchemas, cardMedia, cardBanks, thirdPartyCheckSources);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcPaymentOptions {\n");
    
    sb.append("    currencyId: ").append(toIndentedString(currencyId)).append("\n");
    sb.append("    dimensions: ").append(toIndentedString(dimensions)).append("\n");
    sb.append("    availableTypes: ").append(toIndentedString(availableTypes)).append("\n");
    sb.append("    cashAccounts: ").append(toIndentedString(cashAccounts)).append("\n");
    sb.append("    bankAccounts: ").append(toIndentedString(bankAccounts)).append("\n");
    sb.append("    cashMedia: ").append(toIndentedString(cashMedia)).append("\n");
    sb.append("    transferMedia: ").append(toIndentedString(transferMedia)).append("\n");
    sb.append("    creditMedia: ").append(toIndentedString(creditMedia)).append("\n");
    sb.append("    advanceMedia: ").append(toIndentedString(advanceMedia)).append("\n");
    sb.append("    creditSources: ").append(toIndentedString(creditSources)).append("\n");
    sb.append("    advancePaymentSources: ").append(toIndentedString(advancePaymentSources)).append("\n");
    sb.append("    advanceCashSources: ").append(toIndentedString(advanceCashSources)).append("\n");
    sb.append("    checkAccounts: ").append(toIndentedString(checkAccounts)).append("\n");
    sb.append("    checkBanks: ").append(toIndentedString(checkBanks)).append("\n");
    sb.append("    checkMedia: ").append(toIndentedString(checkMedia)).append("\n");
    sb.append("    withholdingMedia: ").append(toIndentedString(withholdingMedia)).append("\n");
    sb.append("    withholdingSchemas: ").append(toIndentedString(withholdingSchemas)).append("\n");
    sb.append("    cardMedia: ").append(toIndentedString(cardMedia)).append("\n");
    sb.append("    cardBanks: ").append(toIndentedString(cardBanks)).append("\n");
    sb.append("    thirdPartyCheckSources: ").append(toIndentedString(thirdPartyCheckSources)).append("\n");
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
