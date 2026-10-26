package ar.edu.utn.frba.dds.logistica.models.entities.planificacion;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Una solicitud de planificación enviada al proveedor externo. Su id es el
 * requestId de la solicitud, que es lo que el webhook devuelve para correlacionar.
 */
@Document(collection = "planificaciones")
public class PlanificacionRutas {

    @Id
    private String id;
    private LocalDate fechaOperativa;
    private EstadoPlanificacion estado;
    private java.time.LocalDateTime fechaHoraSolicitud;

    // Donaciones enviadas en la solicitud, para poder replanificar las que
    // el proveedor devuelva como no asignadas
    private List<DonacionLogisticaDTO> donacionesSolicitadas = new ArrayList<>();

    private List<String> rutasGeneradasIds = new ArrayList<>();
    private List<String> donacionesSinAsignarIds = new ArrayList<>();
    private List<String> camionesHabilitadosIds = new ArrayList<>();
    private String siguienteRequestId;

    protected PlanificacionRutas() {
    }

    public PlanificacionRutas(String requestId, LocalDate fechaOperativa,
                              List<DonacionLogisticaDTO> donacionesSolicitadas) {
        this.id = requestId;
        this.fechaOperativa = fechaOperativa;
        this.donacionesSolicitadas = new ArrayList<>(donacionesSolicitadas);
        this.estado = EstadoPlanificacion.SOLICITADA;
        this.fechaHoraSolicitud = java.time.LocalDateTime.now();
    }

    public boolean estaPendienteDeResultado() {
        return estado == EstadoPlanificacion.SOLICITADA;
    }

    /**
     * Pedida hace menos de {@code espera} y todavía sin respuesta. Si el planificador no contestó en ese tiempo se da
     * por perdida, para que sus donaciones puedan volver a pedirse (si no, quedarían fuera de toda ruta para siempre).
     */
    public boolean esperaResultado(java.time.Duration espera) {
        return estaPendienteDeResultado() && fechaHoraSolicitud != null
                && fechaHoraSolicitud.isAfter(java.time.LocalDateTime.now().minus(espera));
    }

    public void marcarFallida() {
        this.estado = EstadoPlanificacion.FALLIDA;
    }

    public void marcarPendiente() {
        this.estado = EstadoPlanificacion.PENDIENTE;
    }

    public void marcarSolicitada() {
        this.estado = EstadoPlanificacion.SOLICITADA;
        this.fechaHoraSolicitud = java.time.LocalDateTime.now();
    }

    public void registrarResultado(List<String> rutaIds, List<String> sinAsignarIds) {
        this.rutasGeneradasIds = rutaIds;
        this.donacionesSinAsignarIds = sinAsignarIds;
        this.estado = sinAsignarIds.isEmpty()
            ? EstadoPlanificacion.COMPLETADA
            : EstadoPlanificacion.PARCIAL;
    }

    public boolean requiereReplanificacion() {
        return !donacionesSinAsignarIds.isEmpty();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public LocalDate getFechaOperativa() { return fechaOperativa; }
    public void setFechaOperativa(LocalDate fechaOperativa) { this.fechaOperativa = fechaOperativa; }

    public EstadoPlanificacion getEstado() { return estado; }

    public List<String> getRutasGeneradasIds() { return rutasGeneradasIds; }

    public List<String> getDonacionesSinAsignarIds() { return donacionesSinAsignarIds; }

    public List<DonacionLogisticaDTO> getDonacionesSolicitadas() { return donacionesSolicitadas; }

    public List<String> getCamionesHabilitadosIds() { return camionesHabilitadosIds; }
    public void setCamionesHabilitadosIds(List<String> camionesHabilitadosIds) {
        this.camionesHabilitadosIds = new ArrayList<>(camionesHabilitadosIds);
    }

    public String getSiguienteRequestId() { return siguienteRequestId; }
    public void setSiguienteRequestId(String siguienteRequestId) { this.siguienteRequestId = siguienteRequestId; }
}
