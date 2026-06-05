package ar.edu.utn.frba.dds.notificaciones.models;

public class NotificadorEmail implements MedioNotificacion {

    @Override
    public void enviar(String destinatario, String mensaje) {
        System.out.println("[EMAIL] Para: " + destinatario + " | Mensaje: " + mensaje);
    }
}
