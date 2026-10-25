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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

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

    @Test
    @DisplayName("la notificacion queda asociada al usuario para mostrarse en su campanita")
    void notificarGuardaElUsuarioDestinatario() {
        NotificacionRequestDTO dto = new NotificacionRequestDTO(
                TipoEvento.DONACION_ASIGNADA_DONANTE, "ana@mail.com", TipoMedio.EMAIL, "Tu donacion fue asignada", "DONANTE:7");

        service().notificar(dto);

        ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(captor.capture());
        assertEquals("DONANTE:7", captor.getValue().getUsuarioId());
        assertFalse(captor.getValue().isLeida());
    }

    @Test
    @DisplayName("si el proveedor falla igual se guarda la notificacion (queda pendiente y se ve en la campanita)")
    void notificarGuardaAunqueFalleElProveedor() {
        doThrow(new RuntimeException("proveedor caido")).when(notificador).enviar(any(Notificacion.class), any());
        NotificacionRequestDTO dto = new NotificacionRequestDTO(
                TipoEvento.ENTREGA_CONFIRMADA, "ana@mail.com", TipoMedio.EMAIL, "Entregada", "DONANTE:7");

        service().notificar(dto);

        ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(captor.capture());
        assertEquals(EstadoNotificacion.PENDIENTE, captor.getValue().getEstado());
    }

    @Test
    @DisplayName("marcarLeidas marca todas las pendientes de lectura del usuario")
    void marcarLeidasMarcaTodasLasDelUsuario() {
        Notificacion a = new Notificacion("x", "m1", TipoEvento.INICIO_RUTA, TipoMedio.EMAIL);
        Notificacion b = new Notificacion("x", "m2", TipoEvento.INICIO_RUTA, TipoMedio.EMAIL);
        when(notificacionRepository.findByUsuarioIdAndLeidaFalse("ENTIDAD:3")).thenReturn(List.of(a, b));

        service().marcarLeidas("ENTIDAD:3");

        assertTrue(a.isLeida());
        assertTrue(b.isLeida());
        verify(notificacionRepository).saveAll(List.of(a, b));
    }
}
