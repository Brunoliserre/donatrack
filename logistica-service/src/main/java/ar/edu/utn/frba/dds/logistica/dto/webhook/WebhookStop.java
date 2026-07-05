package ar.edu.utn.frba.dds.logistica.dto.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class WebhookStop {

  private Integer stopNumber;
  private String deliveryCode;
  private String estimatedArrivalTime;

  public Integer getStopNumber() { return stopNumber; }
  public void setStopNumber(Integer stopNumber) { this.stopNumber = stopNumber; }

  public String getDeliveryCode() { return deliveryCode; }
  public void setDeliveryCode(String deliveryCode) { this.deliveryCode = deliveryCode; }

  public String getEstimatedArrivalTime() { return estimatedArrivalTime; }
  public void setEstimatedArrivalTime(String estimatedArrivalTime) { this.estimatedArrivalTime = estimatedArrivalTime; }
}