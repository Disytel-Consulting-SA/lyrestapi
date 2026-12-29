package org.libertya.api.stub.model;

import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.libertya.api.stub.model.OprcIdNameOption;
import org.springframework.validation.annotation.Validated;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * Sólo se incluyen las dimensiones activas del esquema contable principal. Opciones autorizadas de la organización seleccionada y compartidas.
 */
@Schema(description = "Sólo se incluyen las dimensiones activas del esquema contable principal. Opciones autorizadas de la organización seleccionada y compartidas.")
@Validated



public class OprcAccountingDimensions   {
  @JsonProperty("campaigns")
  @Valid
  private List<OprcIdNameOption> campaigns = null;

  @JsonProperty("projects")
  @Valid
  private List<OprcIdNameOption> projects = null;

  public OprcAccountingDimensions campaigns(List<OprcIdNameOption> campaigns) {
    this.campaigns = campaigns;
    return this;
  }

  public OprcAccountingDimensions addCampaignsItem(OprcIdNameOption campaignsItem) {
    if (this.campaigns == null) {
      this.campaigns = new ArrayList<>();
    }
    this.campaigns.add(campaignsItem);
    return this;
  }

  /**
   * Get campaigns
   * @return campaigns
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getCampaigns() {
    return campaigns;
  }

  public void setCampaigns(List<OprcIdNameOption> campaigns) {
    this.campaigns = campaigns;
  }

  public OprcAccountingDimensions projects(List<OprcIdNameOption> projects) {
    this.projects = projects;
    return this;
  }

  public OprcAccountingDimensions addProjectsItem(OprcIdNameOption projectsItem) {
    if (this.projects == null) {
      this.projects = new ArrayList<>();
    }
    this.projects.add(projectsItem);
    return this;
  }

  /**
   * Get projects
   * @return projects
   **/
  @Schema(description = "")
      @Valid
    public List<OprcIdNameOption> getProjects() {
    return projects;
  }

  public void setProjects(List<OprcIdNameOption> projects) {
    this.projects = projects;
  }


  @Override
  public boolean equals(java.lang.Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    OprcAccountingDimensions oprcAccountingDimensions = (OprcAccountingDimensions) o;
    return Objects.equals(this.campaigns, oprcAccountingDimensions.campaigns) &&
        Objects.equals(this.projects, oprcAccountingDimensions.projects);
  }

  @Override
  public int hashCode() {
    return Objects.hash(campaigns, projects);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class OprcAccountingDimensions {\n");
    
    sb.append("    campaigns: ").append(toIndentedString(campaigns)).append("\n");
    sb.append("    projects: ").append(toIndentedString(projects)).append("\n");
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
