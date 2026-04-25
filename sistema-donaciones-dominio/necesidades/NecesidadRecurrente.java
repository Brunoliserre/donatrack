package necesidades;

import categorias.Subcategoria;

import java.time.LocalDate;
import java.util.List;
import donaciones.Donacion;

public class NecesidadRecurrente extends Necesidad {
    private int duracionDiasPeriodo;
    private LocalDate fechaInicioPeriodo;

    public NecesidadRecurrente(Subcategoria subcategoria, String descripcion, LocalDate duracionDiasPeriodo, LocalDate fechaInicioPeriodo, int cantidadRequerida) {
        super(subcategoria, descripcion, cantidadRequerida);
    }

    @Override
    public boolean estaSatisfecha(int cantidadRequerida,List<Donacion> donacionesRecibidas) {
        return getCantidadDentroDelPeriodo(donacionesRecibidas) >= cantidadRequerida;
    }

    private int getCantidadDentroDelPeriodo(List<Donacion> donacionesRecibidas) {
        return donacionesDentroDelPeriodo(donacionesRecibidas).stream().mapToInt(asignacion -> asignacion.getCantidad()).sum();
    }

    private List<Donacion> donacionesDentroDelPeriodo(List<Donacion> donacionesRecibidas) {
        LocalDate fechaFinPeriodo = getFechaFinPeriodo();

        return donacionesRecibidas.stream()
            .filter(asignacion -> estaDentroDelPeriodo(asignacion.getFechaDeAsignacion(), fechaFinPeriodo))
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
