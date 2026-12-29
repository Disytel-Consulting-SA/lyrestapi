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
 * Presente sólo si CORE requiere autorización adicional para una OP normal.
 */
@Schema(description = "Presente sólo si CORE requiere autorización adicional para una OP normal.")
@Validated



public class OprcAuthorizationRequirement   {
  /**
   * Gets or Sets mode
   */
  public enum ModeEnum {
    UNIQUE_KEY("unique_key"),
    
    USER_PASSWORD("user_password");

    private String value;

    ModeEnum(String value) {
      this.value = value;
    }

    @Override
    @JsonValue
    public String toString() {
      return String.valueOf(value);
    }

    @JsonCreator
    public static ModeEnum fromValue(String text) {
      for (ModeEnum b : ModeEnum.values()) {
        if (String.valueOf(b.value).equals(text)) {
          return b;
        }
      }
      return null;
    }
  }
  @JsonProperty("mode")
  private ModeEnum mode = null;

  @JsonProperty("reason")
  private String reason = null;

  @JsonProperty("pending_count")
  private Integer pendingCount = null;

  @JsonProperty("applied_count")
  private Integer appliedCount = null;

  public OprcAuthorizationRequirement mode(ModeEnum mode) {
    this.mode = mode;
    return this;
  }

  /**
   * Get mode
   * @return mode
   **/
  @Schema(required = true, description = "")
      @NotNull

    public ModeEnum getMode() {
    return mode;
  }

  public void setMode(ModeEnum mode) {
    this.mode = mode;
  }

  public OprcAuthorizationRequirement reason(String reason) {
    this.reason = reason;
    return this;
  }

  /**
   * Get reason
   * @return reason
   **/
  @Schema(required = true, description = "")
      @NotNull

    public String getReason() {
    return reason;
  }

  public void setReason(String reason) {
    this.reason = reason;
  }

  public OprcAuthorizationRequirement pendingCount(Integer pendingCount) {
    this.pendingCount = pendingCount;
    return this;
  }

  /**
   * Get pendingCount
   * @return pendingCount
   **/
  @Schema(description = "")
  
    public Integer getPendingCount() {
    return pendingCount;
  }

  public void setPendingCount(Integer pendingCount) {
    this.pendingCount = pendingCount;
  }

  public OprcAuthorizationRequirement appliedCount(Integer appliedCount) {
    this.appliedCount = appliedCount;
    return this;
  }

  /**
   * Get appliedCount
   * @return appliedCount
   **/
  @Schema(description = "")
  
    public Integer getAppliedCount() {
    return appliedCount;
  }

  public void setAppliedCount(Integer appliedCount) {
    this.appliedCount = appliedCount;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcAuthorizationRequirement oprcAuthorizationRequirement = (OprcAuthorizationRequirement) o;
    return Objects.equals(this.mode, oprcAuthorizationRequirement.mode) &&
        Objects.equals(this.reason, oprcAuthorizationRequirement.reason) &&
        Objects.equals(this.pendingCount, oprcAuthorizationRequirement.pendingCount) &&
        Objects.equals(this.appliedCount, oprcAuthorizationRequirement.appliedCount);
  }

  @Override
  public int hashCode() {
    return Objects.hash(mode, reason, pendingCount, appliedCount);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcAuthorizationRequirement {\n");
    
    sb.append("    mode: ").append(toIndentedString(mode)).append("\n");
    sb.append("    reason: ").append(toIndentedString(reason)).append("\n");
    sb.append("    pendingCount: ").append(toIndentedString(pendingCount)).append("\n");
    sb.append("    appliedCount: ").append(toIndentedString(appliedCount)).append("\n");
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
