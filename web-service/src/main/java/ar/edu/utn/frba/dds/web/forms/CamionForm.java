package ar.edu.utn.frba.dds.web.forms;

import jakarta.validation.constraints.*;

public class CamionForm {
    @NotBlank @Size(max = 20)
    private String patente;
    @NotNull @Positive
    private Double capacidadVolumen;
    @NotNull @Positive
    private Double altura;
    @NotNull @Positive
    private Double capacidadCarga;

    public static CamionForm empty() { return new CamionForm(); }
    public String getPatente() { return patente; }
    public void setPatente(String value) { patente = value; }
    public Double getCapacidadVolumen() { return capacidadVolumen; }
    public void setCapacidadVolumen(Double value) { capacidadVolumen = value; }
    public Double getAltura() { return altura; }
    public void setAltura(Double value) { altura = value; }
    public Double getCapacidadCarga() { return capacidadCarga; }
    public void setCapacidadCarga(Double value) { capacidadCarga = value; }
}
