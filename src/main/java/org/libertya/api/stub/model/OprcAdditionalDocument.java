package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcAdditionalDocument
 */
@Validated



public class OprcAdditionalDocument   {
  @JsonProperty("invoice_id")
  private Integer invoiceId = null;

  @JsonProperty("document_no")
  private String documentNo = null;

  /**
   * Gets or Sets kind
   */
  public enum KindEnum {
    CREDIT("credit"),
    
    DEBIT("debit");

    private String value;

    KindEnum(String value) {
      this.value = value;
    }

    @Override
    @JsonValue
    public String toString() {
      return String.valueOf(value);
    }

    @JsonCreator
    public static KindEnum fromValue(String text) {
      for (KindEnum b : KindEnum.values()) {
        if (String.valueOf(b.value).equals(text)) {
          return b;
        }
      }
      return null;
    }
  }
  @JsonProperty("kind")
  private KindEnum kind = null;

  @JsonProperty("printable")
  private Boolean printable = null;

  public OprcAdditionalDocument invoiceId(Integer invoiceId) {
    this.invoiceId = invoiceId;
    return this;
  }

  /**
   * Get invoiceId
   * @return invoiceId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getInvoiceId() {
    return invoiceId;
  }

  public void setInvoiceId(Integer invoiceId) {
    this.invoiceId = invoiceId;
  }

  public OprcAdditionalDocument documentNo(String documentNo) {
    this.documentNo = documentNo;
    return this;
  }

  /**
   * Get documentNo
   * @return documentNo
   **/
  @Schema(required = true, description = "")
      @NotNull

    public String getDocumentNo() {
    return documentNo;
  }

  public void setDocumentNo(String documentNo) {
    this.documentNo = documentNo;
  }

  public OprcAdditionalDocument kind(KindEnum kind) {
    this.kind = kind;
    return this;
  }

  /**
   * Get kind
   * @return kind
   **/
  @Schema(required = true, description = "")
      @NotNull

    public KindEnum getKind() {
    return kind;
  }

  public void setKind(KindEnum kind) {
    this.kind = kind;
  }

  public OprcAdditionalDocument printable(Boolean printable) {
    this.printable = printable;
    return this;
  }

  /**
   * False para comprobantes que requieren impresión fiscal
   * @return printable
   **/
  @Schema(required = true, description = "False para comprobantes que requieren impresión fiscal")
      @NotNull

    public Boolean isPrintable() {
    return printable;
  }

  public void setPrintable(Boolean printable) {
    this.printable = printable;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcAdditionalDocument oprcAdditionalDocument = (OprcAdditionalDocument) o;
    return Objects.equals(this.invoiceId, oprcAdditionalDocument.invoiceId) &&
        Objects.equals(this.documentNo, oprcAdditionalDocument.documentNo) &&
        Objects.equals(this.kind, oprcAdditionalDocument.kind) &&
        Objects.equals(this.printable, oprcAdditionalDocument.printable);
  }

  @Override
  public int hashCode() {
    return Objects.hash(invoiceId, documentNo, kind, printable);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcAdditionalDocument {\n");
    
    sb.append("    invoiceId: ").append(toIndentedString(invoiceId)).append("\n");
    sb.append("    documentNo: ").append(toIndentedString(documentNo)).append("\n");
    sb.append("    kind: ").append(toIndentedString(kind)).append("\n");
    sb.append("    printable: ").append(toIndentedString(printable)).append("\n");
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
