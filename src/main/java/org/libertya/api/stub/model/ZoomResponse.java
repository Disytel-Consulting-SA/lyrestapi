package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * ZoomResponse
 */
@Validated



public class ZoomResponse   {
  @JsonProperty("windowId")
  private Integer windowId = null;

  @JsonProperty("tabId")
  private Integer tabId = null;

  @JsonProperty("recordId")
  private Integer recordId = null;

  @JsonProperty("canCreate")
  private Boolean canCreate = null;

  @JsonProperty("browse")
  private Boolean browse = null;

  @JsonProperty("ancestors")
  @Valid
  private Map<String, Map<String, Integer>> ancestors = new HashMap<>();

  public ZoomResponse windowId(Integer windowId) {
    this.windowId = windowId;
    return this;
  }

  /**
   * Get windowId
   * @return windowId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getWindowId() {
    return windowId;
  }

  public void setWindowId(Integer windowId) {
    this.windowId = windowId;
  }

  public ZoomResponse tabId(Integer tabId) {
    this.tabId = tabId;
    return this;
  }

  /**
   * Get tabId
   * @return tabId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getTabId() {
    return tabId;
  }

  public void setTabId(Integer tabId) {
    this.tabId = tabId;
  }

  public ZoomResponse recordId(Integer recordId) {
    this.recordId = recordId;
    return this;
  }

  /**
   * Get recordId
   * @return recordId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getRecordId() {
    return recordId;
  }

  public void setRecordId(Integer recordId) {
    this.recordId = recordId;
  }

  public ZoomResponse canCreate(Boolean canCreate) {
    this.canCreate = canCreate;
    return this;
  }

  /**
   * Si el perfil puede crear registros en la pestaña contextual
   * @return canCreate
   **/
  @Schema(description = "Si el perfil puede crear registros en la pestaña contextual")
  
    public Boolean isCanCreate() {
    return canCreate;
  }

  public void setCanCreate(Boolean canCreate) {
    this.canCreate = canCreate;
  }

  public ZoomResponse browse(Boolean browse) {
    this.browse = browse;
    return this;
  }

  /**
   * Apertura de mantenimiento sin bloqueo de identidad
   * @return browse
   **/
  @Schema(description = "Apertura de mantenimiento sin bloqueo de identidad")
  
    public Boolean isBrowse() {
    return browse;
  }

  public void setBrowse(Boolean browse) {
    this.browse = browse;
  }

  public ZoomResponse ancestors(Map<String, Map<String, Integer>> ancestors) {
    this.ancestors = ancestors;
    return this;
  }

  public ZoomResponse putAncestorsItem(String key, Map<String, Integer> ancestorsItem) {
    this.ancestors.put(key, ancestorsItem);
    return this;
  }

  /**
   * Identidades de las pestañas ancestrales, por AD_Tab_ID
   * @return ancestors
   **/
  @Schema(required = true, description = "Identidades de las pestañas ancestrales, por AD_Tab_ID")
      @NotNull
    @Valid
    public Map<String, Map<String, Integer>> getAncestors() {
    return ancestors;
  }

  public void setAncestors(Map<String, Map<String, Integer>> ancestors) {
    this.ancestors = ancestors;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ZoomResponse zoomResponse = (ZoomResponse) o;
    return Objects.equals(this.windowId, zoomResponse.windowId) &&
        Objects.equals(this.tabId, zoomResponse.tabId) &&
        Objects.equals(this.recordId, zoomResponse.recordId) &&
        Objects.equals(this.canCreate, zoomResponse.canCreate) &&
        Objects.equals(this.browse, zoomResponse.browse) &&
        Objects.equals(this.ancestors, zoomResponse.ancestors);
  }

  @Override
  public int hashCode() {
    return Objects.hash(windowId, tabId, recordId, canCreate, browse, ancestors);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class ZoomResponse {\n");
    
    sb.append("    windowId: ").append(toIndentedString(windowId)).append("\n");
    sb.append("    tabId: ").append(toIndentedString(tabId)).append("\n");
    sb.append("    recordId: ").append(toIndentedString(recordId)).append("\n");
    sb.append("    canCreate: ").append(toIndentedString(canCreate)).append("\n");
    sb.append("    browse: ").append(toIndentedString(browse)).append("\n");
    sb.append("    ancestors: ").append(toIndentedString(ancestors)).append("\n");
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
