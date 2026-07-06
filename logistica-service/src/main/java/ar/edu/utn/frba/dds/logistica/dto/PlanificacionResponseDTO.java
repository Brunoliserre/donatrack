package ar.edu.utn.frba.dds.logistica.dto;

import java.util.List;

public class PlanificacionResponseDTO {

    private String mensaje;
    private List<String> requestIds;

    public PlanificacionResponseDTO(String mensaje, List<String> requestIds) {
        this.mensaje = mensaje;
        this.requestIds = requestIds;
    }

    public String getMensaje() {
        return mensaje;
    }

    public List<String> getRequestIds() {
        return requestIds;
    }
}
