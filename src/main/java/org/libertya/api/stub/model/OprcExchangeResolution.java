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
 * Decisión explícita sobre la diferencia de cambio calculada en el preview; se invalida si cambia el importe.
 */
@Schema(description = "Decisión explícita sobre la diferencia de cambio calculada en el preview; se invalida si cambia el importe.")
@Validated



public class OprcExchangeResolution   {
  @JsonProperty("amount")
  private BigDecimal amount = null;

  @JsonProperty("emit")
  private Boolean emit = null;

  @JsonProperty("include")
  private Boolean include = null;

  @JsonProperty("document_type_id")
  private Integer documentTypeId = 0;

  public OprcExchangeResolution amount(BigDecimal amount) {
    this.amount = amount;
    return this;
  }

  /**
   * Get amount
   * @return amount
   **/
  @Schema(required = true, description = "")
      @NotNull

    @Valid
    public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  public OprcExchangeResolution emit(Boolean emit) {
    this.emit = emit;
    return this;
  }

  /**
   * Get emit
   * @return emit
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Boolean isEmit() {
    return emit;
  }

  public void setEmit(Boolean emit) {
    this.emit = emit;
  }

  public OprcExchangeResolution include(Boolean include) {
    this.include = include;
    return this;
  }

  /**
   * Get include
   * @return include
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Boolean isInclude() {
    return include;
  }

  public void setInclude(Boolean include) {
    this.include = include;
  }

  public OprcExchangeResolution documentTypeId(Integer documentTypeId) {
    this.documentTypeId = documentTypeId;
    return this;
  }

  /**
   * Get documentTypeId
   * @return documentTypeId
   **/
  @Schema(description = "")
  
    public Integer getDocumentTypeId() {
    return documentTypeId;
  }

  public void setDocumentTypeId(Integer documentTypeId) {
    this.documentTypeId = documentTypeId;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcExchangeResolution oprcExchangeResolution = (OprcExchangeResolution) o;
    return Objects.equals(this.amount, oprcExchangeResolution.amount) &&
        Objects.equals(this.emit, oprcExchangeResolution.emit) &&
        Objects.equals(this.include, oprcExchangeResolution.include) &&
        Objects.equals(this.documentTypeId, oprcExchangeResolution.documentTypeId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(amount, emit, include, documentTypeId);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcExchangeResolution {\n");
    
    sb.append("    amount: ").append(toIndentedString(amount)).append("\n");
    sb.append("    emit: ").append(toIndentedString(emit)).append("\n");
    sb.append("    include: ").append(toIndentedString(include)).append("\n");
    sb.append("    documentTypeId: ").append(toIndentedString(documentTypeId)).append("\n");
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
