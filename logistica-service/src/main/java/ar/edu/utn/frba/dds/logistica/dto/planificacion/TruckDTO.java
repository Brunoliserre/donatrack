package ar.edu.utn.frba.dds.logistica.dto.planificacion;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;

public class TruckDTO {

  private String truckId;
  private Double weightCapacityKg;
  private Double volumeCapacityM3;

  public TruckDTO(String truckId, Double weightCapacityKg, Double volumeCapacityM3) {
    this.truckId = truckId;
    this.weightCapacityKg = weightCapacityKg;
    this.volumeCapacityM3 = volumeCapacityM3;
  }

  /**
   * Convierte un Camion de dominio al formato que espera la API.
   */
  public static TruckDTO crearDesde(Camion camion) {
    return new TruckDTO(
        camion.getPatente(),
        camion.getCapacidadCarga().doubleValue(),
        camion.getCapacidadVolumen().doubleValue()
    );
  }

  // Getters
  public String getTruckId() { return truckId; }
  public Double getWeightCapacityKg() { return weightCapacityKg; }
  public Double getVolumeCapacityM3() { return volumeCapacityM3; }
}