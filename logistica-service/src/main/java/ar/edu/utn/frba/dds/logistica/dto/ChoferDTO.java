package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.choferes.Chofer;

/** El chofer con la patente de su camión (null si no tiene uno asignado). */
public record ChoferDTO(Long id, String nombre, String email, String camionId, String patenteCamion) {
    public static ChoferDTO desde(Chofer chofer, String patente) {
        return new ChoferDTO(chofer.getId(), chofer.getNombre(), chofer.getEmail(), chofer.getCamionId(), patente);
    }
}
