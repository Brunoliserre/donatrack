package ar.edu.utn.frba.dds.logistica.dto.planificacion;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class SolicitudPlanificacion {

  @JsonProperty("request_id")
  private String requestId;

  @JsonProperty("time_window")
  private TimeWindow timeWindow;

  private Warehouse warehouse;

  private List<DeliveryDTO> deliveries;

  private List<TruckDTO> trucks;

  @JsonProperty("callback_url")
  private String callbackUrl;

  public SolicitudPlanificacion(String requestId, TimeWindow timeWindow,
                                Double warehouseLat, Double warehouseLng,
                                List<DeliveryDTO> deliveries, List<TruckDTO> trucks,
                                String callbackUrl) {
    this.requestId = requestId;
    this.timeWindow = timeWindow;
    this.warehouse = new Warehouse(warehouseLat, warehouseLng);
    this.deliveries = deliveries;
    this.trucks = trucks;
    this.callbackUrl = callbackUrl;
  }

  // Getters
  public String getRequestId() { return requestId; }
  public TimeWindow getTimeWindow() { return timeWindow; }
  public Warehouse getWarehouse() { return warehouse; }
  public List<DeliveryDTO> getDeliveries() { return deliveries; }
  public List<TruckDTO> getTrucks() { return trucks; }
  public String getCallbackUrl() { return callbackUrl; }
}