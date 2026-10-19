package ar.edu.utn.frba.dds.logistica.dto.planificacion;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class DonacionLogisticaDTO {

  private String donacionId;
  private String direccionDestino;
  private Double latitudDestino;
  private Double longitudDestino;
  private Double pesoTotalKg;
  private Double volumenTotalM3;
  private String nombreBeneficiaria;

  @JsonCreator
  public DonacionLogisticaDTO(
      @JsonProperty("donacionId") String donacionId,
      @JsonProperty("direccionDestino") String direccionDestino,
      @JsonProperty("latitudDestino") Double latitudDestino,
      @JsonProperty("longitudDestino") Double longitudDestino,
      @JsonProperty("pesoTotalKg") Double pesoTotalKg,
      @JsonProperty("volumenTotalM3") Double volumenTotalM3,
      @JsonProperty("nombreBeneficiaria") String nombreBeneficiaria,
      @JsonProperty("entidadBeneficiariaId") String entidadBeneficiariaId) {
    this.donacionId = donacionId;
    this.direccionDestino = direccionDestino;
    this.latitudDestino = latitudDestino;
    this.longitudDestino = longitudDestino;
    this.pesoTotalKg = pesoTotalKg;
    this.volumenTotalM3 = volumenTotalM3;
    this.nombreBeneficiaria = nombreBeneficiaria;
    this.entidadBeneficiariaId = entidadBeneficiariaId;
  }

  public String getDonacionId() { return donacionId; }
  public String getDireccionDestino() { return direccionDestino; }
  public Double getLatitudDestino() { return latitudDestino; }
  public Double getLongitudDestino() { return longitudDestino; }
  public Double getPesoTotalKg() { return pesoTotalKg; }
  public Double getVolumenTotalM3() { return volumenTotalM3; }
  public String getNombreBeneficiaria() { return nombreBeneficiaria; }
  private String entidadBeneficiariaId;
  public String getEntidadBeneficiariaId() { return entidadBeneficiariaId; }
}