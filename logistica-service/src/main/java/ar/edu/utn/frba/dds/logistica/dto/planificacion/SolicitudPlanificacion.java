package ar.edu.utn.frba.dds.logistica.dto.planificacion;

import java.util.List;

/**
 * Cuerpo de POST /api/v1/plan-route. La URL de callback no viaja en la
 * solicitud: se registra una única vez por grupo (POST /api/v1/groups).
 */
public class SolicitudPlanificacion {

  private String requestId;
  private TimeWindow timeWindow;
  private Warehouse warehouse;
  private List<DeliveryDTO> deliveries;
  private List<TruckDTO> trucks;

  public SolicitudPlanificacion(String requestId, TimeWindow timeWindow, Warehouse warehouse,
                                List<DeliveryDTO> deliveries, List<TruckDTO> trucks) {
    this.requestId = requestId;
    this.timeWindow = timeWindow;
    this.warehouse = warehouse;
    this.deliveries = deliveries;
    this.trucks = trucks;
  }

  // Getters
  public String getRequestId() { return requestId; }
  public TimeWindow getTimeWindow() { return timeWindow; }
  public Warehouse getWarehouse() { return warehouse; }
  public List<DeliveryDTO> getDeliveries() { return deliveries; }
  public List<TruckDTO> getTrucks() { return trucks; }
}
