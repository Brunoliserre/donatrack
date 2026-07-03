package ar.edu.utn.frba.dds.logistica.models.entities.planificacion;

import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.donaciones.Donacion;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PlanificacionRutas {

    private LocalDate fechaOperativa;
    private EstadoPlanificacion estado;

    private List<Donacion> donacionesAPlanificar = new ArrayList<>();
    private List<Camion> camionesDisponibles = new ArrayList<>();
    private List<LotePlanificacion> lotes = new ArrayList<>();
    private List<RutaReparto> rutasGeneradas = new ArrayList<>();
    private List<Donacion> donacionesSinAsignar = new ArrayList<>();

    public List<LotePlanificacion> generarLotes() {
        // TODO implementar
        return lotes;
    }

    public void registrarResultado(List<RutaReparto> rutas,
                                   List<Donacion> donacionesSinAsignar) {
        this.rutasGeneradas = rutas;
        this.donacionesSinAsignar = donacionesSinAsignar;

        if (donacionesSinAsignar.isEmpty()) {
            estado = EstadoPlanificacion.COMPLETADA;
        } else {
            estado = EstadoPlanificacion.PARCIAL;
        }
    }

    public boolean requiereReplanificacion() {
        return !donacionesSinAsignar.isEmpty();
    }
}
