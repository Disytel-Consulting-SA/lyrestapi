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
 * CreateFromLine
 */
@Validated



public class CreateFromLine   {
  @JsonProperty("id")
  private Integer id = null;

  @JsonProperty("line_no")
  private Integer lineNo = null;

  @JsonProperty("item_code")
  private String itemCode = null;

  @JsonProperty("product_name")
  private String productName = null;

  @JsonProperty("description")
  private String description = null;

  @JsonProperty("instance_name")
  private String instanceName = null;

  @JsonProperty("uom")
  private String uom = null;

  @JsonProperty("quantity")
  private BigDecimal quantity = null;

  @JsonProperty("remaining_quantity")
  private BigDecimal remainingQuantity = null;

  public CreateFromLine id(Integer id) {
    this.id = id;
    return this;
  }

  /**
   * Identidad de la línea del pedido o factura origen
   * @return id
   **/
  @Schema(required = true, description = "Identidad de la línea del pedido o factura origen")
      @NotNull

    public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public CreateFromLine lineNo(Integer lineNo) {
    this.lineNo = lineNo;
    return this;
  }

  /**
   * Get lineNo
   * @return lineNo
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getLineNo() {
    return lineNo;
  }

  public void setLineNo(Integer lineNo) {
    this.lineNo = lineNo;
  }

  public CreateFromLine itemCode(String itemCode) {
    this.itemCode = itemCode;
    return this;
  }

  /**
   * Get itemCode
   * @return itemCode
   **/
  @Schema(description = "")
  
    public String getItemCode() {
    return itemCode;
  }

  public void setItemCode(String itemCode) {
    this.itemCode = itemCode;
  }

  public CreateFromLine productName(String productName) {
    this.productName = productName;
    return this;
  }

  /**
   * Get productName
   * @return productName
   **/
  @Schema(description = "")
  
    public String getProductName() {
    return productName;
  }

  public void setProductName(String productName) {
    this.productName = productName;
  }

  public CreateFromLine description(String description) {
    this.description = description;
    return this;
  }

  /**
   * Get description
   * @return description
   **/
  @Schema(description = "")
  
    public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public CreateFromLine instanceName(String instanceName) {
    this.instanceName = instanceName;
    return this;
  }

  /**
   * Get instanceName
   * @return instanceName
   **/
  @Schema(description = "")
  
    public String getInstanceName() {
    return instanceName;
  }

  public void setInstanceName(String instanceName) {
    this.instanceName = instanceName;
  }

  public CreateFromLine uom(String uom) {
    this.uom = uom;
    return this;
  }

  /**
   * Get uom
   * @return uom
   **/
  @Schema(description = "")
  
    public String getUom() {
    return uom;
  }

  public void setUom(String uom) {
    this.uom = uom;
  }

  public CreateFromLine quantity(BigDecimal quantity) {
    this.quantity = quantity;
    return this;
  }

  /**
   * Get quantity
   * @return quantity
   **/
  @Schema(required = true, description = "")
      @NotNull

    @Valid
    public BigDecimal getQuantity() {
    return quantity;
  }

  public void setQuantity(BigDecimal quantity) {
    this.quantity = quantity;
  }

  public CreateFromLine remainingQuantity(BigDecimal remainingQuantity) {
    this.remainingQuantity = remainingQuantity;
    return this;
  }

  /**
   * Get remainingQuantity
   * @return remainingQuantity
   **/
  @Schema(required = true, description = "")
      @NotNull

    @Valid
    public BigDecimal getRemainingQuantity() {
    return remainingQuantity;
  }

  public void setRemainingQuantity(BigDecimal remainingQuantity) {
    this.remainingQuantity = remainingQuantity;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    CreateFromLine createFromLine = (CreateFromLine) o;
    return Objects.equals(this.id, createFromLine.id) &&
        Objects.equals(this.lineNo, createFromLine.lineNo) &&
        Objects.equals(this.itemCode, createFromLine.itemCode) &&
        Objects.equals(this.productName, createFromLine.productName) &&
        Objects.equals(this.description, createFromLine.description) &&
        Objects.equals(this.instanceName, createFromLine.instanceName) &&
        Objects.equals(this.uom, createFromLine.uom) &&
        Objects.equals(this.quantity, createFromLine.quantity) &&
        Objects.equals(this.remainingQuantity, createFromLine.remainingQuantity);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, lineNo, itemCode, productName, description, instanceName, uom, quantity, remainingQuantity);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class CreateFromLine {\n");
    
    sb.append("    id: ").append(toIndentedString(id)).append("\n");
    sb.append("    lineNo: ").append(toIndentedString(lineNo)).append("\n");
    sb.append("    itemCode: ").append(toIndentedString(itemCode)).append("\n");
    sb.append("    productName: ").append(toIndentedString(productName)).append("\n");
    sb.append("    description: ").append(toIndentedString(description)).append("\n");
    sb.append("    instanceName: ").append(toIndentedString(instanceName)).append("\n");
    sb.append("    uom: ").append(toIndentedString(uom)).append("\n");
    sb.append("    quantity: ").append(toIndentedString(quantity)).append("\n");
    sb.append("    remainingQuantity: ").append(toIndentedString(remainingQuantity)).append("\n");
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
