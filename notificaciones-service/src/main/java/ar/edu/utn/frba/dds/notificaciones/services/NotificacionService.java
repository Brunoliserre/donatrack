package ar.edu.utn.frba.dds.notificaciones.services;

import ar.edu.utn.frba.dds.notificaciones.dto.NotificacionRequestDTO;
import ar.edu.utn.frba.dds.notificaciones.models.*;
import org.springframework.stereotype.Service;

@Service
public class NotificacionService {

    private final Notificador notificador;
    private final NotificadorEmail notificadorEmail;
    private final NotificadorSMS notificadorSMS;
    private final NotificadorWhatsApp notificadorWhatsApp;

    public NotificacionService(Notificador notificador,
                               NotificadorEmail notificadorEmail,
                               NotificadorSMS notificadorSMS,
                               NotificadorWhatsApp notificadorWhatsApp) {
        this.notificador = notificador;
        this.notificadorEmail = notificadorEmail;
        this.notificadorSMS = notificadorSMS;
        this.notificadorWhatsApp = notificadorWhatsApp;
    }

    public void notificar(NotificacionRequestDTO dto) {
        MedioNotificacion medio = resolverMedio(dto.tipoMedio());
        Notificacion notificacion = new Notificacion(dto.destinatario(), dto.mensaje(), dto.tipo(), dto.tipoMedio());
        notificador.enviar(notificacion, medio);
    }

    private MedioNotificacion resolverMedio(TipoMedio tipoMedio) {
        return switch (tipoMedio) {
            case EMAIL    -> notificadorEmail;
            case TELEFONO -> notificadorSMS;
            case WHATSAPP -> notificadorWhatsApp;
        };
    }
}
