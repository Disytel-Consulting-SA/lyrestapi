package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * SaleResult
 */
@Validated



public class SaleResult   {
  @JsonProperty("created")
  private Boolean created = null;

  @JsonProperty("c_order_id")
  private Integer cOrderId = null;

  @JsonProperty("c_invoice_id")
  private Integer cInvoiceId = null;

  @JsonProperty("m_inout_id")
  private Integer mInoutId = null;

  public SaleResult created(Boolean created) {
    this.created = created;
    return this;
  }

  /**
   * true si se crearon los documentos; false si la venta ya existia (reintento)
   * @return created
   **/
  @Schema(description = "true si se crearon los documentos; false si la venta ya existia (reintento)")
  
    public Boolean isCreated() {
    return created;
  }

  public void setCreated(Boolean created) {
    this.created = created;
  }

  public SaleResult cOrderId(Integer cOrderId) {
    this.cOrderId = cOrderId;
    return this;
  }

  /**
   * Pedido
   * @return cOrderId
   **/
  @Schema(description = "Pedido")
  
    public Integer getCOrderId() {
    return cOrderId;
  }

  public void setCOrderId(Integer cOrderId) {
    this.cOrderId = cOrderId;
  }

  public SaleResult cInvoiceId(Integer cInvoiceId) {
    this.cInvoiceId = cInvoiceId;
    return this;
  }

  /**
   * Factura
   * @return cInvoiceId
   **/
  @Schema(description = "Factura")
  
    public Integer getCInvoiceId() {
    return cInvoiceId;
  }

  public void setCInvoiceId(Integer cInvoiceId) {
    this.cInvoiceId = cInvoiceId;
  }

  public SaleResult mInoutId(Integer mInoutId) {
    this.mInoutId = mInoutId;
    return this;
  }

  /**
   * Remito
   * @return mInoutId
   **/
  @Schema(description = "Remito")
  
    public Integer getMInoutId() {
    return mInoutId;
  }

  public void setMInoutId(Integer mInoutId) {
    this.mInoutId = mInoutId;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    SaleResult saleResult = (SaleResult) o;
    return Objects.equals(this.created, saleResult.created) &&
        Objects.equals(this.cOrderId, saleResult.cOrderId) &&
        Objects.equals(this.cInvoiceId, saleResult.cInvoiceId) &&
        Objects.equals(this.mInoutId, saleResult.mInoutId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(created, cOrderId, cInvoiceId, mInoutId);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class SaleResult {\n");
    
    sb.append("    created: ").append(toIndentedString(created)).append("\n");
    sb.append("    cOrderId: ").append(toIndentedString(cOrderId)).append("\n");
    sb.append("    cInvoiceId: ").append(toIndentedString(cInvoiceId)).append("\n");
    sb.append("    mInoutId: ").append(toIndentedString(mInoutId)).append("\n");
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
