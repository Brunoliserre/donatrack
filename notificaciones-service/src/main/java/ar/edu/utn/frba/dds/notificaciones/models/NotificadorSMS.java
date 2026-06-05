package ar.edu.utn.frba.dds.notificaciones.models;

public class NotificadorSMS implements MedioNotificacion {

    @Override
    public void enviar(String destinatario, String mensaje) {
        System.out.println("[SMS] Para: " + destinatario + " | Mensaje: " + mensaje);
    }
}
