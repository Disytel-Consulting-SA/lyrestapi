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
 * FormOption
 */
@Validated



public class FormOption   {
  @JsonProperty("ad_menu_id")
  private Integer adMenuId = null;

  @JsonProperty("target_id")
  private Integer targetId = null;

  @JsonProperty("name")
  private String name = null;

  /**
   * Gets or Sets type
   */
  public enum TypeEnum {
    FORM("form");

    private String value;

    TypeEnum(String value) {
      this.value = value;
    }

    @Override
    @JsonValue
    public String toString() {
      return String.valueOf(value);
    }

    @JsonCreator
    public static TypeEnum fromValue(String text) {
      for (TypeEnum b : TypeEnum.values()) {
        if (String.valueOf(b.value).equals(text)) {
          return b;
        }
      }
      return null;
    }
  }
  @JsonProperty("type")
  private TypeEnum type = null;

  @JsonProperty("classname")
  private String classname = null;

  @JsonProperty("read_only")
  private Boolean readOnly = null;

  public FormOption adMenuId(Integer adMenuId) {
    this.adMenuId = adMenuId;
    return this;
  }

  /**
   * Get adMenuId
   * @return adMenuId
   **/
  @Schema(description = "")
  
    public Integer getAdMenuId() {
    return adMenuId;
  }

  public void setAdMenuId(Integer adMenuId) {
    this.adMenuId = adMenuId;
  }

  public FormOption targetId(Integer targetId) {
    this.targetId = targetId;
    return this;
  }

  /**
   * AD_Form_ID
   * @return targetId
   **/
  @Schema(description = "AD_Form_ID")
  
    public Integer getTargetId() {
    return targetId;
  }

  public void setTargetId(Integer targetId) {
    this.targetId = targetId;
  }

  public FormOption name(String name) {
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

  public FormOption type(TypeEnum type) {
    this.type = type;
    return this;
  }

  /**
   * Get type
   * @return type
   **/
  @Schema(description = "")
  
    public TypeEnum getType() {
    return type;
  }

  public void setType(TypeEnum type) {
    this.type = type;
  }

  public FormOption classname(String classname) {
    this.classname = classname;
    return this;
  }

  /**
   * Clase de AD_Form que identifica el formulario
   * @return classname
   **/
  @Schema(description = "Clase de AD_Form que identifica el formulario")
  
    public String getClassname() {
    return classname;
  }

  public void setClassname(String classname) {
    this.classname = classname;
  }

  public FormOption readOnly(Boolean readOnly) {
    this.readOnly = readOnly;
    return this;
  }

  /**
   * Get readOnly
   * @return readOnly
   **/
  @Schema(description = "")
  
    public Boolean isReadOnly() {
    return readOnly;
  }

  public void setReadOnly(Boolean readOnly) {
    this.readOnly = readOnly;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    FormOption formOption = (FormOption) o;
    return Objects.equals(this.adMenuId, formOption.adMenuId) &&
        Objects.equals(this.targetId, formOption.targetId) &&
        Objects.equals(this.name, formOption.name) &&
        Objects.equals(this.type, formOption.type) &&
        Objects.equals(this.classname, formOption.classname) &&
        Objects.equals(this.readOnly, formOption.readOnly);
  }

  @Override
  public int hashCode() {
    return Objects.hash(adMenuId, targetId, name, type, classname, readOnly);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class FormOption {\n");
    
    sb.append("    adMenuId: ").append(toIndentedString(adMenuId)).append("\n");
    sb.append("    targetId: ").append(toIndentedString(targetId)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    type: ").append(toIndentedString(type)).append("\n");
    sb.append("    classname: ").append(toIndentedString(classname)).append("\n");
    sb.append("    readOnly: ").append(toIndentedString(readOnly)).append("\n");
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
