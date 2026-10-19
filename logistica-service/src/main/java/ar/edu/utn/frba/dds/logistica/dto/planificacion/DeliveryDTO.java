package ar.edu.utn.frba.dds.logistica.dto.planificacion;

import com.fasterxml.jackson.annotation.JsonProperty;

public class DeliveryDTO {

  private String deliveryCode;
  private Double latitude;
  private Double longitude;
  private String address;

  // La API espera WeightKg y VolumeM3 en PascalCase
  @JsonProperty("WeightKg")
  private Double weightKg;

  @JsonProperty("VolumeM3")
  private Double volumeM3;

  public DeliveryDTO(String deliveryCode, Double latitude, Double longitude,
                     String address, Double weightKg, Double volumeM3) {
    this.deliveryCode = deliveryCode;
    this.latitude = latitude;
    this.longitude = longitude;
    this.address = address;
    this.weightKg = weightKg;
    this.volumeM3 = volumeM3;
  }

  /**
   * Convierte una Entrega de dominio al formato que espera la API.
   */
  public static DeliveryDTO crearDesde(DonacionLogisticaDTO donacion) {
    return new DeliveryDTO(
        donacion.getDonacionId(),
        donacion.getLatitudDestino(),
        donacion.getLongitudDestino(),
        donacion.getDireccionDestino(),
        donacion.getPesoTotalKg(),
        donacion.getVolumenTotalM3()
    );
  }

  // Getters
  public String getDeliveryCode() { return deliveryCode; }
  public Double getLatitude() { return latitude; }
  public Double getLongitude() { return longitude; }
  public String getAddress() { return address; }
  public Double getWeightKg() { return weightKg; }
  public Double getVolumeM3() { return volumeM3; }
}