package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "Actividades_Mensuales")
public class ActividadMensual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "actividad_mensual_id")
    private Long id;

    private LocalDate periodo;

    @Column(name = "cantidad_donaciones")
    private int cantidadDonaciones;

    @Column(name = "misiones_cumplidas")
    private int misionesCumplidas;

    protected ActividadMensual() {}

    public ActividadMensual(LocalDate periodo) {
        this.periodo = periodo;
        this.cantidadDonaciones = 0;
        this.misionesCumplidas = 0;
    }

    public void registrarDonacion() {
        this.cantidadDonaciones++;
    }

    public void registrarMisionCumplida() {
        this.misionesCumplidas++;
    }

    // Getters
    public LocalDate getPeriodo() { return periodo; }
    public int getCantidadDonaciones() { return cantidadDonaciones; }
    public int getMisionesCumplidas() { return misionesCumplidas; }
    public Long getId() { return id; }
}