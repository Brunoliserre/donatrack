package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "Historial_Estados_Donaciones")
public class CambioEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "donacion_id")
    private Donacion donacion;

    @Column(name = "fecha_hora")
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior")
    private EstadosDonacion estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo")
    private EstadosDonacion estadoNuevo;

    private String justificacion;

    @ManyToOne
    @JoinColumn(name = "administrador_id")
    private Administrador administrador;

    protected CambioEstado() {}

    public CambioEstado(LocalDate fecha, EstadosDonacion estadoAnterior, EstadosDonacion estadoNuevo, String justificacion) {
        this(fecha, estadoAnterior, estadoNuevo, justificacion, null);
    }

    public CambioEstado(LocalDate fecha, EstadosDonacion estadoAnterior, EstadosDonacion estadoNuevo, String justificacion, Administrador administrador) {
        this.fecha = fecha;
        this.estadoAnterior = estadoAnterior;
        this.estadoNuevo = estadoNuevo;
        this.justificacion = justificacion;
        this.administrador = administrador;
    }

    void setDonacion(Donacion donacion) { this.donacion = donacion; }

    public LocalDate getFecha()                 { return fecha; }
    public EstadosDonacion getEstadoAnterior()   { return estadoAnterior; }
    public EstadosDonacion getEstadoNuevo()      { return estadoNuevo; }
    public String getJustificacion()            { return justificacion; }
    public Administrador getAdministrador()     { return administrador; }
    public Long getId() { return id; }
}
