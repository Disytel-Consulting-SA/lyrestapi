package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.InlineResponse2003Entries;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * InlineResponse2003
 */
@Validated



public class InlineResponse2003   {
  @JsonProperty("attachment_id")
  private Integer attachmentId = null;

  @JsonProperty("version")
  private String version = null;

  @JsonProperty("text")
  private String text = null;

  @JsonProperty("can_write")
  private Boolean canWrite = null;

  @JsonProperty("local_enabled")
  private Boolean localEnabled = null;

  @JsonProperty("remote_enabled")
  private Boolean remoteEnabled = null;

  @JsonProperty("local_max_bytes")
  private Integer localMaxBytes = null;

  @JsonProperty("remote_max_bytes")
  private Integer remoteMaxBytes = null;

  @JsonProperty("entries")
  @Valid
  private List<InlineResponse2003Entries> entries = null;

  public InlineResponse2003 attachmentId(Integer attachmentId) {
    this.attachmentId = attachmentId;
    return this;
  }

  /**
   * Get attachmentId
   * @return attachmentId
   **/
  @Schema(description = "")
  
    public Integer getAttachmentId() {
    return attachmentId;
  }

  public void setAttachmentId(Integer attachmentId) {
    this.attachmentId = attachmentId;
  }

  public InlineResponse2003 version(String version) {
    this.version = version;
    return this;
  }

  /**
   * Get version
   * @return version
   **/
  @Schema(description = "")
  
    public String getVersion() {
    return version;
  }

  public void setVersion(String version) {
    this.version = version;
  }

  public InlineResponse2003 text(String text) {
    this.text = text;
    return this;
  }

  /**
   * Get text
   * @return text
   **/
  @Schema(description = "")
  
    public String getText() {
    return text;
  }

  public void setText(String text) {
    this.text = text;
  }

  public InlineResponse2003 canWrite(Boolean canWrite) {
    this.canWrite = canWrite;
    return this;
  }

  /**
   * Get canWrite
   * @return canWrite
   **/
  @Schema(description = "")
  
    public Boolean isCanWrite() {
    return canWrite;
  }

  public void setCanWrite(Boolean canWrite) {
    this.canWrite = canWrite;
  }

  public InlineResponse2003 localEnabled(Boolean localEnabled) {
    this.localEnabled = localEnabled;
    return this;
  }

  /**
   * Get localEnabled
   * @return localEnabled
   **/
  @Schema(description = "")
  
    public Boolean isLocalEnabled() {
    return localEnabled;
  }

  public void setLocalEnabled(Boolean localEnabled) {
    this.localEnabled = localEnabled;
  }

  public InlineResponse2003 remoteEnabled(Boolean remoteEnabled) {
    this.remoteEnabled = remoteEnabled;
    return this;
  }

  /**
   * Get remoteEnabled
   * @return remoteEnabled
   **/
  @Schema(description = "")
  
    public Boolean isRemoteEnabled() {
    return remoteEnabled;
  }

  public void setRemoteEnabled(Boolean remoteEnabled) {
    this.remoteEnabled = remoteEnabled;
  }

  public InlineResponse2003 localMaxBytes(Integer localMaxBytes) {
    this.localMaxBytes = localMaxBytes;
    return this;
  }

  /**
   * Get localMaxBytes
   * @return localMaxBytes
   **/
  @Schema(description = "")
  
    public Integer getLocalMaxBytes() {
    return localMaxBytes;
  }

  public void setLocalMaxBytes(Integer localMaxBytes) {
    this.localMaxBytes = localMaxBytes;
  }

  public InlineResponse2003 remoteMaxBytes(Integer remoteMaxBytes) {
    this.remoteMaxBytes = remoteMaxBytes;
    return this;
  }

  /**
   * Get remoteMaxBytes
   * @return remoteMaxBytes
   **/
  @Schema(description = "")
  
    public Integer getRemoteMaxBytes() {
    return remoteMaxBytes;
  }

  public void setRemoteMaxBytes(Integer remoteMaxBytes) {
    this.remoteMaxBytes = remoteMaxBytes;
  }

  public InlineResponse2003 entries(List<InlineResponse2003Entries> entries) {
    this.entries = entries;
    return this;
  }

  public InlineResponse2003 addEntriesItem(InlineResponse2003Entries entriesItem) {
    if (this.entries == null) {
      this.entries = new ArrayList<>();
    }
    this.entries.add(entriesItem);
    return this;
  }

  /**
   * Get entries
   * @return entries
   **/
  @Schema(description = "")
      @Valid
    public List<InlineResponse2003Entries> getEntries() {
    return entries;
  }

  public void setEntries(List<InlineResponse2003Entries> entries) {
    this.entries = entries;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    InlineResponse2003 inlineResponse2003 = (InlineResponse2003) o;
    return Objects.equals(this.attachmentId, inlineResponse2003.attachmentId) &&
        Objects.equals(this.version, inlineResponse2003.version) &&
        Objects.equals(this.text, inlineResponse2003.text) &&
        Objects.equals(this.canWrite, inlineResponse2003.canWrite) &&
        Objects.equals(this.localEnabled, inlineResponse2003.localEnabled) &&
        Objects.equals(this.remoteEnabled, inlineResponse2003.remoteEnabled) &&
        Objects.equals(this.localMaxBytes, inlineResponse2003.localMaxBytes) &&
        Objects.equals(this.remoteMaxBytes, inlineResponse2003.remoteMaxBytes) &&
        Objects.equals(this.entries, inlineResponse2003.entries);
  }

  @Override
  public int hashCode() {
    return Objects.hash(attachmentId, version, text, canWrite, localEnabled, remoteEnabled, localMaxBytes, remoteMaxBytes, entries);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class InlineResponse2003 {\n");
    
    sb.append("    attachmentId: ").append(toIndentedString(attachmentId)).append("\n");
    sb.append("    version: ").append(toIndentedString(version)).append("\n");
    sb.append("    text: ").append(toIndentedString(text)).append("\n");
    sb.append("    canWrite: ").append(toIndentedString(canWrite)).append("\n");
    sb.append("    localEnabled: ").append(toIndentedString(localEnabled)).append("\n");
    sb.append("    remoteEnabled: ").append(toIndentedString(remoteEnabled)).append("\n");
    sb.append("    localMaxBytes: ").append(toIndentedString(localMaxBytes)).append("\n");
    sb.append("    remoteMaxBytes: ").append(toIndentedString(remoteMaxBytes)).append("\n");
    sb.append("    entries: ").append(toIndentedString(entries)).append("\n");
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
