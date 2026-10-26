package ar.edu.utn.frba.dds.notificaciones.models;

public interface MedioNotificacion {
    void enviar(String destinatario, String mensaje);

    /** Con asunto: solo lo usa el correo; los demás medios lo ignoran. */
    default void enviar(String destinatario, String asunto, String mensaje) {
        enviar(destinatario, mensaje);
    }
}
