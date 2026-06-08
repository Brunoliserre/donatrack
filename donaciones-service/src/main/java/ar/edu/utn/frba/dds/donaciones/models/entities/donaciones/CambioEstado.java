package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import java.time.LocalDate;

public class CambioEstado {
    private LocalDate fecha;
    private EstadoDonacion estadoAnterior;
    private EstadoDonacion estadoNuevo;
    private String justificacion;

    public CambioEstado(LocalDate fecha, EstadoDonacion estadoAnterior, EstadoDonacion estadoNuevo, String justificacion) {
        this.fecha = fecha;
        this.estadoAnterior = estadoAnterior;
        this.estadoNuevo = estadoNuevo;
        this.justificacion = justificacion;
    }

    public LocalDate getFecha()                 { return fecha; }
    public EstadoDonacion getEstadoAnterior()   { return estadoAnterior; }
    public EstadoDonacion getEstadoNuevo()      { return estadoNuevo; }
    public String getJustificacion()            { return justificacion; }
}
