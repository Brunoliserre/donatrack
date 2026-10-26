package ar.edu.utn.frba.dds.notificaciones.services;

import ar.edu.utn.frba.dds.notificaciones.dto.NotificacionBellDTO;
import ar.edu.utn.frba.dds.notificaciones.dto.NotificacionRequestDTO;
import ar.edu.utn.frba.dds.notificaciones.models.*;
import ar.edu.utn.frba.dds.notificaciones.repositories.NotificacionRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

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
        notificacion.paraUsuario(dto.usuarioId());
        try {
            notificador.enviar(notificacion, medio);
        } catch (RuntimeException e) {
            log.warn("No se pudo enviar la notificacion por {}: {}", dto.tipoMedio(), e.getMessage());
        }
        notificacionRepository.save(notificacion);
    }

    public List<NotificacionBellDTO> listarDeUsuario(String usuarioId) {
        return notificacionRepository.findTop30ByUsuarioIdOrderByIdDesc(usuarioId).stream()
                .map(NotificacionBellDTO::desde)
                .toList();
    }

    public void marcarLeidas(String usuarioId) {
        List<Notificacion> sinLeer = notificacionRepository.findByUsuarioIdAndLeidaFalse(usuarioId);
        sinLeer.forEach(Notificacion::marcarLeida);
        notificacionRepository.saveAll(sinLeer);
    }

    private MedioNotificacion resolverMedio(TipoMedio tipoMedio) {
        return switch (tipoMedio) {
            case EMAIL    -> notificadorEmail;
            case TELEFONO -> notificadorSMS;
            case WHATSAPP -> notificadorWhatsApp;
        };
    }
}
