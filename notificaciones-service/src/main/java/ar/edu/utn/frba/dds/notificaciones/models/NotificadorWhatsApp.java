package ar.edu.utn.frba.dds.notificaciones.models;

public class NotificadorWhatsApp implements MedioNotificacion {

    @Override
    public void enviar(String destinatario, String mensaje) {
        System.out.println("[WHATSAPP] Para: " + destinatario + " | Mensaje: " + mensaje);
    }
}
