package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "Asignaciones_Donaciones")
public class AsignacionDonacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "donacion_id")
    private Donacion donacion;

    @ManyToOne
    @JoinColumn(name = "necesidad_id")
    private Necesidad necesidad;

    @Column(name = "score_seleccionado")
    private Double scoreSeleccionado;

    @Column(name = "fecha_confirmacion")
    private LocalDate fechaConfirmacion;

    protected AsignacionDonacion() {}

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

    public Long getId() { return id; }
}
