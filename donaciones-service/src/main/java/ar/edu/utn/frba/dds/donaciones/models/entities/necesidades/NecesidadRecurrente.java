package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;

import java.time.LocalDate;
import java.util.List;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;

public class NecesidadRecurrente extends Necesidad {
    private int duracionDiasPeriodo;
    private LocalDate fechaInicioPeriodo;

    public NecesidadRecurrente(Subcategoria subcategoria, String descripcion, int cantidadRequerida, int duracionDiasPeriodo, LocalDate fechaInicioPeriodo) {
        super(subcategoria, descripcion, cantidadRequerida);
        this.duracionDiasPeriodo = duracionDiasPeriodo;
        this.fechaInicioPeriodo = fechaInicioPeriodo;
    }

    @Override
    public boolean estaSatisfecha() {
        return getCantidadDentroDelPeriodo() >= getCantidadRequerida();
    }

    private int getCantidadDentroDelPeriodo() {
        return getDonacionesDentroDelPeriodo().stream()
                .mapToInt(Donacion::getCantidad)
                .sum();
    }

    private List<Donacion> getDonacionesDentroDelPeriodo() {
        LocalDate fechaFinPeriodo = getFechaFinPeriodo();
        return getDonacionesRecibidas().stream()
                .filter(d -> estaDentroDelPeriodo(d.getFechaDeAsignacion(), fechaFinPeriodo))
                .toList();
    }


    private boolean estaDentroDelPeriodo(LocalDate fechaAsignacion, LocalDate fechaFinPeriodo) {
        return !fechaAsignacion.isBefore(this.fechaInicioPeriodo) && !fechaAsignacion.isAfter(fechaFinPeriodo);
    }

    private LocalDate getFechaFinPeriodo() {
        return this.fechaInicioPeriodo.plusDays(this.duracionDiasPeriodo);
    }


    public void actualizarPeriodo(LocalDate nuevaFechaInicio){
        this.fechaInicioPeriodo = nuevaFechaInicio;
    }

    public int getDuracionDiasPeriodo() {
        return this.duracionDiasPeriodo;
    }
    
    public LocalDate getFechaInicioPeriodo() {
        return this.fechaInicioPeriodo;
    }
}
