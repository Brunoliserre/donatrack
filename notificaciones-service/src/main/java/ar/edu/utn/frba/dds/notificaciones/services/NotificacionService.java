package ar.edu.utn.frba.dds.notificaciones.services;

import ar.edu.utn.frba.dds.notificaciones.dto.NotificacionRequestDTO;
import ar.edu.utn.frba.dds.notificaciones.models.*;
import ar.edu.utn.frba.dds.notificaciones.repositories.NotificacionRepository;
import org.springframework.stereotype.Service;

@Service
public class NotificacionService {

    private final Notificador notificador;
    private final NotificadorEmail notificadorEmail;
    private final NotificadorSMS notificadorSMS;
    private final NotificadorWhatsApp notificadorWhatsApp;
    private final NotificacionRepository notificacionRepository;

    public NotificacionService(Notificador notificador,
                               NotificadorEmail notificadorEmail,
                               NotificadorSMS notificadorSMS,
                               NotificadorWhatsApp notificadorWhatsApp,
                               NotificacionRepository notificacionRepository) {
        this.notificador = notificador;
        this.notificadorEmail = notificadorEmail;
        this.notificadorSMS = notificadorSMS;
        this.notificadorWhatsApp = notificadorWhatsApp;
        this.notificacionRepository = notificacionRepository;
    }

    public void notificar(NotificacionRequestDTO dto) {
        MedioNotificacion medio = resolverMedio(dto.tipoMedio());
        Notificacion notificacion = new Notificacion(dto.destinatario(), dto.mensaje(), dto.tipo(), dto.tipoMedio());
        notificador.enviar(notificacion, medio);
        notificacionRepository.save(notificacion);
    }

    private MedioNotificacion resolverMedio(TipoMedio tipoMedio) {
        return switch (tipoMedio) {
            case EMAIL    -> notificadorEmail;
            case TELEFONO -> notificadorSMS;
            case WHATSAPP -> notificadorWhatsApp;
        };
    }
}
