package necesidades;

import donaciones.Donacion;
import java.time.LocalDate;

public class Asignacion {
    private Donacion donacion;
    private LocalDate fechaDeAsignacion;

    public Asignacion(Donacion donacion, LocalDate fechaDeAsignacion) {
        this.donacion = donacion;
        this.fechaDeAsignacion = fechaDeAsignacion;
    }

    public Integer getCantidad() {
        return this.donacion.getCantidad();
    }

    public LocalDate getFechaDeAsignacion() {
        return this.fechaDeAsignacion;
    }

    public Donacion getDonacion() {
        return this.donacion;
    }
}

