package ar.edu.utn.frba.dds.notificaciones;

import ar.edu.utn.frba.dds.notificaciones.models.EstadoNotificacion;
import ar.edu.utn.frba.dds.notificaciones.models.Notificacion;
import ar.edu.utn.frba.dds.notificaciones.models.TipoEvento;
import ar.edu.utn.frba.dds.notificaciones.models.TipoMedio;
import ar.edu.utn.frba.dds.notificaciones.repositories.NotificacionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba, contra MySQL real, que Notificacion se persista de verdad. Antes de
 * esta entrega el servicio era 100% fire-and-forget (nunca se guardaba nada);
 * este test confirma que ahora sí queda un registro real en la base.
 */
@SpringBootTest
@Transactional
@DisplayName("Persistencia de Notificacion contra MySQL real")
class NotificacionRepositoryIntegrationTest {

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("una notificacion nueva se guarda como PENDIENTE y se relee con todos sus datos")
    void guardaYReleeUnaNotificacionPendiente() {
        Notificacion notificacion = new Notificacion("ana@mail.com", "Tu donacion fue asignada",
                TipoEvento.DONACION_ASIGNADA_DONANTE, TipoMedio.EMAIL);

        Notificacion guardada = notificacionRepository.save(notificacion);
        assertNotNull(guardada.getId(), "Hibernate deberia haber asignado un id autoincremental real");

        entityManager.flush();
        entityManager.clear();

        Notificacion releida = notificacionRepository.findById(guardada.getId()).orElseThrow();
        assertEquals("ana@mail.com", releida.getDestinatario());
        assertEquals("Tu donacion fue asignada", releida.getMensaje());
        assertEquals(TipoEvento.DONACION_ASIGNADA_DONANTE, releida.getTipoEvento());
        assertEquals(TipoMedio.EMAIL, releida.getTipoMedio());
        assertEquals(EstadoNotificacion.PENDIENTE, releida.getEstado());
        assertNull(releida.getFechaEnvio(), "todavia no deberia tener fecha de envio");
    }

    @Test
    @DisplayName("marcarCompletada persiste el cambio de estado a COMPLETADA junto con la fecha de envio")
    void marcarCompletadaPersisteElCambioDeEstado() {
        Notificacion notificacion = new Notificacion("+54 11 5555-5555", "Cumpliste una mision",
                TipoEvento.MISION_CUMPLIDA, TipoMedio.WHATSAPP);
        notificacion.marcarCompletada();

        Notificacion guardada = notificacionRepository.save(notificacion);

        entityManager.flush();
        entityManager.clear();

        Notificacion releida = notificacionRepository.findById(guardada.getId()).orElseThrow();
        assertEquals(EstadoNotificacion.COMPLETADA, releida.getEstado());
        assertNotNull(releida.getFechaEnvio());
    }
}
