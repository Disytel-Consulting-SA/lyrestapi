package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * RecordIdChangesBody
 */
@Validated



public class RecordIdChangesBody   {
  @JsonProperty("changes")
  private String changes = null;

  @JsonProperty("files")
  @Valid
  private List<String> files = null;

  public RecordIdChangesBody changes(String changes) {
    this.changes = changes;
    return this;
  }

  /**
   * JSON con attachment_id, version, text, remove (índices), remote (boolean por archivo) y delete_all
   * @return changes
   **/
  @Schema(required = true, description = "JSON con attachment_id, version, text, remove (índices), remote (boolean por archivo) y delete_all")
      @NotNull

    public String getChanges() {
    return changes;
  }

  public void setChanges(String changes) {
    this.changes = changes;
  }

  public RecordIdChangesBody files(List<String> files) {
    this.files = files;
    return this;
  }

  public RecordIdChangesBody addFilesItem(String filesItem) {
    if (this.files == null) {
      this.files = new ArrayList<>();
    }
    this.files.add(filesItem);
    return this;
  }

  /**
   * Get files
   * @return files
   **/
  @Schema(description = "")
  
    public List<String> getFiles() {
    return files;
  }

  public void setFiles(List<String> files) {
    this.files = files;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    RecordIdChangesBody recordIdChangesBody = (RecordIdChangesBody) o;
    return Objects.equals(this.changes, recordIdChangesBody.changes) &&
        Objects.equals(this.files, recordIdChangesBody.files);
  }

  @Override
  public int hashCode() {
    return Objects.hash(changes, files);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class RecordIdChangesBody {\n");
    
    sb.append("    changes: ").append(toIndentedString(changes)).append("\n");
    sb.append("    files: ").append(toIndentedString(files)).append("\n");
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
