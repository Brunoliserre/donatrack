package ar.edu.utn.frba.dds.logistica.dto.planificacion;

public class Warehouse {

  private Double latitude;
  private Double longitude;
  private String address;

  public Warehouse(Double latitude, Double longitude, String address) {
    this.latitude = latitude;
    this.longitude = longitude;
    this.address = address;
  }

  // Getters
  public Double getLatitude() { return latitude; }
  public Double getLongitude() { return longitude; }
  public String getAddress() { return address; }
}
