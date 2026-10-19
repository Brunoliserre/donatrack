package ar.edu.utn.frba.dds.incentivos_service;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.GeneradorImagenSimple;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.PublicadorSimple;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.Mision;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionCompletitud;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionHabilDonador;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionRacha;
import ar.edu.utn.frba.dds.incentivos_service.repositories.MisionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba, contra MySQL real, dos de los mapeos mas delicados de incentivos-service:
 * la herencia SINGLE_TABLE de Mision (con cascade hacia Insignia), y que el patron
 * Strategy de Insignia (GeneradorImagen/Publicador) se reconstruya via @PostLoad
 * despues de un roundtrip real a la base.
 */
@SpringBootTest
@Transactional
@DisplayName("Herencia SINGLE_TABLE de Mision y Strategy de Insignia contra MySQL real")
class MisionHerenciaIntegrationTest {

    @Autowired
    private MisionRepository misionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("una MisionRacha con su Insignia asociada se guarda en cascada y se relee con su subtipo y estrategias reconstruidas")
    void misionConInsigniaSeGuardaYSeReleeCorrectamente() {
        Insignia insignia = new Insignia("Constancia", "3 meses seguidos", "img.png",
                new GeneradorImagenSimple(), new PublicadorSimple());
        Mision racha = new MisionRacha("Racha sostenida", 3, 1, CategoriaDonante.TRANSFORMADOR, insignia, null);

        Mision guardada = misionRepository.save(racha);

        entityManager.flush();
        entityManager.clear();

        Mision releida = misionRepository.findById(guardada.getId()).orElseThrow();

        assertInstanceOf(MisionRacha.class, releida, "deberia reconstruirse como MisionRacha, no como Mision generica");
        assertNotNull(releida.getInsigniaAsociada().getId(), "la insignia deberia haberse guardado en cascada");
        assertEquals("Constancia", releida.getInsigniaAsociada().getNombre());

        // GeneradorImagen/Publicador son @Transient: si esto no tira excepcion, @PostLoad
        // reconstruyo la estrategia correctamente a partir de una fila recien leida.
        assertDoesNotThrow(() -> releida.getInsigniaAsociada().publicar("ana"));
    }

    @Test
    @DisplayName("la cadena de misiones (siguiente_mision_id) se persiste y se navega correctamente entre subtipos distintos")
    void cadenaDeMisionesSePersisteYSeNavega() {
        Mision segunda = new MisionCompletitud("Diversidad", 3, 2, CategoriaDonante.SOSTENEDOR, null, null);
        Mision primera = new MisionHabilDonador("Generosa", 5, 1, CategoriaDonante.COLABORADOR, null, segunda);

        Mision guardada = misionRepository.save(primera);

        entityManager.flush();
        entityManager.clear();

        Mision releida = misionRepository.findById(guardada.getId()).orElseThrow();

        assertInstanceOf(MisionHabilDonador.class, releida);
        assertNotNull(releida.getSiguiente(), "siguiente_mision_id deberia haberse guardado en cascada");
        assertInstanceOf(MisionCompletitud.class, releida.getSiguiente(), "el subtipo de la mision siguiente tambien debe reconstruirse bien");
        assertEquals("Diversidad", releida.getSiguiente().getNombre());
    }
}
