package ar.edu.utn.frba.dds.logistica.dto.webhook;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class WebhookUnassignedDelivery {

  private String deliveryCode;
  private String reason;

  public String getDeliveryCode() { return deliveryCode; }
  public void setDeliveryCode(String deliveryCode) { this.deliveryCode = deliveryCode; }

  public String getReason() { return reason; }
  public void setReason(String reason) { this.reason = reason; }
}