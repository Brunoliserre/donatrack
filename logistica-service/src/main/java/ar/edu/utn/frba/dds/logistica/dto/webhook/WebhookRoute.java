package ar.edu.utn.frba.dds.logistica.dto.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class WebhookRoute {

  private String truckId;
  private String assignedRouteId;
  private String estimatedStartTime;
  private String estimatedEndTime;
  private Double totalDistanceKm;
  private Integer totalDurationMins;
  private List<WebhookStop> stops;

  public String getTruckId() { return truckId; }
  public void setTruckId(String truckId) { this.truckId = truckId; }

  public String getAssignedRouteId() { return assignedRouteId; }
  public void setAssignedRouteId(String assignedRouteId) { this.assignedRouteId = assignedRouteId; }

  public String getEstimatedStartTime() { return estimatedStartTime; }
  public void setEstimatedStartTime(String estimatedStartTime) { this.estimatedStartTime = estimatedStartTime; }

  public String getEstimatedEndTime() { return estimatedEndTime; }
  public void setEstimatedEndTime(String estimatedEndTime) { this.estimatedEndTime = estimatedEndTime; }

  public Double getTotalDistanceKm() { return totalDistanceKm; }
  public void setTotalDistanceKm(Double totalDistanceKm) { this.totalDistanceKm = totalDistanceKm; }

  public Integer getTotalDurationMins() { return totalDurationMins; }
  public void setTotalDurationMins(Integer totalDurationMins) { this.totalDurationMins = totalDurationMins; }

  public List<WebhookStop> getStops() { return stops; }
  public void setStops(List<WebhookStop> stops) { this.stops = stops; }
}