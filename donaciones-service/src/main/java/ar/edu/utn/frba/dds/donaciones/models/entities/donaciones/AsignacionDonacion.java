package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDate;

public class AsignacionDonacion {
    private Donacion donacion;
    private Double scoreSeleccionado;
    private LocalDate fechaConfirmacion;

    public AsignacionDonacion(Donacion donacion, Double scoreSeleccionado, LocalDate fechaConfirmacion) {
        this.donacion = donacion;
        this.scoreSeleccionado = scoreSeleccionado;
        this.fechaConfirmacion = fechaConfirmacion;
    }

    @JsonIgnore
    public Donacion getDonacion() {
        return donacion;
    }

    public LocalDate getFechaConfirmacion() {
        return fechaConfirmacion;
    }
}
