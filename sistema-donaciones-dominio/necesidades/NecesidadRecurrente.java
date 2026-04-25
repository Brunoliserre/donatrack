package necesidades;

import java.time.LocalDate;
import java.util.List;

public class Recurrente implements TipoNecesidad {
    private Integer duracionDiasPeriodo;
    private LocalDate fechaInicioPeriodo;

    public Recurrente(Integer duracionDiasPeriodo, LocalDate fechaInicioPeriodo) {
        this.duracionDiasPeriodo = duracionDiasPeriodo;
        this.fechaInicioPeriodo = fechaInicioPeriodo;
    }

    @Override
    public boolean estaSatisfecha(Integer cantidadRequerida,List<Asignacion> donacionesRecibidas) {
        return getCantidadDentroDelPeriodo(donacionesRecibidas) >= cantidadRequerida;
    }

    private Integer getCantidadDentroDelPeriodo(List<Asignacion> donacionesRecibidas) {
        return donacionesDentroDelPeriodo(donacionesRecibidas).stream().mapToInt(asignacion -> asignacion.getCantidad()).sum();
    }

    private List<Asignacion> donacionesDentroDelPeriodo(List<Asignacion> donacionesRecibidas) {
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

    public Integer getDuracionDiasPeriodo() {
        return this.duracionDiasPeriodo;
    }

    public LocalDate getFechaInicioPeriodo() {
        return this.fechaInicioPeriodo;
    }
}
