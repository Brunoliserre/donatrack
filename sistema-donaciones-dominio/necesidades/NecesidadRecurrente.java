package necesidades;

import categorias.Subcategoria;

import java.time.LocalDate;
import java.util.List;
import donaciones.Donacion;
import entidades.EntidadBeneficiaria;

public class NecesidadRecurrente extends Necesidad {
    private int duracionDiasPeriodo;
    private LocalDate fechaInicioPeriodo;

    public NecesidadRecurrente(Subcategoria subcategoria, String descripcion, int duracionDiasPeriodo, LocalDate fechaInicioPeriodo, int cantidadRequerida, EntidadBeneficiaria entidadBeneficiaria) {
        super(subcategoria, descripcion, cantidadRequerida, entidadBeneficiaria);
        this.duracionDiasPeriodo = duracionDiasPeriodo;
        this.fechaInicioPeriodo = fechaInicioPeriodo;
    }

    @Override
    public boolean estaSatisfecha() {
        return getCantidadDentroDelPeriodo() >= getCantidadRequerida();
    }

    private int getCantidadDentroDelPeriodo() {
        LocalDate fechaFin = getFechaFinPeriodo();
        return getAsignaciones().stream()
                .filter(a -> estaDentroDelPeriodo(a.getFechaConfirmacion(), fechaFin))
                .mapToInt(a -> a.getDonacion().getCantidad())
                .sum();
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
}
