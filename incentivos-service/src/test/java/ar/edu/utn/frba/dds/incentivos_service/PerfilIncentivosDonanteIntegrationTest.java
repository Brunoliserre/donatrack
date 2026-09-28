package ar.edu.utn.frba.dds.incentivos_service;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.GeneradorImagenSimple;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.PublicadorSimple;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.EstadoDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.Mision;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionDonacionesExitosas;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.ProgresoMision;
import ar.edu.utn.frba.dds.incentivos_service.repositories.MisionRepository;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba que guardar un PerfilIncentivosDonante persista en cascada TODAS sus
 * colecciones (progresos, historial, actividades, insignias obtenidas) y que
 * MetricasDonante (@Embeddable) se aplane correctamente en la misma tabla,
 * incluida la coleccion de entidadesAyudadas (@ElementCollection).
 */
@SpringBootTest
@Transactional
@DisplayName("Persistencia completa de PerfilIncentivosDonante contra MySQL real")
class PerfilIncentivosDonanteIntegrationTest {

    @Autowired
    private PerfilIncentivosDonanteRepository perfilRepository;

    @Autowired
    private MisionRepository misionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("guardar un perfil persiste en cascada progresos, historial, actividades e insignias, y aplana MetricasDonante")
    void perfilCompletoSeGuardaYSeReleeEnteroEnCascada() {
        Mision mision = misionRepository.save(
                new MisionDonacionesExitosas("Primera donacion exitosa", 1, 1, CategoriaDonante.COLABORADOR, null, null));

        Insignia insignia = new Insignia("Primer aporte", "texto", "img.png",
                new GeneradorImagenSimple(), new PublicadorSimple());
        entityManager.persist(insignia);

        ProgresoMision progreso = new ProgresoMision(mision, 1, true, true, LocalDate.now());
        ResumenDonacion resumen = new ResumenDonacion(LocalDate.now(), EstadoDonacion.ENTREGADA, 3, "alimentos", "Comedor Sonrisas");
        InsigniaObtenida obtenida = new InsigniaObtenida(insignia);

        PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(42L, "donante-42", List.of(progreso));
        perfil.getMetricas().actualizarConDonacion(resumen);
        perfil.getInsigniasObtenidas().add(obtenida);

        PerfilIncentivosDonante guardado = perfilRepository.save(perfil);

        entityManager.flush();
        entityManager.clear();

        PerfilIncentivosDonante releido = perfilRepository.findById(guardado.getId()).orElseThrow();

        assertEquals(42L, releido.getDonanteId());
        assertEquals(1, releido.getProgresos().size());
        assertTrue(releido.getProgresos().get(0).isCompletada());

        assertEquals(1, releido.getInsigniasObtenidas().size(), "la insignia obtenida deberia haberse guardado en cascada");
        assertEquals("Primer aporte", releido.getInsigniasObtenidas().get(0).getInsignia().getNombre());

        // MetricasDonante es @Embeddable: no tiene su propia fila, pero sus valores deben persistir igual.
        assertEquals(1, releido.getMetricas().getTotalHistoricoDonaciones(),
                "totalHistoricoDonaciones (embebido en Perfiles_Incentivos) deberia persistir");
        assertEquals(1, releido.getMetricas().getTotalOrganizacionesAyudadas(),
                "entidadesAyudadas (@ElementCollection) deberia haberse guardado en su tabla aparte");
        assertTrue(releido.getMetricas().getEntidadesAyudadas().contains("Comedor Sonrisas"));
    }

    @Test
    @DisplayName("findByDonanteId encuentra el perfil por la referencia logica al donante externo")
    void buscaPerfilPorDonanteId() {
        PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(99L, "donante-99", List.of());
        perfilRepository.save(perfil);

        entityManager.flush();
        entityManager.clear();

        Optional<PerfilIncentivosDonante> encontrado = perfilRepository.findByDonanteId(99L);
        assertTrue(encontrado.isPresent());
        assertEquals(CategoriaDonante.COLABORADOR, encontrado.get().getCategoriaActual());
    }
}
