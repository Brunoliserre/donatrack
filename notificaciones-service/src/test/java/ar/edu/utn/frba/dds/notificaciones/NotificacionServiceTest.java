package ar.edu.utn.frba.dds.notificaciones;

import ar.edu.utn.frba.dds.notificaciones.dto.NotificacionRequestDTO;
import ar.edu.utn.frba.dds.notificaciones.models.*;
import ar.edu.utn.frba.dds.notificaciones.repositories.NotificacionRepository;
import ar.edu.utn.frba.dds.notificaciones.services.NotificacionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

/**
 * NotificacionService elige el medio correcto segun TipoMedio y persiste la
 * notificacion. Se mockean Notificador y los 3 NotificadorX para no pegarle
 * de verdad a Twilio/Mailtrap en un test automatizado.
 */
@ExtendWith(MockitoExtension.class)
class NotificacionServiceTest {

    @Mock
    Notificador notificador;
    @Mock
    NotificadorEmail notificadorEmail;
    @Mock
    NotificadorSMS notificadorSMS;
    @Mock
    NotificadorWhatsApp notificadorWhatsApp;
    @Mock
    NotificacionRepository notificacionRepository;

    private NotificacionService service() {
        return new NotificacionService(notificador, notificadorEmail, notificadorSMS, notificadorWhatsApp, notificacionRepository);
    }

    @Test
    @DisplayName("una notificacion por EMAIL usa el NotificadorEmail y persiste los datos del DTO")
    void notificarPorEmailUsaElNotificadorEmailYPersiste() {
        NotificacionRequestDTO dto = new NotificacionRequestDTO(
                TipoEvento.DONACION_ASIGNADA_DONANTE, "ana@mail.com", TipoMedio.EMAIL, "Tu donacion fue asignada");

        service().notificar(dto);

        verify(notificador).enviar(any(Notificacion.class), eq(notificadorEmail));

        ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(captor.capture());
        Notificacion guardada = captor.getValue();
        assertEquals("ana@mail.com", guardada.getDestinatario());
        assertEquals("Tu donacion fue asignada", guardada.getMensaje());
        assertEquals(TipoMedio.EMAIL, guardada.getTipoMedio());
        assertEquals(TipoEvento.DONACION_ASIGNADA_DONANTE, guardada.getTipoEvento());
    }

    @Test
    @DisplayName("una notificacion por TELEFONO usa el NotificadorSMS")
    void notificarPorTelefonoUsaElNotificadorSMS() {
        NotificacionRequestDTO dto = new NotificacionRequestDTO(
                TipoEvento.ENTREGA_EXITOSA, "+54 11 5555-5555", TipoMedio.TELEFONO, "Tu donacion fue entregada");

        service().notificar(dto);

        verify(notificador).enviar(any(Notificacion.class), eq(notificadorSMS));
    }

    @Test
    @DisplayName("una notificacion por WHATSAPP usa el NotificadorWhatsApp")
    void notificarPorWhatsappUsaElNotificadorWhatsApp() {
        NotificacionRequestDTO dto = new NotificacionRequestDTO(
                TipoEvento.MISION_CUMPLIDA, "+54 11 5555-5555", TipoMedio.WHATSAPP, "Cumpliste una mision");

        service().notificar(dto);

        verify(notificador).enviar(any(Notificacion.class), eq(notificadorWhatsApp));
    }
}
