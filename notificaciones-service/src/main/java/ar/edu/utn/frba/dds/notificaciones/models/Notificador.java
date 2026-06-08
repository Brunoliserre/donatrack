package ar.edu.utn.frba.dds.notificaciones.models;

import org.springframework.stereotype.Component;

@Component
public class Notificador {

    public void enviar(Notificacion notificacion, MedioNotificacion medio) {
        medio.enviar(notificacion.getDestinatario(), notificacion.getMensaje());
        notificacion.marcarCompletada();
    }
}
