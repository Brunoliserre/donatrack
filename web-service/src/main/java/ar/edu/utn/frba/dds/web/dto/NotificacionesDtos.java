package ar.edu.utn.frba.dds.web.dto;

public final class NotificacionesDtos {
    private NotificacionesDtos() { }

    public record Notificacion(Long id, String tipo, String mensaje, boolean leida, String fecha) { }
}
