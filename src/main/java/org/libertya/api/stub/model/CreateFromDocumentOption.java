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
 * CreateFromDocumentOption
 */
@Validated



public class CreateFromDocumentOption   {
  @JsonProperty("id")
  private Integer id = null;

  @JsonProperty("document_no")
  private String documentNo = null;

  @JsonProperty("date")
  private String date = null;

  @JsonProperty("total")
  private BigDecimal total = null;

  public CreateFromDocumentOption id(Integer id) {
    this.id = id;
    return this;
  }

  /**
   * Get id
   * @return id
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public CreateFromDocumentOption documentNo(String documentNo) {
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

  public CreateFromDocumentOption date(String date) {
    this.date = date;
    return this;
  }

  /**
   * Get date
   * @return date
   **/
  @Schema(required = true, description = "")
      @NotNull

    public String getDate() {
    return date;
  }

  public void setDate(String date) {
    this.date = date;
  }

  public CreateFromDocumentOption total(BigDecimal total) {
    this.total = total;
    return this;
  }

  /**
   * Total del documento cuando corresponda; los remitos no poseen total monetario
   * @return total
   **/
  @Schema(required = true, description = "Total del documento cuando corresponda; los remitos no poseen total monetario")
      @NotNull

    @Valid
    public BigDecimal getTotal() {
    return total;
  }

  public void setTotal(BigDecimal total) {
    this.total = total;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    CreateFromDocumentOption createFromDocumentOption = (CreateFromDocumentOption) o;
    return Objects.equals(this.id, createFromDocumentOption.id) &&
        Objects.equals(this.documentNo, createFromDocumentOption.documentNo) &&
        Objects.equals(this.date, createFromDocumentOption.date) &&
        Objects.equals(this.total, createFromDocumentOption.total);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, documentNo, date, total);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class CreateFromDocumentOption {\n");
    
    sb.append("    id: ").append(toIndentedString(id)).append("\n");
    sb.append("    documentNo: ").append(toIndentedString(documentNo)).append("\n");
    sb.append("    date: ").append(toIndentedString(date)).append("\n");
    sb.append("    total: ").append(toIndentedString(total)).append("\n");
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
