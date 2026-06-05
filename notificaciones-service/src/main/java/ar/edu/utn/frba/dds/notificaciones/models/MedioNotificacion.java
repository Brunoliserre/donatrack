package ar.edu.utn.frba.dds.notificaciones.models;

public interface MedioNotificacion {
    void enviar(String destinatario, String mensaje);
}
