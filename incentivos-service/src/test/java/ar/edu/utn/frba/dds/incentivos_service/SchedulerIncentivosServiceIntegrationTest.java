package ar.edu.utn.frba.dds.incentivos_service;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ActividadMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import ar.edu.utn.frba.dds.incentivos_service.repositories.RankingMensualDonantesRepository;
import ar.edu.utn.frba.dds.incentivos_service.services.SchedulerIncentivosService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba end-to-end el cron mensual (invocandolo directo, sin esperar al dia 1
 * del mes) contra MySQL real: que arme el ranking, lo persista, y que actualice
 * la posicion en el ranking de cada PerfilIncentivosDonante involucrado.
 */
@SpringBootTest
@Transactional
@DisplayName("SchedulerIncentivosService.cerrarRankingMensual contra MySQL real")
class SchedulerIncentivosServiceIntegrationTest {

    @Autowired
    private SchedulerIncentivosService scheduler;

    @Autowired
    private PerfilIncentivosDonanteRepository perfilRepository;

    @Autowired
    private RankingMensualDonantesRepository rankingRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("cierra el ranking del mes anterior, ordena por misiones cumplidas y actualiza la posicion en cada perfil")
    void cierraRankingYActualizaPosicionDeCadaDonante() {
        YearMonth mesAnterior = YearMonth.now().minusMonths(1);

        PerfilIncentivosDonante ana = new PerfilIncentivosDonante(1L, "ana", List.of());
        inyectarActividad(ana, mesAnterior, 5);
        perfilRepository.save(ana);

        PerfilIncentivosDonante beto = new PerfilIncentivosDonante(2L, "beto", List.of());
        inyectarActividad(beto, mesAnterior, 2);
        perfilRepository.save(beto);

        entityManager.flush();
        entityManager.clear();

        scheduler.cerrarRankingMensual();

        entityManager.flush();
        entityManager.clear();

        List<RankingMensualDonantes> rankings = rankingRepository.findAll();
        assertEquals(1, rankings.size(), "deberia haberse creado un solo ranking para el mes cerrado");
        assertEquals(mesAnterior.atDay(1), rankings.get(0).getPeriodo());

        PerfilIncentivosDonante anaReleida = perfilRepository.findByDonanteId(1L).orElseThrow();
        PerfilIncentivosDonante betoReleido = perfilRepository.findByDonanteId(2L).orElseThrow();

        assertEquals(1, anaReleida.getMetricas().getPosicionRankingActivos(),
                "ana cumplio mas misiones (5 vs 2), deberia haber quedado primera");
        assertEquals(2, betoReleido.getMetricas().getPosicionRankingActivos());
    }

    private void inyectarActividad(PerfilIncentivosDonante perfil, YearMonth periodo, int misionesCumplidas) {
        ActividadMensual actividad = new ActividadMensual(periodo.atDay(1));
        for (int i = 0; i < misionesCumplidas; i++) actividad.registrarMisionCumplida();
        perfil.getActividadesMensuales().add(actividad);
    }
}
