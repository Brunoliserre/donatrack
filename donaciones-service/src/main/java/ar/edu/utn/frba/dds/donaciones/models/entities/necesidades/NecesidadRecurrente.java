package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@DiscriminatorValue("RECURRENTE")
public class NecesidadRecurrente extends Necesidad {

    @Column(name = "duracion_dias_periodo")
    private int duracionDiasPeriodo;

    @Column(name = "fecha_inicio_periodo")
    private LocalDate fechaInicioPeriodo;

    public NecesidadRecurrente() {}

    public NecesidadRecurrente(Subcategoria subcategoria, String descripcion, int cantidadRequerida, int duracionDiasPeriodo, LocalDate fechaInicioPeriodo) {
        super(subcategoria, descripcion, cantidadRequerida);
        this.duracionDiasPeriodo = duracionDiasPeriodo;
        this.fechaInicioPeriodo = fechaInicioPeriodo;
    }

    @Override
    public boolean fueSatisfecha() {
        return cantidadRecibida() >= getCantidadRequerida();
    }

    @Override
    public int cantidadRecibida() {
        // Se calcula también al publicar la necesidad en la API: sin período cargado no hay nada que contar.
        LocalDate inicioVigente = inicioPeriodoVigente();
        if (inicioVigente == null) return 0;
        LocalDate fechaFin = finPeriodoVigente(inicioVigente);
        return getAsignaciones().stream()
                .filter(this::cuentaParaCobertura)
                .filter(a -> estaDentroDelPeriodo(a.getFechaConfirmacion(), inicioVigente, fechaFin))
                .mapToInt(a -> a.getDonacion().getCantidad())
                .sum();
    }

    /** Inicio del período vigente hoy: si fechaInicioPeriodo quedó en el pasado, avanza en múltiplos de duracionDiasPeriodo. */
    @JsonProperty("fechaInicioPeriodoVigente")
    public LocalDate inicioPeriodoVigente() {
        return inicioPeriodoVigente(LocalDate.now());
    }

    LocalDate inicioPeriodoVigente(LocalDate hoy) {
        if (this.fechaInicioPeriodo == null || this.duracionDiasPeriodo <= 0 || hoy == null
                || hoy.isBefore(this.fechaInicioPeriodo)) {
            return this.fechaInicioPeriodo;
        }
        long diasTranscurridos = ChronoUnit.DAYS.between(this.fechaInicioPeriodo, hoy);
        long periodos = diasTranscurridos / this.duracionDiasPeriodo;
        return this.fechaInicioPeriodo.plusDays(periodos * this.duracionDiasPeriodo);
    }

    private boolean estaDentroDelPeriodo(LocalDate fecha, LocalDate inicioVigente, LocalDate fechaFin) {
        return fecha != null && !fecha.isBefore(inicioVigente) && !fecha.isAfter(fechaFin);
    }

    private LocalDate finPeriodoVigente(LocalDate inicioVigente) {
        return inicioVigente.plusDays(this.duracionDiasPeriodo);
    }

    public void actualizarPeriodo(LocalDate nuevaFechaInicio) {
        this.fechaInicioPeriodo = nuevaFechaInicio;
    }

    public int getDuracionDiasPeriodo() {
        return this.duracionDiasPeriodo;
    }

    public LocalDate getFechaInicioPeriodo() {
        return this.fechaInicioPeriodo;
    }

    public void setDuracionDiasPeriodo(int duracionDiasPeriodo) { this.duracionDiasPeriodo = duracionDiasPeriodo; }
    public void setFechaInicioPeriodo(LocalDate fechaInicioPeriodo) { this.fechaInicioPeriodo = fechaInicioPeriodo; }
}
