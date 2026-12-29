package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.OprcAdditionalDocument;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * OprcIssueResponse
 */
@Validated



public class OprcIssueResponse   {
  @JsonProperty("allocation_id")
  private Integer allocationId = null;

  @JsonProperty("document_no")
  private String documentNo = null;

  /**
   * Gets or Sets docStatus
   */
  public enum DocStatusEnum {
    CO("CO"),
    
    CL("CL");

    private String value;

    DocStatusEnum(String value) {
      this.value = value;
    }

    @Override
    @JsonValue
    public String toString() {
      return String.valueOf(value);
    }

    @JsonCreator
    public static DocStatusEnum fromValue(String text) {
      for (DocStatusEnum b : DocStatusEnum.values()) {
        if (String.valueOf(b.value).equals(text)) {
          return b;
        }
      }
      return null;
    }
  }
  @JsonProperty("doc_status")
  private DocStatusEnum docStatus = null;

  @JsonProperty("additional_documents")
  @Valid
  private List<OprcAdditionalDocument> additionalDocuments = null;

  @JsonProperty("additional_documents_warning")
  private String additionalDocumentsWarning = null;

  public OprcIssueResponse allocationId(Integer allocationId) {
    this.allocationId = allocationId;
    return this;
  }

  /**
   * Get allocationId
   * @return allocationId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getAllocationId() {
    return allocationId;
  }

  public void setAllocationId(Integer allocationId) {
    this.allocationId = allocationId;
  }

  public OprcIssueResponse documentNo(String documentNo) {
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

  public OprcIssueResponse docStatus(DocStatusEnum docStatus) {
    this.docStatus = docStatus;
    return this;
  }

  /**
   * Get docStatus
   * @return docStatus
   **/
  @Schema(required = true, description = "")
      @NotNull

    public DocStatusEnum getDocStatus() {
    return docStatus;
  }

  public void setDocStatus(DocStatusEnum docStatus) {
    this.docStatus = docStatus;
  }

  public OprcIssueResponse additionalDocuments(List<OprcAdditionalDocument> additionalDocuments) {
    this.additionalDocuments = additionalDocuments;
    return this;
  }

  public OprcIssueResponse addAdditionalDocumentsItem(OprcAdditionalDocument additionalDocumentsItem) {
    if (this.additionalDocuments == null) {
      this.additionalDocuments = new ArrayList<>();
    }
    this.additionalDocuments.add(additionalDocumentsItem);
    return this;
  }

  /**
   * Documentos adicionales de descuento/recargo generados por CORE durante el RC y accesibles al perfil.
   * @return additionalDocuments
   **/
  @Schema(description = "Documentos adicionales de descuento/recargo generados por CORE durante el RC y accesibles al perfil.")
      @Valid
    public List<OprcAdditionalDocument> getAdditionalDocuments() {
    return additionalDocuments;
  }

  public void setAdditionalDocuments(List<OprcAdditionalDocument> additionalDocuments) {
    this.additionalDocuments = additionalDocuments;
  }

  public OprcIssueResponse additionalDocumentsWarning(String additionalDocumentsWarning) {
    this.additionalDocumentsWarning = additionalDocumentsWarning;
    return this;
  }

  /**
   * Aviso de recuperación de documentos adicionales; no invalida la emisión confirmada.
   * @return additionalDocumentsWarning
   **/
  @Schema(description = "Aviso de recuperación de documentos adicionales; no invalida la emisión confirmada.")
  
    public String getAdditionalDocumentsWarning() {
    return additionalDocumentsWarning;
  }

  public void setAdditionalDocumentsWarning(String additionalDocumentsWarning) {
    this.additionalDocumentsWarning = additionalDocumentsWarning;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcIssueResponse oprcIssueResponse = (OprcIssueResponse) o;
    return Objects.equals(this.allocationId, oprcIssueResponse.allocationId) &&
        Objects.equals(this.documentNo, oprcIssueResponse.documentNo) &&
        Objects.equals(this.docStatus, oprcIssueResponse.docStatus) &&
        Objects.equals(this.additionalDocuments, oprcIssueResponse.additionalDocuments) &&
        Objects.equals(this.additionalDocumentsWarning, oprcIssueResponse.additionalDocumentsWarning);
  }

  @Override
  public int hashCode() {
    return Objects.hash(allocationId, documentNo, docStatus, additionalDocuments, additionalDocumentsWarning);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcIssueResponse {\n");
    
    sb.append("    allocationId: ").append(toIndentedString(allocationId)).append("\n");
    sb.append("    documentNo: ").append(toIndentedString(documentNo)).append("\n");
    sb.append("    docStatus: ").append(toIndentedString(docStatus)).append("\n");
    sb.append("    additionalDocuments: ").append(toIndentedString(additionalDocuments)).append("\n");
    sb.append("    additionalDocumentsWarning: ").append(toIndentedString(additionalDocumentsWarning)).append("\n");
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
