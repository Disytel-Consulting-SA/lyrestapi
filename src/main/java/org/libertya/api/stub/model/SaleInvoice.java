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
 * Datos de la factura ya emitida
 */
@Schema(description = "Datos de la factura ya emitida")
@Validated



public class SaleInvoice   {
  @JsonProperty("c_doctype_id")
  private Integer cDoctypeId = null;

  @JsonProperty("documentno")
  private String documentno = null;

  @JsonProperty("cae")
  private String cae = null;

  @JsonProperty("vtocae")
  private String vtocae = null;

  @JsonProperty("netamount")
  private BigDecimal netamount = null;

  @JsonProperty("taxamount")
  private BigDecimal taxamount = null;

  @JsonProperty("perceptionamount")
  private BigDecimal perceptionamount = null;

  @JsonProperty("grandtotal")
  private BigDecimal grandtotal = null;

  public SaleInvoice cDoctypeId(Integer cDoctypeId) {
    this.cDoctypeId = cDoctypeId;
    return this;
  }

  /**
   * Tipo de documento de la factura. Tiene que ser una factura de venta de subtipo Fiscal (SF), ni electronica ni de impresora fiscal, con la letra y el punto de venta del documentno 
   * @return cDoctypeId
   **/
  @Schema(description = "Tipo de documento de la factura. Tiene que ser una factura de venta de subtipo Fiscal (SF), ni electronica ni de impresora fiscal, con la letra y el punto de venta del documentno ")
  
    public Integer getCDoctypeId() {
    return cDoctypeId;
  }

  public void setCDoctypeId(Integer cDoctypeId) {
    this.cDoctypeId = cDoctypeId;
  }

  public SaleInvoice documentno(String documentno) {
    this.documentno = documentno;
    return this;
  }

  /**
   * Numero de la factura: letra + punto de venta (4 digitos) + numero (8 digitos). Ej. B000900000042
   * @return documentno
   **/
  @Schema(description = "Numero de la factura: letra + punto de venta (4 digitos) + numero (8 digitos). Ej. B000900000042")
  
    public String getDocumentno() {
    return documentno;
  }

  public void setDocumentno(String documentno) {
    this.documentno = documentno;
  }

  public SaleInvoice cae(String cae) {
    this.cae = cae;
    return this;
  }

  /**
   * Opcional. CAE de la factura. Se guarda tal cual; no se pide nada a AFIP
   * @return cae
   **/
  @Schema(description = "Opcional. CAE de la factura. Se guarda tal cual; no se pide nada a AFIP")
  
    public String getCae() {
    return cae;
  }

  public void setCae(String cae) {
    this.cae = cae;
  }

  public SaleInvoice vtocae(String vtocae) {
    this.vtocae = vtocae;
    return this;
  }

  /**
   * Opcional. Vencimiento del CAE: yyyy-MM-dd
   * @return vtocae
   **/
  @Schema(description = "Opcional. Vencimiento del CAE: yyyy-MM-dd")
  
    public String getVtocae() {
    return vtocae;
  }

  public void setVtocae(String vtocae) {
    this.vtocae = vtocae;
  }

  public SaleInvoice netamount(BigDecimal netamount) {
    this.netamount = netamount;
    return this;
  }

  /**
   * Neto autorizado, despues de los descuentos de cabecera
   * @return netamount
   **/
  @Schema(description = "Neto autorizado, despues de los descuentos de cabecera")
  
    @Valid
    public BigDecimal getNetamount() {
    return netamount;
  }

  public void setNetamount(BigDecimal netamount) {
    this.netamount = netamount;
  }

  public SaleInvoice taxamount(BigDecimal taxamount) {
    this.taxamount = taxamount;
    return this;
  }

  /**
   * IVA autorizado
   * @return taxamount
   **/
  @Schema(description = "IVA autorizado")
  
    @Valid
    public BigDecimal getTaxamount() {
    return taxamount;
  }

  public void setTaxamount(BigDecimal taxamount) {
    this.taxamount = taxamount;
  }

  public SaleInvoice perceptionamount(BigDecimal perceptionamount) {
    this.perceptionamount = perceptionamount;
    return this;
  }

  /**
   * Percepciones autorizadas (0 si no hay)
   * @return perceptionamount
   **/
  @Schema(description = "Percepciones autorizadas (0 si no hay)")
  
    @Valid
    public BigDecimal getPerceptionamount() {
    return perceptionamount;
  }

  public void setPerceptionamount(BigDecimal perceptionamount) {
    this.perceptionamount = perceptionamount;
  }

  public SaleInvoice grandtotal(BigDecimal grandtotal) {
    this.grandtotal = grandtotal;
    return this;
  }

  /**
   * Total autorizado
   * @return grandtotal
   **/
  @Schema(description = "Total autorizado")
  
    @Valid
    public BigDecimal getGrandtotal() {
    return grandtotal;
  }

  public void setGrandtotal(BigDecimal grandtotal) {
    this.grandtotal = grandtotal;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    SaleInvoice saleInvoice = (SaleInvoice) o;
    return Objects.equals(this.cDoctypeId, saleInvoice.cDoctypeId) &&
        Objects.equals(this.documentno, saleInvoice.documentno) &&
        Objects.equals(this.cae, saleInvoice.cae) &&
        Objects.equals(this.vtocae, saleInvoice.vtocae) &&
        Objects.equals(this.netamount, saleInvoice.netamount) &&
        Objects.equals(this.taxamount, saleInvoice.taxamount) &&
        Objects.equals(this.perceptionamount, saleInvoice.perceptionamount) &&
        Objects.equals(this.grandtotal, saleInvoice.grandtotal);
  }

  @Override
  public int hashCode() {
    return Objects.hash(cDoctypeId, documentno, cae, vtocae, netamount, taxamount, perceptionamount, grandtotal);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class SaleInvoice {\n");
    
    sb.append("    cDoctypeId: ").append(toIndentedString(cDoctypeId)).append("\n");
    sb.append("    documentno: ").append(toIndentedString(documentno)).append("\n");
    sb.append("    cae: ").append(toIndentedString(cae)).append("\n");
    sb.append("    vtocae: ").append(toIndentedString(vtocae)).append("\n");
    sb.append("    netamount: ").append(toIndentedString(netamount)).append("\n");
    sb.append("    taxamount: ").append(toIndentedString(taxamount)).append("\n");
    sb.append("    perceptionamount: ").append(toIndentedString(perceptionamount)).append("\n");
    sb.append("    grandtotal: ").append(toIndentedString(grandtotal)).append("\n");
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
