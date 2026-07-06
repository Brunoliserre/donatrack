package ar.edu.utn.frba.dds.logistica.dto.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class WebhookData {

  private List<WebhookRoute> routes;

  @JsonProperty("unassignedDeliveries")
  private List<WebhookUnassignedDelivery> unassignedDeliveries;

  public List<WebhookRoute> getRoutes() { return routes; }
  public void setRoutes(List<WebhookRoute> routes) { this.routes = routes; }

  public List<WebhookUnassignedDelivery> getUnassignedDeliveries() { return unassignedDeliveries; }
  public void setUnassignedDeliveries(List<WebhookUnassignedDelivery> unassignedDeliveries) { this.unassignedDeliveries = unassignedDeliveries; }
}