package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.CreateFromDocumentOption;
import org.libertya.api.stub.model.CreateFromLocator;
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

  @JsonProperty("locator_required")
  private Boolean locatorRequired = null;

  @JsonProperty("locator_warehouse_id")
  private Integer locatorWarehouseId = null;

  @JsonProperty("default_locator_id")
  private Integer defaultLocatorId = null;

  @JsonProperty("locators")
  @Valid
  private List<CreateFromLocator> locators = null;

  @JsonProperty("locator_error")
  private String locatorError = null;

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
   * Almacén de la cabecera, o cero si no corresponde
   * @return warehouseId
   **/
  @Schema(required = true, description = "Almacén de la cabecera, o cero si no corresponde")
      @NotNull

    public Integer getWarehouseId() {
    return warehouseId;
  }

  public void setWarehouseId(Integer warehouseId) {
    this.warehouseId = warehouseId;
  }

  public CreateFromSources locatorRequired(Boolean locatorRequired) {
    this.locatorRequired = locatorRequired;
    return this;
  }

  /**
   * Get locatorRequired
   * @return locatorRequired
   **/
  @Schema(description = "")
  
    public Boolean isLocatorRequired() {
    return locatorRequired;
  }

  public void setLocatorRequired(Boolean locatorRequired) {
    this.locatorRequired = locatorRequired;
  }

  public CreateFromSources locatorWarehouseId(Integer locatorWarehouseId) {
    this.locatorWarehouseId = locatorWarehouseId;
    return this;
  }

  /**
   * Almacén efectivo para la ubicación después de aplicar la configuración del documento
   * @return locatorWarehouseId
   **/
  @Schema(description = "Almacén efectivo para la ubicación después de aplicar la configuración del documento")
  
    public Integer getLocatorWarehouseId() {
    return locatorWarehouseId;
  }

  public void setLocatorWarehouseId(Integer locatorWarehouseId) {
    this.locatorWarehouseId = locatorWarehouseId;
  }

  public CreateFromSources defaultLocatorId(Integer defaultLocatorId) {
    this.defaultLocatorId = defaultLocatorId;
    return this;
  }

  /**
   * Get defaultLocatorId
   * @return defaultLocatorId
   **/
  @Schema(description = "")
  
    public Integer getDefaultLocatorId() {
    return defaultLocatorId;
  }

  public void setDefaultLocatorId(Integer defaultLocatorId) {
    this.defaultLocatorId = defaultLocatorId;
  }

  public CreateFromSources locators(List<CreateFromLocator> locators) {
    this.locators = locators;
    return this;
  }

  public CreateFromSources addLocatorsItem(CreateFromLocator locatorsItem) {
    if (this.locators == null) {
      this.locators = new ArrayList<>();
    }
    this.locators.add(locatorsItem);
    return this;
  }

  /**
   * Get locators
   * @return locators
   **/
  @Schema(description = "")
      @Valid
    public List<CreateFromLocator> getLocators() {
    return locators;
  }

  public void setLocators(List<CreateFromLocator> locators) {
    this.locators = locators;
  }

  public CreateFromSources locatorError(String locatorError) {
    this.locatorError = locatorError;
    return this;
  }

  /**
   * Motivo por el cual no se pudieron recuperar ubicaciones
   * @return locatorError
   **/
  @Schema(description = "Motivo por el cual no se pudieron recuperar ubicaciones")
  
    public String getLocatorError() {
    return locatorError;
  }

  public void setLocatorError(String locatorError) {
    this.locatorError = locatorError;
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
        Objects.equals(this.locatorRequired, createFromSources.locatorRequired) &&
        Objects.equals(this.locatorWarehouseId, createFromSources.locatorWarehouseId) &&
        Objects.equals(this.defaultLocatorId, createFromSources.defaultLocatorId) &&
        Objects.equals(this.locators, createFromSources.locators) &&
        Objects.equals(this.locatorError, createFromSources.locatorError) &&
        Objects.equals(this.sourceTypes, createFromSources.sourceTypes) &&
        Objects.equals(this.documents, createFromSources.documents);
  }

  @Override
  public int hashCode() {
    return Objects.hash(salesTransaction, bpartnerId, warehouseId, locatorRequired, locatorWarehouseId, defaultLocatorId, locators, locatorError, sourceTypes, documents);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class CreateFromSources {\n");
    
    sb.append("    salesTransaction: ").append(toIndentedString(salesTransaction)).append("\n");
    sb.append("    bpartnerId: ").append(toIndentedString(bpartnerId)).append("\n");
    sb.append("    warehouseId: ").append(toIndentedString(warehouseId)).append("\n");
    sb.append("    locatorRequired: ").append(toIndentedString(locatorRequired)).append("\n");
    sb.append("    locatorWarehouseId: ").append(toIndentedString(locatorWarehouseId)).append("\n");
    sb.append("    defaultLocatorId: ").append(toIndentedString(defaultLocatorId)).append("\n");
    sb.append("    locators: ").append(toIndentedString(locators)).append("\n");
    sb.append("    locatorError: ").append(toIndentedString(locatorError)).append("\n");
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
