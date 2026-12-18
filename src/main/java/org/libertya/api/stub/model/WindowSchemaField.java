package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.libertya.api.stub.model.WindowSchemaReference;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * WindowSchemaField
 */
@Validated



public class WindowSchemaField   {
  @JsonProperty("ad_field_id")
  private Integer adFieldId = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("description")
  private String description = null;

  @JsonProperty("seqno")
  private Integer seqno = null;

  @JsonProperty("isdisplayed")
  private Boolean isdisplayed = null;

  @JsonProperty("isdisplayedingrid")
  private Boolean isdisplayedingrid = null;

  @JsonProperty("isreadonly")
  private Boolean isreadonly = null;

  @JsonProperty("issameline")
  private Boolean issameline = null;

  @JsonProperty("fieldgroup")
  private String fieldgroup = null;

  @JsonProperty("ad_column_id")
  private Integer adColumnId = null;

  @JsonProperty("columnname")
  private String columnname = null;

  @JsonProperty("ad_reference_id")
  private Integer adReferenceId = null;

  @JsonProperty("ad_reference_value_id")
  private Integer adReferenceValueId = null;

  @JsonProperty("ismandatory")
  private Boolean ismandatory = null;

  @JsonProperty("isencrypted")
  private Boolean isencrypted = null;

  @JsonProperty("isvirtual")
  private Boolean isvirtual = null;

  @JsonProperty("iskey")
  private Boolean iskey = null;

  @JsonProperty("isparent")
  private Boolean isparent = null;

  @JsonProperty("isselectioncolumn")
  private Boolean isselectioncolumn = null;

  @JsonProperty("has_callout")
  private Boolean hasCallout = null;

  @JsonProperty("defaultvalue")
  private String defaultvalue = null;

  @JsonProperty("reference")
  private WindowSchemaReference reference = null;

  public WindowSchemaField adFieldId(Integer adFieldId) {
    this.adFieldId = adFieldId;
    return this;
  }

  /**
   * Get adFieldId
   * @return adFieldId
   **/
  @Schema(description = "")
  
    public Integer getAdFieldId() {
    return adFieldId;
  }

  public void setAdFieldId(Integer adFieldId) {
    this.adFieldId = adFieldId;
  }

  public WindowSchemaField name(String name) {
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

  public WindowSchemaField description(String description) {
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

  public WindowSchemaField seqno(Integer seqno) {
    this.seqno = seqno;
    return this;
  }

  /**
   * Get seqno
   * @return seqno
   **/
  @Schema(description = "")
  
    public Integer getSeqno() {
    return seqno;
  }

  public void setSeqno(Integer seqno) {
    this.seqno = seqno;
  }

  public WindowSchemaField isdisplayed(Boolean isdisplayed) {
    this.isdisplayed = isdisplayed;
    return this;
  }

  /**
   * Get isdisplayed
   * @return isdisplayed
   **/
  @Schema(description = "")
  
    public Boolean isIsdisplayed() {
    return isdisplayed;
  }

  public void setIsdisplayed(Boolean isdisplayed) {
    this.isdisplayed = isdisplayed;
  }

  public WindowSchemaField isdisplayedingrid(Boolean isdisplayedingrid) {
    this.isdisplayedingrid = isdisplayedingrid;
    return this;
  }

  /**
   * Indica si el campo debe mostrarse como columna en la vista grilla
   * @return isdisplayedingrid
   **/
  @Schema(description = "Indica si el campo debe mostrarse como columna en la vista grilla")
  
    public Boolean isIsdisplayedingrid() {
    return isdisplayedingrid;
  }

  public void setIsdisplayedingrid(Boolean isdisplayedingrid) {
    this.isdisplayedingrid = isdisplayedingrid;
  }

  public WindowSchemaField isreadonly(Boolean isreadonly) {
    this.isreadonly = isreadonly;
    return this;
  }

  /**
   * Get isreadonly
   * @return isreadonly
   **/
  @Schema(description = "")
  
    public Boolean isIsreadonly() {
    return isreadonly;
  }

  public void setIsreadonly(Boolean isreadonly) {
    this.isreadonly = isreadonly;
  }

  public WindowSchemaField issameline(Boolean issameline) {
    this.issameline = issameline;
    return this;
  }

  /**
   * Indica si el campo debe mostrarse en la misma línea que el campo anterior
   * @return issameline
   **/
  @Schema(description = "Indica si el campo debe mostrarse en la misma línea que el campo anterior")
  
    public Boolean isIssameline() {
    return issameline;
  }

  public void setIssameline(Boolean issameline) {
    this.issameline = issameline;
  }

  public WindowSchemaField fieldgroup(String fieldgroup) {
    this.fieldgroup = fieldgroup;
    return this;
  }

  /**
   * Grupo visual al que pertenece el campo
   * @return fieldgroup
   **/
  @Schema(description = "Grupo visual al que pertenece el campo")
  
    public String getFieldgroup() {
    return fieldgroup;
  }

  public void setFieldgroup(String fieldgroup) {
    this.fieldgroup = fieldgroup;
  }

  public WindowSchemaField adColumnId(Integer adColumnId) {
    this.adColumnId = adColumnId;
    return this;
  }

  /**
   * Get adColumnId
   * @return adColumnId
   **/
  @Schema(description = "")
  
    public Integer getAdColumnId() {
    return adColumnId;
  }

  public void setAdColumnId(Integer adColumnId) {
    this.adColumnId = adColumnId;
  }

  public WindowSchemaField columnname(String columnname) {
    this.columnname = columnname;
    return this;
  }

  /**
   * Get columnname
   * @return columnname
   **/
  @Schema(description = "")
  
    public String getColumnname() {
    return columnname;
  }

  public void setColumnname(String columnname) {
    this.columnname = columnname;
  }

  public WindowSchemaField adReferenceId(Integer adReferenceId) {
    this.adReferenceId = adReferenceId;
    return this;
  }

  /**
   * Get adReferenceId
   * @return adReferenceId
   **/
  @Schema(description = "")
  
    public Integer getAdReferenceId() {
    return adReferenceId;
  }

  public void setAdReferenceId(Integer adReferenceId) {
    this.adReferenceId = adReferenceId;
  }

  public WindowSchemaField adReferenceValueId(Integer adReferenceValueId) {
    this.adReferenceValueId = adReferenceValueId;
    return this;
  }

  /**
   * Get adReferenceValueId
   * @return adReferenceValueId
   **/
  @Schema(description = "")
  
    public Integer getAdReferenceValueId() {
    return adReferenceValueId;
  }

  public void setAdReferenceValueId(Integer adReferenceValueId) {
    this.adReferenceValueId = adReferenceValueId;
  }

  public WindowSchemaField ismandatory(Boolean ismandatory) {
    this.ismandatory = ismandatory;
    return this;
  }

  /**
   * Get ismandatory
   * @return ismandatory
   **/
  @Schema(description = "")
  
    public Boolean isIsmandatory() {
    return ismandatory;
  }

  public void setIsmandatory(Boolean ismandatory) {
    this.ismandatory = ismandatory;
  }

  public WindowSchemaField isencrypted(Boolean isencrypted) {
    this.isencrypted = isencrypted;
    return this;
  }

  /**
   * Indica si la columna contiene información sensible que no debe exponerse mediante la interfaz REST
   * @return isencrypted
   **/
  @Schema(description = "Indica si la columna contiene información sensible que no debe exponerse mediante la interfaz REST")
  
    public Boolean isIsencrypted() {
    return isencrypted;
  }

  public void setIsencrypted(Boolean isencrypted) {
    this.isencrypted = isencrypted;
  }

  public WindowSchemaField isvirtual(Boolean isvirtual) {
    this.isvirtual = isvirtual;
    return this;
  }

  /**
   * Indica si la columna es virtual y no admite persistencia directa
   * @return isvirtual
   **/
  @Schema(description = "Indica si la columna es virtual y no admite persistencia directa")
  
    public Boolean isIsvirtual() {
    return isvirtual;
  }

  public void setIsvirtual(Boolean isvirtual) {
    this.isvirtual = isvirtual;
  }

  public WindowSchemaField iskey(Boolean iskey) {
    this.iskey = iskey;
    return this;
  }

  /**
   * Get iskey
   * @return iskey
   **/
  @Schema(description = "")
  
    public Boolean isIskey() {
    return iskey;
  }

  public void setIskey(Boolean iskey) {
    this.iskey = iskey;
  }

  public WindowSchemaField isparent(Boolean isparent) {
    this.isparent = isparent;
    return this;
  }

  /**
   * Get isparent
   * @return isparent
   **/
  @Schema(description = "")
  
    public Boolean isIsparent() {
    return isparent;
  }

  public void setIsparent(Boolean isparent) {
    this.isparent = isparent;
  }

  public WindowSchemaField isselectioncolumn(Boolean isselectioncolumn) {
    this.isselectioncolumn = isselectioncolumn;
    return this;
  }

  /**
   * Indica si la columna debe utilizarse como criterio de búsqueda de registros
   * @return isselectioncolumn
   **/
  @Schema(description = "Indica si la columna debe utilizarse como criterio de búsqueda de registros")
  
    public Boolean isIsselectioncolumn() {
    return isselectioncolumn;
  }

  public void setIsselectioncolumn(Boolean isselectioncolumn) {
    this.isselectioncolumn = isselectioncolumn;
  }

  public WindowSchemaField hasCallout(Boolean hasCallout) {
    this.hasCallout = hasCallout;
    return this;
  }

  /**
   * Indica si el campo ejecuta un callout al confirmar un cambio
   * @return hasCallout
   **/
  @Schema(description = "Indica si el campo ejecuta un callout al confirmar un cambio")
  
    public Boolean isHasCallout() {
    return hasCallout;
  }

  public void setHasCallout(Boolean hasCallout) {
    this.hasCallout = hasCallout;
  }

  public WindowSchemaField defaultvalue(String defaultvalue) {
    this.defaultvalue = defaultvalue;
    return this;
  }

  /**
   * Valor por defecto resuelto por el backend para la creación de un nuevo registro
   * @return defaultvalue
   **/
  @Schema(description = "Valor por defecto resuelto por el backend para la creación de un nuevo registro")
  
    public String getDefaultvalue() {
    return defaultvalue;
  }

  public void setDefaultvalue(String defaultvalue) {
    this.defaultvalue = defaultvalue;
  }

  public WindowSchemaField reference(WindowSchemaReference reference) {
    this.reference = reference;
    return this;
  }

  /**
   * Get reference
   * @return reference
   **/
  @Schema(description = "")
  
    @Valid
    public WindowSchemaReference getReference() {
    return reference;
  }

  public void setReference(WindowSchemaReference reference) {
    this.reference = reference;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    WindowSchemaField windowSchemaField = (WindowSchemaField) o;
    return Objects.equals(this.adFieldId, windowSchemaField.adFieldId) &&
        Objects.equals(this.name, windowSchemaField.name) &&
        Objects.equals(this.description, windowSchemaField.description) &&
        Objects.equals(this.seqno, windowSchemaField.seqno) &&
        Objects.equals(this.isdisplayed, windowSchemaField.isdisplayed) &&
        Objects.equals(this.isdisplayedingrid, windowSchemaField.isdisplayedingrid) &&
        Objects.equals(this.isreadonly, windowSchemaField.isreadonly) &&
        Objects.equals(this.issameline, windowSchemaField.issameline) &&
        Objects.equals(this.fieldgroup, windowSchemaField.fieldgroup) &&
        Objects.equals(this.adColumnId, windowSchemaField.adColumnId) &&
        Objects.equals(this.columnname, windowSchemaField.columnname) &&
        Objects.equals(this.adReferenceId, windowSchemaField.adReferenceId) &&
        Objects.equals(this.adReferenceValueId, windowSchemaField.adReferenceValueId) &&
        Objects.equals(this.ismandatory, windowSchemaField.ismandatory) &&
        Objects.equals(this.isencrypted, windowSchemaField.isencrypted) &&
        Objects.equals(this.isvirtual, windowSchemaField.isvirtual) &&
        Objects.equals(this.iskey, windowSchemaField.iskey) &&
        Objects.equals(this.isparent, windowSchemaField.isparent) &&
        Objects.equals(this.isselectioncolumn, windowSchemaField.isselectioncolumn) &&
        Objects.equals(this.hasCallout, windowSchemaField.hasCallout) &&
        Objects.equals(this.defaultvalue, windowSchemaField.defaultvalue) &&
        Objects.equals(this.reference, windowSchemaField.reference);
  }

  @Override
  public int hashCode() {
    return Objects.hash(adFieldId, name, description, seqno, isdisplayed, isdisplayedingrid, isreadonly, issameline, fieldgroup, adColumnId, columnname, adReferenceId, adReferenceValueId, ismandatory, isencrypted, isvirtual, iskey, isparent, isselectioncolumn, hasCallout, defaultvalue, reference);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class WindowSchemaField {\n");
    
    sb.append("    adFieldId: ").append(toIndentedString(adFieldId)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    description: ").append(toIndentedString(description)).append("\n");
    sb.append("    seqno: ").append(toIndentedString(seqno)).append("\n");
    sb.append("    isdisplayed: ").append(toIndentedString(isdisplayed)).append("\n");
    sb.append("    isdisplayedingrid: ").append(toIndentedString(isdisplayedingrid)).append("\n");
    sb.append("    isreadonly: ").append(toIndentedString(isreadonly)).append("\n");
    sb.append("    issameline: ").append(toIndentedString(issameline)).append("\n");
    sb.append("    fieldgroup: ").append(toIndentedString(fieldgroup)).append("\n");
    sb.append("    adColumnId: ").append(toIndentedString(adColumnId)).append("\n");
    sb.append("    columnname: ").append(toIndentedString(columnname)).append("\n");
    sb.append("    adReferenceId: ").append(toIndentedString(adReferenceId)).append("\n");
    sb.append("    adReferenceValueId: ").append(toIndentedString(adReferenceValueId)).append("\n");
    sb.append("    ismandatory: ").append(toIndentedString(ismandatory)).append("\n");
    sb.append("    isencrypted: ").append(toIndentedString(isencrypted)).append("\n");
    sb.append("    isvirtual: ").append(toIndentedString(isvirtual)).append("\n");
    sb.append("    iskey: ").append(toIndentedString(iskey)).append("\n");
    sb.append("    isparent: ").append(toIndentedString(isparent)).append("\n");
    sb.append("    isselectioncolumn: ").append(toIndentedString(isselectioncolumn)).append("\n");
    sb.append("    hasCallout: ").append(toIndentedString(hasCallout)).append("\n");
    sb.append("    defaultvalue: ").append(toIndentedString(defaultvalue)).append("\n");
    sb.append("    reference: ").append(toIndentedString(reference)).append("\n");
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
