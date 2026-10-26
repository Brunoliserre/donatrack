package ar.edu.utn.frba.dds.web.forms;

import ar.edu.utn.frba.dds.web.dto.LogisticaDtos;
import jakarta.validation.constraints.*;

public class CamionForm {
    @NotBlank @Pattern(regexp = "[A-Za-z0-9]{6,7}")
    private String patente;
    @NotNull @Positive
    private Double capacidadVolumen;
    @NotNull @Positive @Max(10)
    private Double altura;
    @NotNull @Positive
    private Double capacidadCarga;

    /** Opcional: sin GPS el camión no puede informar su posición. */
    @Size(max = 50) @Pattern(regexp = "[A-Za-z0-9._-]*")
    private String identificadorGps;

    public static CamionForm empty() { return new CamionForm(); }

    public static CamionForm desde(LogisticaDtos.Camion camion) {
        CamionForm form = new CamionForm();
        form.patente = camion.patente();
        form.capacidadVolumen = camion.capacidadVolumen();
        form.altura = camion.altura();
        form.capacidadCarga = camion.capacidadCarga();
        form.identificadorGps = camion.identificadorGps();
        return form;
    }

    public String getIdentificadorGps() { return identificadorGps; }
    public void setIdentificadorGps(String value) { identificadorGps = value == null ? null : value.trim(); }
    public String getPatente() { return patente; }
    /** "ab 123-cd" y "AB123CD" son la misma patente: se guarda sin espacios ni guiones y en mayúsculas. */
    public void setPatente(String value) {
        patente = value == null ? null : value.replaceAll("[\\s-]", "").toUpperCase(java.util.Locale.ROOT);
    }
    public Double getCapacidadVolumen() { return capacidadVolumen; }
    public void setCapacidadVolumen(Double value) { capacidadVolumen = value; }
    public Double getAltura() { return altura; }
    public void setAltura(Double value) { altura = value; }
    public Double getCapacidadCarga() { return capacidadCarga; }
    public void setCapacidadCarga(Double value) { capacidadCarga = value; }
}
