package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;

import java.time.LocalDate;

/** {@code insigniaId} es el id de la insignia del catálogo: es el que se usa para mostrarla u ocultarla. */
public record InsigniaObtenidaResponse(
        Long insigniaId,
        String nombre,
        String textoDescriptivo,
        LocalDate fechaObtencion,
        boolean visibleEnPerfil
) {
    public static InsigniaObtenidaResponse desde(InsigniaObtenida obtenida) {
        return new InsigniaObtenidaResponse(
                obtenida.getInsignia().getId(),
                obtenida.getInsignia().getNombre(),
                obtenida.getInsignia().getTextoDescriptivo(),
                obtenida.getFechaObtencion(),
                obtenida.isVisibleEnPerfil()
        );
    }
}
