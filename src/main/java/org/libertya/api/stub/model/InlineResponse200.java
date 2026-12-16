package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.TokenoptionsOrganizations;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * InlineResponse200
 */
@Validated



public class InlineResponse200   {
  @JsonProperty("ad_client_id")
  private Integer adClientId = null;

  @JsonProperty("name")
  private String name = null;

  @JsonProperty("organizations")
  @Valid
  private List<TokenoptionsOrganizations> organizations = new ArrayList<>();

  public InlineResponse200 adClientId(Integer adClientId) {
    this.adClientId = adClientId;
    return this;
  }

  /**
   * Get adClientId
   * @return adClientId
   **/
  @Schema(required = true, description = "")
      @NotNull

    public Integer getAdClientId() {
    return adClientId;
  }

  public void setAdClientId(Integer adClientId) {
    this.adClientId = adClientId;
  }

  public InlineResponse200 name(String name) {
    this.name = name;
    return this;
  }

  /**
   * Get name
   * @return name
   **/
  @Schema(required = true, description = "")
      @NotNull

    public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public InlineResponse200 organizations(List<TokenoptionsOrganizations> organizations) {
    this.organizations = organizations;
    return this;
  }

  public InlineResponse200 addOrganizationsItem(TokenoptionsOrganizations organizationsItem) {
    this.organizations.add(organizationsItem);
    return this;
  }

  /**
   * Get organizations
   * @return organizations
   **/
  @Schema(required = true, description = "")
      @NotNull
    @Valid
    public List<TokenoptionsOrganizations> getOrganizations() {
    return organizations;
  }

  public void setOrganizations(List<TokenoptionsOrganizations> organizations) {
    this.organizations = organizations;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    InlineResponse200 inlineResponse200 = (InlineResponse200) o;
    return Objects.equals(this.adClientId, inlineResponse200.adClientId) &&
        Objects.equals(this.name, inlineResponse200.name) &&
        Objects.equals(this.organizations, inlineResponse200.organizations);
  }

  @Override
  public int hashCode() {
    return Objects.hash(adClientId, name, organizations);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class InlineResponse200 {\n");
    
    sb.append("    adClientId: ").append(toIndentedString(adClientId)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    organizations: ").append(toIndentedString(organizations)).append("\n");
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
