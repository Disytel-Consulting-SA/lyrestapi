package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.Propertiesmap;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * AcctSchemaElement
 */
@Validated



public class AcctSchemaElement   {
  @JsonProperty("ad_client_id")
  private Integer adClientId = null;

  @JsonProperty("ad_column_id")
  private Integer adColumnId = null;

  @JsonProperty("ad_org_id")
  private Integer adOrgId = null;

  @JsonProperty("c_acctschema_element_id")
  private Integer cAcctschemaElementId = null;

  @JsonProperty("c_acctschema_id")
  private Integer cAcctschemaId = null;

  @JsonProperty("c_activity_id")
  private Integer cActivityId = null;

  @JsonProperty("c_bpartner_id")
  private Integer cBpartnerId = null;

  @JsonProperty("c_campaign_id")
  private Integer cCampaignId = null;

  @JsonProperty("c_element_id")
  private Integer cElementId = null;

  @JsonProperty("c_elementvalue_id")
  private Integer cElementvalueId = null;

  @JsonProperty("c_location_id")
  private Integer cLocationId = null;

  @JsonProperty("c_project_id")
  private Integer cProjectId = null;

  @JsonProperty("created")
  private String created = null;

  @JsonProperty("createdby")
  private Integer createdby = null;

  @JsonProperty("c_salesregion_id")
  private Integer cSalesregionId = null;

  @JsonProperty("elementtype")
  private String elementtype = null;

  @JsonProperty("isactive")
  private Boolean isactive = null;

  @JsonProperty("isbalanced")
  private Boolean isbalanced = null;

  @JsonProperty("ismandatory")
  private Boolean ismandatory = null;

  @JsonProperty("m_product_id")
  private Integer mProductId = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("org_id")
  private Integer orgId = null;

  @JsonProperty("seqno")
  private Integer seqno = null;

  @JsonProperty("updated")
  private String updated = null;

  @JsonProperty("updatedby")
  private Integer updatedby = null;

  @JsonProperty("additionalvalues")
  @Valid
  private List<Propertiesmap> additionalvalues = null;

  @JsonProperty("referencedvalues")
  @Valid
  private List<Propertiesmap> referencedvalues = null;

  public AcctSchemaElement adClientId(Integer adClientId) {
    this.adClientId = adClientId;
    return this;
  }

  /**
   * Compañía o empresa que utiliza ésta instalación
   * @return adClientId
   **/
  @Schema(required = true, description = "Compañía o empresa que utiliza ésta instalación")
      @NotNull

    public Integer getAdClientId() {
    return adClientId;
  }

  public void setAdClientId(Integer adClientId) {
    this.adClientId = adClientId;
  }

  public AcctSchemaElement adColumnId(Integer adColumnId) {
    this.adColumnId = adColumnId;
    return this;
  }

  /**
   * Columna en la tabla
   * @return adColumnId
   **/
  @Schema(description = "Columna en la tabla")
  
    public Integer getAdColumnId() {
    return adColumnId;
  }

  public void setAdColumnId(Integer adColumnId) {
    this.adColumnId = adColumnId;
  }

  public AcctSchemaElement adOrgId(Integer adOrgId) {
    this.adOrgId = adOrgId;
    return this;
  }

  /**
   * Entidad organizacional dentro de la compañía
   * @return adOrgId
   **/
  @Schema(required = true, description = "Entidad organizacional dentro de la compañía")
      @NotNull

    public Integer getAdOrgId() {
    return adOrgId;
  }

  public void setAdOrgId(Integer adOrgId) {
    this.adOrgId = adOrgId;
  }

  public AcctSchemaElement cAcctschemaElementId(Integer cAcctschemaElementId) {
    this.cAcctschemaElementId = cAcctschemaElementId;
    return this;
  }

  /**
   *  
   * @return cAcctschemaElementId
   **/
  @Schema(required = true, description = " ")
      @NotNull

    public Integer getCAcctschemaElementId() {
    return cAcctschemaElementId;
  }

  public void setCAcctschemaElementId(Integer cAcctschemaElementId) {
    this.cAcctschemaElementId = cAcctschemaElementId;
  }

  public AcctSchemaElement cAcctschemaId(Integer cAcctschemaId) {
    this.cAcctschemaId = cAcctschemaId;
    return this;
  }

  /**
   * Reglas para contabilizar
   * @return cAcctschemaId
   **/
  @Schema(required = true, description = "Reglas para contabilizar")
      @NotNull

    public Integer getCAcctschemaId() {
    return cAcctschemaId;
  }

  public void setCAcctschemaId(Integer cAcctschemaId) {
    this.cAcctschemaId = cAcctschemaId;
  }

  public AcctSchemaElement cActivityId(Integer cActivityId) {
    this.cActivityId = cActivityId;
    return this;
  }

  /**
   * Actividad de Negocio
   * @return cActivityId
   **/
  @Schema(description = "Actividad de Negocio")
  
    public Integer getCActivityId() {
    return cActivityId;
  }

  public void setCActivityId(Integer cActivityId) {
    this.cActivityId = cActivityId;
  }

  public AcctSchemaElement cBpartnerId(Integer cBpartnerId) {
    this.cBpartnerId = cBpartnerId;
    return this;
  }

  /**
   * Identifica una Entidad Comercial
   * @return cBpartnerId
   **/
  @Schema(description = "Identifica una Entidad Comercial")
  
    public Integer getCBpartnerId() {
    return cBpartnerId;
  }

  public void setCBpartnerId(Integer cBpartnerId) {
    this.cBpartnerId = cBpartnerId;
  }

  public AcctSchemaElement cCampaignId(Integer cCampaignId) {
    this.cCampaignId = cCampaignId;
    return this;
  }

  /**
   * Campaña de Marketing
   * @return cCampaignId
   **/
  @Schema(description = "Campaña de Marketing")
  
    public Integer getCCampaignId() {
    return cCampaignId;
  }

  public void setCCampaignId(Integer cCampaignId) {
    this.cCampaignId = cCampaignId;
  }

  public AcctSchemaElement cElementId(Integer cElementId) {
    this.cElementId = cElementId;
    return this;
  }

  /**
   * Elemento de Cuenta
   * @return cElementId
   **/
  @Schema(required = true, description = "Elemento de Cuenta")
      @NotNull

    public Integer getCElementId() {
    return cElementId;
  }

  public void setCElementId(Integer cElementId) {
    this.cElementId = cElementId;
  }

  public AcctSchemaElement cElementvalueId(Integer cElementvalueId) {
    this.cElementvalueId = cElementvalueId;
    return this;
  }

  /**
   * Valor del Elemento
   * @return cElementvalueId
   **/
  @Schema(description = "Valor del Elemento")
  
    public Integer getCElementvalueId() {
    return cElementvalueId;
  }

  public void setCElementvalueId(Integer cElementvalueId) {
    this.cElementvalueId = cElementvalueId;
  }

  public AcctSchemaElement cLocationId(Integer cLocationId) {
    this.cLocationId = cLocationId;
    return this;
  }

  /**
   * Ubicación o Dirección
   * @return cLocationId
   **/
  @Schema(description = "Ubicación o Dirección")
  
    public Integer getCLocationId() {
    return cLocationId;
  }

  public void setCLocationId(Integer cLocationId) {
    this.cLocationId = cLocationId;
  }

  public AcctSchemaElement cProjectId(Integer cProjectId) {
    this.cProjectId = cProjectId;
    return this;
  }

  /**
   * Identifica un proyecto único
   * @return cProjectId
   **/
  @Schema(description = "Identifica un proyecto único")
  
    public Integer getCProjectId() {
    return cProjectId;
  }

  public void setCProjectId(Integer cProjectId) {
    this.cProjectId = cProjectId;
  }

  public AcctSchemaElement created(String created) {
    this.created = created;
    return this;
  }

  /**
   * Fecha de creación de este registro
   * @return created
   **/
  @Schema(required = true, description = "Fecha de creación de este registro")
      @NotNull

    public String getCreated() {
    return created;
  }

  public void setCreated(String created) {
    this.created = created;
  }

  public AcctSchemaElement createdby(Integer createdby) {
    this.createdby = createdby;
    return this;
  }

  /**
   * Usuario que creó este registro
   * @return createdby
   **/
  @Schema(required = true, description = "Usuario que creó este registro")
      @NotNull

    public Integer getCreatedby() {
    return createdby;
  }

  public void setCreatedby(Integer createdby) {
    this.createdby = createdby;
  }

  public AcctSchemaElement cSalesregionId(Integer cSalesregionId) {
    this.cSalesregionId = cSalesregionId;
    return this;
  }

  /**
   * Región de cobertura de ventas
   * @return cSalesregionId
   **/
  @Schema(description = "Región de cobertura de ventas")
  
    public Integer getCSalesregionId() {
    return cSalesregionId;
  }

  public void setCSalesregionId(Integer cSalesregionId) {
    this.cSalesregionId = cSalesregionId;
  }

  public AcctSchemaElement elementtype(String elementtype) {
    this.elementtype = elementtype;
    return this;
  }

  /**
   * Tipo de Elemento (cuenta o definido por el usuario)
   * @return elementtype
   **/
  @Schema(required = true, description = "Tipo de Elemento (cuenta o definido por el usuario)")
      @NotNull

    public String getElementtype() {
    return elementtype;
  }

  public void setElementtype(String elementtype) {
    this.elementtype = elementtype;
  }

  public AcctSchemaElement isactive(Boolean isactive) {
    this.isactive = isactive;
    return this;
  }

  /**
   * El registro está activo en el sistema
   * @return isactive
   **/
  @Schema(required = true, description = "El registro está activo en el sistema")
      @NotNull

    public Boolean isIsactive() {
    return isactive;
  }

  public void setIsactive(Boolean isactive) {
    this.isactive = isactive;
  }

  public AcctSchemaElement isbalanced(Boolean isbalanced) {
    this.isbalanced = isbalanced;
    return this;
  }

  /**
   *  
   * @return isbalanced
   **/
  @Schema(required = true, description = " ")
      @NotNull

    public Boolean isIsbalanced() {
    return isbalanced;
  }

  public void setIsbalanced(Boolean isbalanced) {
    this.isbalanced = isbalanced;
  }

  public AcctSchemaElement ismandatory(Boolean ismandatory) {
    this.ismandatory = ismandatory;
    return this;
  }

  /**
   * Entrada de datos es requerida en esta columna
   * @return ismandatory
   **/
  @Schema(required = true, description = "Entrada de datos es requerida en esta columna")
      @NotNull

    public Boolean isIsmandatory() {
    return ismandatory;
  }

  public void setIsmandatory(Boolean ismandatory) {
    this.ismandatory = ismandatory;
  }

  public AcctSchemaElement mProductId(Integer mProductId) {
    this.mProductId = mProductId;
    return this;
  }

  /**
   * Producto; servicio o Artículo
   * @return mProductId
   **/
  @Schema(description = "Producto; servicio o Artículo")
  
    public Integer getMProductId() {
    return mProductId;
  }

  public void setMProductId(Integer mProductId) {
    this.mProductId = mProductId;
  }

  public AcctSchemaElement name(String name) {
    this.name = name;
    return this;
  }

  /**
   * Identificador alfanumérico de la Entidad
   * @return name
   **/
  @Schema(required = true, description = "Identificador alfanumérico de la Entidad")
      @NotNull

    public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public AcctSchemaElement orgId(Integer orgId) {
    this.orgId = orgId;
    return this;
  }

  /**
   * Entidad Organizacional dentro de la Empresa
   * @return orgId
   **/
  @Schema(required = true, description = "Entidad Organizacional dentro de la Empresa")
      @NotNull

    public Integer getOrgId() {
    return orgId;
  }

  public void setOrgId(Integer orgId) {
    this.orgId = orgId;
  }

  public AcctSchemaElement seqno(Integer seqno) {
    this.seqno = seqno;
    return this;
  }

  /**
   * Método de ordenar registros; el número más bajo viene primero
   * @return seqno
   **/
  @Schema(required = true, description = "Método de ordenar registros; el número más bajo viene primero")
      @NotNull

    public Integer getSeqno() {
    return seqno;
  }

  public void setSeqno(Integer seqno) {
    this.seqno = seqno;
  }

  public AcctSchemaElement updated(String updated) {
    this.updated = updated;
    return this;
  }

  /**
   * Determina si el campo esta actualizado
   * @return updated
   **/
  @Schema(required = true, description = "Determina si el campo esta actualizado")
      @NotNull

    public String getUpdated() {
    return updated;
  }

  public void setUpdated(String updated) {
    this.updated = updated;
  }

  public AcctSchemaElement updatedby(Integer updatedby) {
    this.updatedby = updatedby;
    return this;
  }

  /**
   * Determina quien actualizó el campo
   * @return updatedby
   **/
  @Schema(required = true, description = "Determina quien actualizó el campo")
      @NotNull

    public Integer getUpdatedby() {
    return updatedby;
  }

  public void setUpdatedby(Integer updatedby) {
    this.updatedby = updatedby;
  }

  public AcctSchemaElement additionalvalues(List<Propertiesmap> additionalvalues) {
    this.additionalvalues = additionalvalues;
    return this;
  }

  public AcctSchemaElement addAdditionalvaluesItem(Propertiesmap additionalvaluesItem) {
    if (this.additionalvalues == null) {
      this.additionalvalues = new ArrayList<>();
    }
    this.additionalvalues.add(additionalvaluesItem);
    return this;
  }

  /**
   * Get additionalvalues
   * @return additionalvalues
   **/
  @Schema(description = "")
      @Valid
    public List<Propertiesmap> getAdditionalvalues() {
    return additionalvalues;
  }

  public void setAdditionalvalues(List<Propertiesmap> additionalvalues) {
    this.additionalvalues = additionalvalues;
  }

  public AcctSchemaElement referencedvalues(List<Propertiesmap> referencedvalues) {
    this.referencedvalues = referencedvalues;
    return this;
  }

  public AcctSchemaElement addReferencedvaluesItem(Propertiesmap referencedvaluesItem) {
    if (this.referencedvalues == null) {
      this.referencedvalues = new ArrayList<>();
    }
    this.referencedvalues.add(referencedvaluesItem);
    return this;
  }

  /**
   * Get referencedvalues
   * @return referencedvalues
   **/
  @Schema(description = "")
      @Valid
    public List<Propertiesmap> getReferencedvalues() {
    return referencedvalues;
  }

  public void setReferencedvalues(List<Propertiesmap> referencedvalues) {
    this.referencedvalues = referencedvalues;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    AcctSchemaElement acctSchemaElement = (AcctSchemaElement) o;
    return Objects.equals(this.adClientId, acctSchemaElement.adClientId) &&
        Objects.equals(this.adColumnId, acctSchemaElement.adColumnId) &&
        Objects.equals(this.adOrgId, acctSchemaElement.adOrgId) &&
        Objects.equals(this.cAcctschemaElementId, acctSchemaElement.cAcctschemaElementId) &&
        Objects.equals(this.cAcctschemaId, acctSchemaElement.cAcctschemaId) &&
        Objects.equals(this.cActivityId, acctSchemaElement.cActivityId) &&
        Objects.equals(this.cBpartnerId, acctSchemaElement.cBpartnerId) &&
        Objects.equals(this.cCampaignId, acctSchemaElement.cCampaignId) &&
        Objects.equals(this.cElementId, acctSchemaElement.cElementId) &&
        Objects.equals(this.cElementvalueId, acctSchemaElement.cElementvalueId) &&
        Objects.equals(this.cLocationId, acctSchemaElement.cLocationId) &&
        Objects.equals(this.cProjectId, acctSchemaElement.cProjectId) &&
        Objects.equals(this.created, acctSchemaElement.created) &&
        Objects.equals(this.createdby, acctSchemaElement.createdby) &&
        Objects.equals(this.cSalesregionId, acctSchemaElement.cSalesregionId) &&
        Objects.equals(this.elementtype, acctSchemaElement.elementtype) &&
        Objects.equals(this.isactive, acctSchemaElement.isactive) &&
        Objects.equals(this.isbalanced, acctSchemaElement.isbalanced) &&
        Objects.equals(this.ismandatory, acctSchemaElement.ismandatory) &&
        Objects.equals(this.mProductId, acctSchemaElement.mProductId) &&
        Objects.equals(this.name, acctSchemaElement.name) &&
        Objects.equals(this.orgId, acctSchemaElement.orgId) &&
        Objects.equals(this.seqno, acctSchemaElement.seqno) &&
        Objects.equals(this.updated, acctSchemaElement.updated) &&
        Objects.equals(this.updatedby, acctSchemaElement.updatedby) &&
        Objects.equals(this.additionalvalues, acctSchemaElement.additionalvalues) &&
        Objects.equals(this.referencedvalues, acctSchemaElement.referencedvalues);
  }

  @Override
  public int hashCode() {
    return Objects.hash(adClientId, adColumnId, adOrgId, cAcctschemaElementId, cAcctschemaId, cActivityId, cBpartnerId, cCampaignId, cElementId, cElementvalueId, cLocationId, cProjectId, created, createdby, cSalesregionId, elementtype, isactive, isbalanced, ismandatory, mProductId, name, orgId, seqno, updated, updatedby, additionalvalues, referencedvalues);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class AcctSchemaElement {\n");
    
    sb.append("    adClientId: ").append(toIndentedString(adClientId)).append("\n");
    sb.append("    adColumnId: ").append(toIndentedString(adColumnId)).append("\n");
    sb.append("    adOrgId: ").append(toIndentedString(adOrgId)).append("\n");
    sb.append("    cAcctschemaElementId: ").append(toIndentedString(cAcctschemaElementId)).append("\n");
    sb.append("    cAcctschemaId: ").append(toIndentedString(cAcctschemaId)).append("\n");
    sb.append("    cActivityId: ").append(toIndentedString(cActivityId)).append("\n");
    sb.append("    cBpartnerId: ").append(toIndentedString(cBpartnerId)).append("\n");
    sb.append("    cCampaignId: ").append(toIndentedString(cCampaignId)).append("\n");
    sb.append("    cElementId: ").append(toIndentedString(cElementId)).append("\n");
    sb.append("    cElementvalueId: ").append(toIndentedString(cElementvalueId)).append("\n");
    sb.append("    cLocationId: ").append(toIndentedString(cLocationId)).append("\n");
    sb.append("    cProjectId: ").append(toIndentedString(cProjectId)).append("\n");
    sb.append("    created: ").append(toIndentedString(created)).append("\n");
    sb.append("    createdby: ").append(toIndentedString(createdby)).append("\n");
    sb.append("    cSalesregionId: ").append(toIndentedString(cSalesregionId)).append("\n");
    sb.append("    elementtype: ").append(toIndentedString(elementtype)).append("\n");
    sb.append("    isactive: ").append(toIndentedString(isactive)).append("\n");
    sb.append("    isbalanced: ").append(toIndentedString(isbalanced)).append("\n");
    sb.append("    ismandatory: ").append(toIndentedString(ismandatory)).append("\n");
    sb.append("    mProductId: ").append(toIndentedString(mProductId)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    orgId: ").append(toIndentedString(orgId)).append("\n");
    sb.append("    seqno: ").append(toIndentedString(seqno)).append("\n");
    sb.append("    updated: ").append(toIndentedString(updated)).append("\n");
    sb.append("    updatedby: ").append(toIndentedString(updatedby)).append("\n");
    sb.append("    additionalvalues: ").append(toIndentedString(additionalvalues)).append("\n");
    sb.append("    referencedvalues: ").append(toIndentedString(referencedvalues)).append("\n");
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
