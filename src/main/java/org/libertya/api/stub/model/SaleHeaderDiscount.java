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
 * SaleHeaderDiscount
 */
@Validated



public class SaleHeaderDiscount   {
  @JsonProperty("kind")
  private String kind = null;

  @JsonProperty("amount")
  private BigDecimal amount = null;

  public SaleHeaderDiscount kind(String kind) {
    this.kind = kind;
    return this;
  }

  /**
   * Opcional. Origen del descuento: customer (del cliente), payment (del medio de pago) u otro
   * @return kind
   **/
  @Schema(description = "Opcional. Origen del descuento: customer (del cliente), payment (del medio de pago) u otro")
  
    public String getKind() {
    return kind;
  }

  public void setKind(String kind) {
    this.kind = kind;
  }

  public SaleHeaderDiscount amount(BigDecimal amount) {
    this.amount = amount;
    return this;
  }

  /**
   * Importe neto del descuento
   * @return amount
   **/
  @Schema(description = "Importe neto del descuento")
  
    @Valid
    public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    SaleHeaderDiscount saleHeaderDiscount = (SaleHeaderDiscount) o;
    return Objects.equals(this.kind, saleHeaderDiscount.kind) &&
        Objects.equals(this.amount, saleHeaderDiscount.amount);
  }

  @Override
  public int hashCode() {
    return Objects.hash(kind, amount);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class SaleHeaderDiscount {\n");
    
    sb.append("    kind: ").append(toIndentedString(kind)).append("\n");
    sb.append("    amount: ").append(toIndentedString(amount)).append("\n");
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
