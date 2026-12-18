package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * InlineResponse2003Entries
 */
@Validated



public class InlineResponse2003Entries   {
  @JsonProperty("index")
  private Integer index = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("remote")
  private Boolean remote = null;

  public InlineResponse2003Entries index(Integer index) {
    this.index = index;
    return this;
  }

  /**
   * Get index
   * minimum: 0
   * @return index
   **/
  @Schema(description = "")
  
  @Min(0)  public Integer getIndex() {
    return index;
  }

  public void setIndex(Integer index) {
    this.index = index;
  }

  public InlineResponse2003Entries name(String name) {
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

  public InlineResponse2003Entries remote(Boolean remote) {
    this.remote = remote;
    return this;
  }

  /**
   * Get remote
   * @return remote
   **/
  @Schema(description = "")
  
    public Boolean isRemote() {
    return remote;
  }

  public void setRemote(Boolean remote) {
    this.remote = remote;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    InlineResponse2003Entries inlineResponse2003Entries = (InlineResponse2003Entries) o;
    return Objects.equals(this.index, inlineResponse2003Entries.index) &&
        Objects.equals(this.name, inlineResponse2003Entries.name) &&
        Objects.equals(this.remote, inlineResponse2003Entries.remote);
  }

  @Override
  public int hashCode() {
    return Objects.hash(index, name, remote);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class InlineResponse2003Entries {\n");
    
    sb.append("    index: ").append(toIndentedString(index)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    remote: ").append(toIndentedString(remote)).append("\n");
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
