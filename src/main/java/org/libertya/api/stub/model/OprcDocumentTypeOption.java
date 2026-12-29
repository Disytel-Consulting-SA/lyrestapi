package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcDocumentTypeOption
 */
@Validated



public class OprcDocumentTypeOption   {
  @JsonProperty("id")
  private Integer id = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("key")
  private String key = null;

  @JsonProperty("next_document_no")
  private String nextDocumentNo = null;

  public OprcDocumentTypeOption id(Integer id) {
    this.id = id;
    return this;
  }

  /**
   * Get id
   * @return id
   **/
  @Schema(description = "")
  
    public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public OprcDocumentTypeOption name(String name) {
    this.name = name;
    return this;
  }

  /**
   * Get name
   * @return name
   **/
  @Schema(description = "")
  
    public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public OprcDocumentTypeOption key(String key) {
    this.key = key;
    return this;
  }

  /**
   * Get key
   * @return key
   **/
  @Schema(description = "")
  
    public String getKey() {
    return key;
  }

  public void setKey(String key) {
    this.key = key;
  }

  public OprcDocumentTypeOption nextDocumentNo(String nextDocumentNo) {
    this.nextDocumentNo = nextDocumentNo;
    return this;
  }

  /**
   * Próximo número provisorio sin reserva ni incremento de secuencia
   * @return nextDocumentNo
   **/
  @Schema(description = "Próximo número provisorio sin reserva ni incremento de secuencia")
  
    public String getNextDocumentNo() {
    return nextDocumentNo;
  }

  public void setNextDocumentNo(String nextDocumentNo) {
    this.nextDocumentNo = nextDocumentNo;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcDocumentTypeOption oprcDocumentTypeOption = (OprcDocumentTypeOption) o;
    return Objects.equals(this.id, oprcDocumentTypeOption.id) &&
        Objects.equals(this.name, oprcDocumentTypeOption.name) &&
        Objects.equals(this.key, oprcDocumentTypeOption.key) &&
        Objects.equals(this.nextDocumentNo, oprcDocumentTypeOption.nextDocumentNo);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, key, nextDocumentNo);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcDocumentTypeOption {\n");
    
    sb.append("    id: ").append(toIndentedString(id)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    key: ").append(toIndentedString(key)).append("\n");
    sb.append("    nextDocumentNo: ").append(toIndentedString(nextDocumentNo)).append("\n");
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
