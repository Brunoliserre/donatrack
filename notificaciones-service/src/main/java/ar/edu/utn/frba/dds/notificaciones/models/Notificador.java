package ar.edu.utn.frba.dds.notificaciones.models;

import org.springframework.stereotype.Component;

@Component
public class Notificador {

    public void enviar(Notificacion notificacion, MedioNotificacion medio) {
        String asunto = notificacion.getTipoEvento() == null ? "DonaTrack - Notificación" : notificacion.getTipoEvento().asunto();
        medio.enviar(notificacion.getDestinatario(), asunto, notificacion.getMensaje());
        notificacion.marcarCompletada();
    }
}
