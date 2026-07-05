package ar.edu.utn.frba.dds.logistica.dto.planificacion;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import com.fasterxml.jackson.annotation.JsonProperty;

public class TruckDTO {

  @JsonProperty("truck_id")
  private String truckId;

  @JsonProperty("weight_capacity_kg")
  private Double weightCapacityKg;

  @JsonProperty("volume_capacity_m3")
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