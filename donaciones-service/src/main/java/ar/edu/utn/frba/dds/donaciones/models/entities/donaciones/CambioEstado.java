package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import java.time.LocalDate;

public class CambioEstado {
    private LocalDate fecha;
    private Estados estadoAnterior;
    private Estados estadoNuevo;
    private String justificacion;
    private Administrador administrador;

    public CambioEstado(LocalDate fecha, Estados estadoAnterior, Estados estadoNuevo, String justificacion) {
        this(fecha, estadoAnterior, estadoNuevo, justificacion, null);
    }

    public CambioEstado(LocalDate fecha, Estados estadoAnterior, Estados estadoNuevo, String justificacion, Administrador administrador) {
        this.fecha = fecha;
        this.estadoAnterior = estadoAnterior;
        this.estadoNuevo = estadoNuevo;
        this.justificacion = justificacion;
        this.administrador = administrador;
    }

    public LocalDate getFecha()                 { return fecha; }
    public Estados getEstadoAnterior()          { return estadoAnterior; }
    public Estados getEstadoNuevo()             { return estadoNuevo; }
    public String getJustificacion()            { return justificacion; }
    public Administrador getAdministrador()     { return administrador; }
}
