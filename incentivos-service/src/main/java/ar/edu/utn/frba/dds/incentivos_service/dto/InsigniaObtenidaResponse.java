package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;

import java.time.LocalDate;

public record InsigniaObtenidaResponse(
        String nombre,
        String textoDescriptivo,
        LocalDate fechaObtencion,
        boolean visibleEnPerfil
) {
    public static InsigniaObtenidaResponse desde(InsigniaObtenida obtenida) {
        return new InsigniaObtenidaResponse(
                obtenida.getInsignia().getNombre(),
                obtenida.getInsignia().getTextoDescriptivo(),
                obtenida.getFechaObtencion(),
                obtenida.isVisibleEnPerfil()
        );
    }
}
