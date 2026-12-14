package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.SaleHeaderDiscount;
import org.libertya.api.stub.model.SaleInvoice;
import org.libertya.api.stub.model.SaleLine;
import org.libertya.api.stub.model.SaleTax;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Venta de mostrador ya emitida en otro sistema: la factura ya tiene numero y CAE, y la mercaderia ya se entrego. Todos los ids son de Libertya. Todos los campos son obligatorios salvo los que dicen lo contrario; si falta alguno, la respuesta es 409 con el detalle. 
 */
@Schema(description = "Venta de mostrador ya emitida en otro sistema: la factura ya tiene numero y CAE, y la mercaderia ya se entrego. Todos los ids son de Libertya. Todos los campos son obligatorios salvo los que dicen lo contrario; si falta alguno, la respuesta es 409 con el detalle. ")
@Validated



public class Sale   {
  @JsonProperty("externalsource")
  private String externalsource = null;

  @JsonProperty("externalid")
  private String externalid = null;

  @JsonProperty("c_pos_id")
  private Integer cPosId = null;

  @JsonProperty("m_warehouse_id")
  private Integer mWarehouseId = null;

  @JsonProperty("dateinvoiced")
  private String dateinvoiced = null;

  @JsonProperty("c_bpartner_id")
  private Integer cBpartnerId = null;

  @JsonProperty("c_bpartner_location_id")
  private Integer cBpartnerLocationId = null;

  @JsonProperty("invoice")
  private SaleInvoice invoice = null;

  @JsonProperty("lines")
  @Valid
  private List<SaleLine> lines = null;

  @JsonProperty("headerdiscounts")
  @Valid
  private List<SaleHeaderDiscount> headerdiscounts = null;

  @JsonProperty("taxes")
  @Valid
  private List<SaleTax> taxes = null;

  public Sale externalsource(String externalsource) {
    this.externalsource = externalsource;
    return this;
  }

  /**
   * Sistema de origen de la venta (ej. posweb). Con externalid forma la marca de la venta
   * @return externalsource
   **/
  @Schema(description = "Sistema de origen de la venta (ej. posweb). Con externalid forma la marca de la venta")
  
    public String getExternalsource() {
    return externalsource;
  }

  public void setExternalsource(String externalsource) {
    this.externalsource = externalsource;
  }

  public Sale externalid(String externalid) {
    this.externalid = externalid;
    return this;
  }

  /**
   * Identificador de la venta en el sistema de origen (ej. el id del ticket)
   * @return externalid
   **/
  @Schema(description = "Identificador de la venta en el sistema de origen (ej. el id del ticket)")
  
    public String getExternalid() {
    return externalid;
  }

  public void setExternalid(String externalid) {
    this.externalid = externalid;
  }

  public Sale cPosId(Integer cPosId) {
    this.cPosId = cPosId;
    return this;
  }

  /**
   * TPV (C_POS) de Libertya del que salen la lista de precios, el tipo de pedido y el vendedor. El tipo de remito es el del tipo de pedido 
   * @return cPosId
   **/
  @Schema(description = "TPV (C_POS) de Libertya del que salen la lista de precios, el tipo de pedido y el vendedor. El tipo de remito es el del tipo de pedido ")
  
    public Integer getCPosId() {
    return cPosId;
  }

  public void setCPosId(Integer cPosId) {
    this.cPosId = cPosId;
  }

  public Sale mWarehouseId(Integer mWarehouseId) {
    this.mWarehouseId = mWarehouseId;
    return this;
  }

  /**
   * Almacen de Libertya del que sale la mercaderia. Pedido, factura y remito van en la organizacion de este almacen 
   * @return mWarehouseId
   **/
  @Schema(description = "Almacen de Libertya del que sale la mercaderia. Pedido, factura y remito van en la organizacion de este almacen ")
  
    public Integer getMWarehouseId() {
    return mWarehouseId;
  }

  public void setMWarehouseId(Integer mWarehouseId) {
    this.mWarehouseId = mWarehouseId;
  }

  public Sale dateinvoiced(String dateinvoiced) {
    this.dateinvoiced = dateinvoiced;
    return this;
  }

  /**
   * Fecha y hora de la venta, sin zona horaria: yyyy-MM-dd HH:mm:ss (o yyyy-MM-dd)
   * @return dateinvoiced
   **/
  @Schema(description = "Fecha y hora de la venta, sin zona horaria: yyyy-MM-dd HH:mm:ss (o yyyy-MM-dd)")
  
    public String getDateinvoiced() {
    return dateinvoiced;
  }

  public void setDateinvoiced(String dateinvoiced) {
    this.dateinvoiced = dateinvoiced;
  }

  public Sale cBpartnerId(Integer cBpartnerId) {
    this.cBpartnerId = cBpartnerId;
    return this;
  }

  /**
   * Cliente
   * @return cBpartnerId
   **/
  @Schema(description = "Cliente")
  
    public Integer getCBpartnerId() {
    return cBpartnerId;
  }

  public void setCBpartnerId(Integer cBpartnerId) {
    this.cBpartnerId = cBpartnerId;
  }

  public Sale cBpartnerLocationId(Integer cBpartnerLocationId) {
    this.cBpartnerLocationId = cBpartnerLocationId;
    return this;
  }

  /**
   * Opcional. Direccion de facturacion; si no viene, la primera direccion de facturacion activa del cliente
   * @return cBpartnerLocationId
   **/
  @Schema(description = "Opcional. Direccion de facturacion; si no viene, la primera direccion de facturacion activa del cliente")
  
    public Integer getCBpartnerLocationId() {
    return cBpartnerLocationId;
  }

  public void setCBpartnerLocationId(Integer cBpartnerLocationId) {
    this.cBpartnerLocationId = cBpartnerLocationId;
  }

  public Sale invoice(SaleInvoice invoice) {
    this.invoice = invoice;
    return this;
  }

  /**
   * Get invoice
   * @return invoice
   **/
  @Schema(description = "")
  
    @Valid
    public SaleInvoice getInvoice() {
    return invoice;
  }

  public void setInvoice(SaleInvoice invoice) {
    this.invoice = invoice;
  }

  public Sale lines(List<SaleLine> lines) {
    this.lines = lines;
    return this;
  }

  public Sale addLinesItem(SaleLine linesItem) {
    if (this.lines == null) {
      this.lines = new ArrayList<>();
    }
    this.lines.add(linesItem);
    return this;
  }

  /**
   * Lineas de la venta, al menos una
   * @return lines
   **/
  @Schema(description = "Lineas de la venta, al menos una")
      @Valid
    public List<SaleLine> getLines() {
    return lines;
  }

  public void setLines(List<SaleLine> lines) {
    this.lines = lines;
  }

  public Sale headerdiscounts(List<SaleHeaderDiscount> headerdiscounts) {
    this.headerdiscounts = headerdiscounts;
    return this;
  }

  public Sale addHeaderdiscountsItem(SaleHeaderDiscount headerdiscountsItem) {
    if (this.headerdiscounts == null) {
      this.headerdiscounts = new ArrayList<>();
    }
    this.headerdiscounts.add(headerdiscountsItem);
    return this;
  }

  /**
   * Opcional. Descuentos de cabecera, netos de impuestos
   * @return headerdiscounts
   **/
  @Schema(description = "Opcional. Descuentos de cabecera, netos de impuestos")
      @Valid
    public List<SaleHeaderDiscount> getHeaderdiscounts() {
    return headerdiscounts;
  }

  public void setHeaderdiscounts(List<SaleHeaderDiscount> headerdiscounts) {
    this.headerdiscounts = headerdiscounts;
  }

  public Sale taxes(List<SaleTax> taxes) {
    this.taxes = taxes;
    return this;
  }

  public Sale addTaxesItem(SaleTax taxesItem) {
    if (this.taxes == null) {
      this.taxes = new ArrayList<>();
    }
    this.taxes.add(taxesItem);
    return this;
  }

  /**
   * IVA por alicuota y percepciones, tal como se autorizaron. Es lo que queda en los impuestos de la factura: Libertya no los recalcula 
   * @return taxes
   **/
  @Schema(description = "IVA por alicuota y percepciones, tal como se autorizaron. Es lo que queda en los impuestos de la factura: Libertya no los recalcula ")
      @Valid
    public List<SaleTax> getTaxes() {
    return taxes;
  }

  public void setTaxes(List<SaleTax> taxes) {
    this.taxes = taxes;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    Sale sale = (Sale) o;
    return Objects.equals(this.externalsource, sale.externalsource) &&
        Objects.equals(this.externalid, sale.externalid) &&
        Objects.equals(this.cPosId, sale.cPosId) &&
        Objects.equals(this.mWarehouseId, sale.mWarehouseId) &&
        Objects.equals(this.dateinvoiced, sale.dateinvoiced) &&
        Objects.equals(this.cBpartnerId, sale.cBpartnerId) &&
        Objects.equals(this.cBpartnerLocationId, sale.cBpartnerLocationId) &&
        Objects.equals(this.invoice, sale.invoice) &&
        Objects.equals(this.lines, sale.lines) &&
        Objects.equals(this.headerdiscounts, sale.headerdiscounts) &&
        Objects.equals(this.taxes, sale.taxes);
  }

  @Override
  public int hashCode() {
    return Objects.hash(externalsource, externalid, cPosId, mWarehouseId, dateinvoiced, cBpartnerId, cBpartnerLocationId, invoice, lines, headerdiscounts, taxes);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class Sale {\n");
    
    sb.append("    externalsource: ").append(toIndentedString(externalsource)).append("\n");
    sb.append("    externalid: ").append(toIndentedString(externalid)).append("\n");
    sb.append("    cPosId: ").append(toIndentedString(cPosId)).append("\n");
    sb.append("    mWarehouseId: ").append(toIndentedString(mWarehouseId)).append("\n");
    sb.append("    dateinvoiced: ").append(toIndentedString(dateinvoiced)).append("\n");
    sb.append("    cBpartnerId: ").append(toIndentedString(cBpartnerId)).append("\n");
    sb.append("    cBpartnerLocationId: ").append(toIndentedString(cBpartnerLocationId)).append("\n");
    sb.append("    invoice: ").append(toIndentedString(invoice)).append("\n");
    sb.append("    lines: ").append(toIndentedString(lines)).append("\n");
    sb.append("    headerdiscounts: ").append(toIndentedString(headerdiscounts)).append("\n");
    sb.append("    taxes: ").append(toIndentedString(taxes)).append("\n");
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
