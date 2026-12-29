package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Sólo si el preview requiere autorización adicional. Las credenciales se validan en la emisión sin cambiar el usuario de sesión.
 */
@Schema(description = "Sólo si el preview requiere autorización adicional. Las credenciales se validan en la emisión sin cambiar el usuario de sesión.")
@Validated



public class OprcAuthorizationCredentials   {
  @JsonProperty("username")
  private String username = null;

  @JsonProperty("password")
  private String password = null;

  public OprcAuthorizationCredentials username(String username) {
    this.username = username;
    return this;
  }

  /**
   * Omitir para clave única
   * @return username
   **/
  @Schema(description = "Omitir para clave única")
  
  @Size(max=255)   public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public OprcAuthorizationCredentials password(String password) {
    this.password = password;
    return this;
  }

  /**
   * Get password
   * @return password
   **/
  @Schema(required = true, description = "")
      @NotNull

    public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcAuthorizationCredentials oprcAuthorizationCredentials = (OprcAuthorizationCredentials) o;
    return Objects.equals(this.username, oprcAuthorizationCredentials.username) &&
        Objects.equals(this.password, oprcAuthorizationCredentials.password);
  }

  @Override
  public int hashCode() {
    return Objects.hash(username, password);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcAuthorizationCredentials {\n");
    
    sb.append("    username: ").append(toIndentedString(username)).append("\n");
    sb.append("    password: ").append(toIndentedString(password)).append("\n");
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
