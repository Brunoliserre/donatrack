package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;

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
        return getCantidadDentroDelPeriodo() >= getCantidadRequerida();
    }

    private int getCantidadDentroDelPeriodo() {
        LocalDate fechaFin = getFechaFinPeriodo();
        return getAsignaciones().stream()
                .filter(a -> estaDentroDelPeriodo(a.getFechaConfirmacion(), fechaFin))
                .mapToInt(a -> a.getDonacion().getCantidad())
                .sum();
    }

    private boolean estaDentroDelPeriodo(LocalDate fecha, LocalDate fechaFin) {
        return !fecha.isBefore(this.fechaInicioPeriodo) && !fecha.isAfter(fechaFin);
    }

    private LocalDate getFechaFinPeriodo() {
        return this.fechaInicioPeriodo.plusDays(this.duracionDiasPeriodo);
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
