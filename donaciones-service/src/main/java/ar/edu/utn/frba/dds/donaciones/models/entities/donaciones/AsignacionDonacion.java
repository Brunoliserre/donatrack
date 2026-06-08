package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDate;

public class AsignacionDonacion {
    private Donacion donacion;
    private Necesidad necesidad;
    private Double scoreSeleccionado;
    private LocalDate fechaConfirmacion;

    public AsignacionDonacion(Donacion donacion, Necesidad necesidad, Double scoreSeleccionado, LocalDate fechaConfirmacion) {
        this.donacion = donacion;
        this.necesidad = necesidad;
        this.scoreSeleccionado = scoreSeleccionado;
        this.fechaConfirmacion = fechaConfirmacion;
    }

    @JsonIgnore
    public Donacion getDonacion() {
        return donacion;
    }

    @JsonIgnore
    public Necesidad getNecesidad() {
        return necesidad;
    }

    public LocalDate getFechaConfirmacion() {
        return fechaConfirmacion;
    }
}
