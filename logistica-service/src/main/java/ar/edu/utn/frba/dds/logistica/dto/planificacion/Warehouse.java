package ar.edu.utn.frba.dds.logistica.dto.planificacion;

public class Warehouse {

  private Double latitude;
  private Double longitude;

  public Warehouse(Double latitude, Double longitude) {
    this.latitude = latitude;
    this.longitude = longitude;
  }

  // Getters
  public Double getLatitude() { return latitude; }
  public Double getLongitude() { return longitude; }
}