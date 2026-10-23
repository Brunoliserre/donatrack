package ar.edu.utn.frba.dds.incentivos_service;

import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ActividadMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import ar.edu.utn.frba.dds.incentivos_service.repositories.RankingMensualDonantesRepository;
import ar.edu.utn.frba.dds.incentivos_service.services.IncentivosService;
import ar.edu.utn.frba.dds.incentivos_service.services.SchedulerIncentivosService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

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

    // Sin llamadas reales a donaciones: el padrón es el de los perfiles que arma cada test, y "actualizar" un perfil
    // devuelve el guardado (el recálculo desde donaciones no es lo que se prueba acá).
    @MockitoBean
    private DonacionesClient donacionesClient;

    @MockitoBean
    private IncentivosService incentivosService;

    private void elPerfilGuardadoEsElActualizado() {
        when(incentivosService.obtenerPerfil(anyLong())).thenAnswer(invocacion -> {
            Long id = invocacion.getArgument(0);
            return perfilRepository.findByDonanteId(id).orElseGet(
                    () -> perfilRepository.save(new PerfilIncentivosDonante(id, "donante-" + id, List.of())));
        });
    }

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

        elPerfilGuardadoEsElActualizado();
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

    @Test
    @DisplayName("incluye a un donante registrado que nunca consultó su perfil, y no duplica el cierre si corre dos veces")
    void incluyeALosDonantesSinPerfilYEsIdempotente() {
        YearMonth mesAnterior = YearMonth.now().minusMonths(1);
        PerfilIncentivosDonante ana = new PerfilIncentivosDonante(1L, "ana", List.of());
        inyectarActividad(ana, mesAnterior, 3);
        perfilRepository.save(ana);
        entityManager.flush();
        entityManager.clear();
        elPerfilGuardadoEsElActualizado();
        when(donacionesClient.obtenerIdsDeDonantes()).thenReturn(List.of(1L, 77L));   // 77 nunca consultó su perfil

        scheduler.cerrarRankingMensual();
        scheduler.cerrarRankingMensual();
        entityManager.flush();
        entityManager.clear();

        var rankings = rankingRepository.findAll();
        assertEquals(1, rankings.size(), "el segundo cierre del mismo mes no debe crear otro ranking");
        assertEquals(List.of(1L, 77L), rankings.get(0).getEntradas().stream()
                .map(e -> e.getPerfil().getDonanteId()).toList());
        assertTrue(perfilRepository.findByDonanteId(77L).isPresent(), "el perfil faltante queda creado");
    }

    @Test
    @DisplayName("un administrador cierra el mes en curso a mano; volver a cerrarlo reemplaza el cierre anterior")
    void cierreManualDelMesEnCursoYReemplazo() {
        YearMonth mesActual = YearMonth.now();
        PerfilIncentivosDonante ana = new PerfilIncentivosDonante(1L, "ana", List.of());
        inyectarActividad(ana, mesActual, 1);
        perfilRepository.save(ana);
        PerfilIncentivosDonante beto = new PerfilIncentivosDonante(2L, "beto", List.of());
        inyectarActividad(beto, mesActual, 2);
        perfilRepository.save(beto);
        entityManager.flush();
        entityManager.clear();
        elPerfilGuardadoEsElActualizado();

        scheduler.cerrar(mesActual);
        entityManager.flush();
        entityManager.clear();
        assertEquals(1, rankingRepository.findAll().size());
        assertEquals(1, perfilRepository.findByDonanteId(2L).orElseThrow().getMetricas().getPosicionRankingActivos(),
                "beto cumplió más misiones");

        // Después del cierre manual, ana suma misiones: el cierre siguiente del mismo mes la reubica.
        PerfilIncentivosDonante anaActualizada = perfilRepository.findByDonanteId(1L).orElseThrow();
        anaActualizada.getActividadesMensuales().get(0).registrarMisionCumplida();
        anaActualizada.getActividadesMensuales().get(0).registrarMisionCumplida();
        perfilRepository.save(anaActualizada);
        entityManager.flush();
        entityManager.clear();

        scheduler.cerrar(mesActual);
        entityManager.flush();
        entityManager.clear();

        var rankings = rankingRepository.findAll();
        assertEquals(1, rankings.size(), "el segundo cierre del mismo mes reemplaza al primero");
        assertEquals(1, perfilRepository.findByDonanteId(1L).orElseThrow().getMetricas().getPosicionRankingActivos(),
                "ana (3) pasa a beto (2)");
    }

    @Test
    @DisplayName("no se puede cerrar un mes que todavía no empezó")
    void noSeCierraUnMesFuturo() {
        assertThrows(IllegalArgumentException.class, () -> scheduler.cerrar(YearMonth.now().plusMonths(1)));
        assertTrue(rankingRepository.findAll().isEmpty());
    }

    private void inyectarActividad(PerfilIncentivosDonante perfil, YearMonth periodo, int misionesCumplidas) {
        ActividadMensual actividad = new ActividadMensual(periodo.atDay(1));
        for (int i = 0; i < misionesCumplidas; i++) actividad.registrarMisionCumplida();
        perfil.getActividadesMensuales().add(actividad);
    }
}
