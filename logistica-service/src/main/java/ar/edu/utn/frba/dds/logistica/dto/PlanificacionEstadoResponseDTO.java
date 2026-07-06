package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.EstadoPlanificacion;

public class PlanificacionEstadoResponseDTO {

    private String requestId;
    private EstadoPlanificacion estado;

    public PlanificacionEstadoResponseDTO(String requestId, EstadoPlanificacion estado) {
        this.requestId = requestId;
        this.estado = estado;
    }

    public String getRequestId() {
        return requestId;
    }

    public EstadoPlanificacion getEstado() {
        return estado;
    }
}
