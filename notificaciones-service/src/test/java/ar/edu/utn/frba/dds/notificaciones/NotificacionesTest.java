package ar.edu.utn.frba.dds.notificaciones;

import ar.edu.utn.frba.dds.notificaciones.models.EstadoNotificacion;
import ar.edu.utn.frba.dds.notificaciones.models.Notificacion;
import ar.edu.utn.frba.dds.notificaciones.models.Notificador;
import ar.edu.utn.frba.dds.notificaciones.models.NotificadorEmail;
import ar.edu.utn.frba.dds.notificaciones.models.NotificadorSMS;
import ar.edu.utn.frba.dds.notificaciones.models.NotificadorWhatsApp;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class NotificacionesTest {

    private final Notificador notificador = new Notificador();

    @Test
    void enviarPorEmailMarcaNotificacionComoCompletada() {
        Notificacion notificacion = new Notificacion("ana@mail.com", "Tu donacion fue asignada", new NotificadorEmail());

        assertEquals(EstadoNotificacion.PENDIENTE, notificacion.getEstado());
        notificador.enviar(notificacion);
        assertEquals(EstadoNotificacion.COMPLETADA, notificacion.getEstado());
        assertNotNull(notificacion.getFechaEnvio());
    }

    @Test
    void enviarPorSMSMarcaNotificacionComoCompletada() {
        Notificacion notificacion = new Notificacion("+54 11 5555-5555", "Tu donacion fue asignada", new NotificadorSMS());

        notificador.enviar(notificacion);
        assertEquals(EstadoNotificacion.COMPLETADA, notificacion.getEstado());
        assertNotNull(notificacion.getFechaEnvio());
    }

    @Test
    void enviarPorWhatsAppMarcaNotificacionComoCompletada() {
        Notificacion notificacion = new Notificacion("+54 11 5555-5555", "Tu donacion fue asignada", new NotificadorWhatsApp());

        notificador.enviar(notificacion);
        assertEquals(EstadoNotificacion.COMPLETADA, notificacion.getEstado());
        assertNotNull(notificacion.getFechaEnvio());
    }

    @Test
    void notificacionIniciaEnEstadoPendiente() {
        Notificacion notificacion = new Notificacion("ana@mail.com", "Mensaje", new NotificadorEmail());

        assertEquals(EstadoNotificacion.PENDIENTE, notificacion.getEstado());
        assertNull(notificacion.getFechaEnvio());
        assertNotNull(notificacion.getFechaCreacion());
    }
}
