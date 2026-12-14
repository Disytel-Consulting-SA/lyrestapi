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
 * SaleLine
 */
@Validated



public class SaleLine   {
  @JsonProperty("m_product_id")
  private Integer mProductId = null;

  @JsonProperty("qty")
  private BigDecimal qty = null;

  @JsonProperty("priceactual")
  private BigDecimal priceactual = null;

  @JsonProperty("linediscountamt")
  private BigDecimal linediscountamt = null;

  @JsonProperty("linenetamt")
  private BigDecimal linenetamt = null;

  @JsonProperty("taxamt")
  private BigDecimal taxamt = null;

  public SaleLine mProductId(Integer mProductId) {
    this.mProductId = mProductId;
    return this;
  }

  /**
   * Articulo. La alicuota de IVA sale del articulo
   * @return mProductId
   **/
  @Schema(description = "Articulo. La alicuota de IVA sale del articulo")
  
    public Integer getMProductId() {
    return mProductId;
  }

  public void setMProductId(Integer mProductId) {
    this.mProductId = mProductId;
  }

  public SaleLine qty(BigDecimal qty) {
    this.qty = qty;
    return this;
  }

  /**
   * Cantidad facturada y entregada
   * @return qty
   **/
  @Schema(description = "Cantidad facturada y entregada")
  
    @Valid
    public BigDecimal getQty() {
    return qty;
  }

  public void setQty(BigDecimal qty) {
    this.qty = qty;
  }

  public SaleLine priceactual(BigDecimal priceactual) {
    this.priceactual = priceactual;
    return this;
  }

  /**
   * Precio unitario neto de impuestos, antes del descuento de linea
   * @return priceactual
   **/
  @Schema(description = "Precio unitario neto de impuestos, antes del descuento de linea")
  
    @Valid
    public BigDecimal getPriceactual() {
    return priceactual;
  }

  public void setPriceactual(BigDecimal priceactual) {
    this.priceactual = priceactual;
  }

  public SaleLine linediscountamt(BigDecimal linediscountamt) {
    this.linediscountamt = linediscountamt;
    return this;
  }

  /**
   * Opcional. Descuento de la linea (0 si no hay)
   * @return linediscountamt
   **/
  @Schema(description = "Opcional. Descuento de la linea (0 si no hay)")
  
    @Valid
    public BigDecimal getLinediscountamt() {
    return linediscountamt;
  }

  public void setLinediscountamt(BigDecimal linediscountamt) {
    this.linediscountamt = linediscountamt;
  }

  public SaleLine linenetamt(BigDecimal linenetamt) {
    this.linenetamt = linenetamt;
    return this;
  }

  /**
   * Neto de la linea, despues del descuento de linea y antes de los descuentos de cabecera
   * @return linenetamt
   **/
  @Schema(description = "Neto de la linea, despues del descuento de linea y antes de los descuentos de cabecera")
  
    @Valid
    public BigDecimal getLinenetamt() {
    return linenetamt;
  }

  public void setLinenetamt(BigDecimal linenetamt) {
    this.linenetamt = linenetamt;
  }

  public SaleLine taxamt(BigDecimal taxamt) {
    this.taxamt = taxamt;
    return this;
  }

  /**
   * Opcional. IVA de la linea segun el sistema de origen. Es informativo: el IVA que vale es el de taxes
   * @return taxamt
   **/
  @Schema(description = "Opcional. IVA de la linea segun el sistema de origen. Es informativo: el IVA que vale es el de taxes")
  
    @Valid
    public BigDecimal getTaxamt() {
    return taxamt;
  }

  public void setTaxamt(BigDecimal taxamt) {
    this.taxamt = taxamt;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    SaleLine saleLine = (SaleLine) o;
    return Objects.equals(this.mProductId, saleLine.mProductId) &&
        Objects.equals(this.qty, saleLine.qty) &&
        Objects.equals(this.priceactual, saleLine.priceactual) &&
        Objects.equals(this.linediscountamt, saleLine.linediscountamt) &&
        Objects.equals(this.linenetamt, saleLine.linenetamt) &&
        Objects.equals(this.taxamt, saleLine.taxamt);
  }

  @Override
  public int hashCode() {
    return Objects.hash(mProductId, qty, priceactual, linediscountamt, linenetamt, taxamt);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class SaleLine {\n");
    
    sb.append("    mProductId: ").append(toIndentedString(mProductId)).append("\n");
    sb.append("    qty: ").append(toIndentedString(qty)).append("\n");
    sb.append("    priceactual: ").append(toIndentedString(priceactual)).append("\n");
    sb.append("    linediscountamt: ").append(toIndentedString(linediscountamt)).append("\n");
    sb.append("    linenetamt: ").append(toIndentedString(linenetamt)).append("\n");
    sb.append("    taxamt: ").append(toIndentedString(taxamt)).append("\n");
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
