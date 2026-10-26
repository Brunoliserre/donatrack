package ar.edu.utn.frba.dds.notificaciones;

import ar.edu.utn.frba.dds.notificaciones.models.EstadoNotificacion;
import ar.edu.utn.frba.dds.notificaciones.models.MedioNotificacion;
import ar.edu.utn.frba.dds.notificaciones.models.Notificacion;
import ar.edu.utn.frba.dds.notificaciones.models.Notificador;
import ar.edu.utn.frba.dds.notificaciones.models.TipoEvento;
import ar.edu.utn.frba.dds.notificaciones.models.TipoMedio;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Notificador es la clase que efectivamente delega el envio al medio elegido
 * (email/SMS/WhatsApp) y marca la notificacion como completada. Se prueba con
 * un medio mockeado para no depender de Twilio/Mailtrap reales.
 */
class NotificadorTest {

    @Test
    @DisplayName("enviar delega al medio con el destinatario y mensaje correctos, y marca la notificacion como completada")
    void enviarDelegaAlMedioYMarcaCompletada() {
        MedioNotificacion medioMock = mock(MedioNotificacion.class);
        Notificacion notificacion = new Notificacion("ana@mail.com", "Tu donacion fue asignada",
                TipoEvento.DONACION_ASIGNADA_DONANTE, TipoMedio.EMAIL);

        new Notificador().enviar(notificacion, medioMock);

        verify(medioMock).enviar("ana@mail.com", "DonaTrack - Notificación", "Tu donacion fue asignada");
        assertEquals(EstadoNotificacion.COMPLETADA, notificacion.getEstado());
        assertNotNull(notificacion.getFechaEnvio(), "deberia registrar la fecha de envio al completarse");
    }

    @Test
    @DisplayName("los correos de la cuenta llevan su propio asunto")
    void losCorreosDeLaCuentaLlevanSuAsunto() {
        MedioNotificacion medioMock = mock(MedioNotificacion.class);
        Notificacion notificacion = new Notificacion("ana@mail.com", "Elegí una contraseña nueva",
                TipoEvento.RECUPERAR_CONTRASENA, TipoMedio.EMAIL);

        new Notificador().enviar(notificacion, medioMock);

        verify(medioMock).enviar("ana@mail.com", "Restablecé tu contraseña de DonaTrack", "Elegí una contraseña nueva");
    }
}
