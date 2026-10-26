package ar.edu.utn.frba.dds.notificaciones.dto;

import ar.edu.utn.frba.dds.notificaciones.models.TipoEvento;
import ar.edu.utn.frba.dds.notificaciones.models.TipoMedio;

public record NotificacionRequestDTO(
        TipoEvento tipo,
        String destinatario,
        TipoMedio tipoMedio,
        String mensaje,
        String usuarioId
) {
    public NotificacionRequestDTO(TipoEvento tipo, String destinatario, TipoMedio tipoMedio, String mensaje) {
        this(tipo, destinatario, tipoMedio, mensaje, null);
    }
}
