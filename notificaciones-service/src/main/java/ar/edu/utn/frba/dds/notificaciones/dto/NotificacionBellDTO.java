package ar.edu.utn.frba.dds.notificaciones.dto;

import ar.edu.utn.frba.dds.notificaciones.models.Notificacion;
import java.time.LocalDate;

public record NotificacionBellDTO(Long id, String tipo, String mensaje, boolean leida, LocalDate fecha) {

    public static NotificacionBellDTO desde(Notificacion n) {
        return new NotificacionBellDTO(n.getId(), n.getTipoEvento().name(), n.getMensaje(), n.isLeida(), n.getFechaCreacion());
    }
}
