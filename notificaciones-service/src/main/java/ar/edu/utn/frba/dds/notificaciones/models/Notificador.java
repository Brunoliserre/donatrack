package ar.edu.utn.frba.dds.notificaciones.models;

public class Notificador {

    public void enviar(Notificacion notificacion) {
        notificacion.getMedio().enviar(notificacion.getDestinatario(), notificacion.getMensaje());
        notificacion.marcarCompletada();
    }
}
