package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.CreateFromDocumentOption;
import org.libertya.api.stub.model.CreateFromSourceType;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * CreateFromSources
 */
@Validated



public class CreateFromSources   {
  @JsonProperty("sales_transaction")
  private Boolean salesTransaction = null;

  @JsonProperty("bpartner_id")
  private Integer bpartnerId = null;

  @JsonProperty("warehouse_id")
  private Integer warehouseId = null;

  @JsonProperty("source_types")
  @Valid
  private List<CreateFromSourceType> sourceTypes = new ArrayList<>();

  @JsonProperty("documents")
  @Valid
  private List<CreateFromDocumentOption> documents = new ArrayList<>();

  public CreateFromSources salesTransaction(Boolean salesTransaction) {
    this.salesTransaction = salesTransaction;
    return this;
  }

  /**
   * Get salesTransaction
   * @return salesTransaction
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Boolean isSalesTransaction() {
    return salesTransaction;
  }

  public void setSalesTransaction(Boolean salesTransaction) {
    this.salesTransaction = salesTransaction;
  }

  public CreateFromSources bpartnerId(Integer bpartnerId) {
    this.bpartnerId = bpartnerId;
    return this;
  }

  /**
   * Get bpartnerId
   * @return bpartnerId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getBpartnerId() {
    return bpartnerId;
  }

  public void setBpartnerId(Integer bpartnerId) {
    this.bpartnerId = bpartnerId;
  }

  public CreateFromSources warehouseId(Integer warehouseId) {
    this.warehouseId = warehouseId;
    return this;
  }

  /**
   * Get warehouseId
   * @return warehouseId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getWarehouseId() {
    return warehouseId;
  }

  public void setWarehouseId(Integer warehouseId) {
    this.warehouseId = warehouseId;
  }

  public CreateFromSources sourceTypes(List<CreateFromSourceType> sourceTypes) {
    this.sourceTypes = sourceTypes;
    return this;
  }

  public CreateFromSources addSourceTypesItem(CreateFromSourceType sourceTypesItem) {
    this.sourceTypes.add(sourceTypesItem);
    return this;
  }

  /**
   * Get sourceTypes
   * @return sourceTypes
   **/
  @Schema(required = true, description = "")
      @NotNull
    @Valid
    public List<CreateFromSourceType> getSourceTypes() {
    return sourceTypes;
  }

  public void setSourceTypes(List<CreateFromSourceType> sourceTypes) {
    this.sourceTypes = sourceTypes;
  }

  public CreateFromSources documents(List<CreateFromDocumentOption> documents) {
    this.documents = documents;
    return this;
  }

  public CreateFromSources addDocumentsItem(CreateFromDocumentOption documentsItem) {
    this.documents.add(documentsItem);
    return this;
  }

  /**
   * Get documents
   * @return documents
   **/
  @Schema(required = true, description = "")
      @NotNull
    @Valid
    public List<CreateFromDocumentOption> getDocuments() {
    return documents;
  }

  public void setDocuments(List<CreateFromDocumentOption> documents) {
    this.documents = documents;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    CreateFromSources createFromSources = (CreateFromSources) o;
    return Objects.equals(this.salesTransaction, createFromSources.salesTransaction) &&
        Objects.equals(this.bpartnerId, createFromSources.bpartnerId) &&
        Objects.equals(this.warehouseId, createFromSources.warehouseId) &&
        Objects.equals(this.sourceTypes, createFromSources.sourceTypes) &&
        Objects.equals(this.documents, createFromSources.documents);
  }

  @Override
  public int hashCode() {
    return Objects.hash(salesTransaction, bpartnerId, warehouseId, sourceTypes, documents);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class CreateFromSources {\n");
    
    sb.append("    salesTransaction: ").append(toIndentedString(salesTransaction)).append("\n");
    sb.append("    bpartnerId: ").append(toIndentedString(bpartnerId)).append("\n");
    sb.append("    warehouseId: ").append(toIndentedString(warehouseId)).append("\n");
    sb.append("    sourceTypes: ").append(toIndentedString(sourceTypes)).append("\n");
    sb.append("    documents: ").append(toIndentedString(documents)).append("\n");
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
