package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;

public record CamionResponseDTO(
        String id,
        String patente,
        Double capacidadVolumen,
        Double altura,
        Double capacidadCarga
) {
    public static CamionResponseDTO desde(Camion camion) {
        return new CamionResponseDTO(
                camion.getId(),
                camion.getPatente(),
                camion.getCapacidadVolumen(),
                camion.getAltura(),
                camion.getCapacidadCarga()
        );
    }
}
