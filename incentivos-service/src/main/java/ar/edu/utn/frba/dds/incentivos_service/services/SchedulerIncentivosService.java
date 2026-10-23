package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.EntradaRankingMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import ar.edu.utn.frba.dds.incentivos_service.repositories.RankingMensualDonantesRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;

/**
 * Cierra el ranking mensual de donantes mas activos y lo persiste. Corre el
 * dia 1 de cada mes a las 00:00, cerrando el periodo que acaba de terminar.
 * Rankea a todos los donantes registrados (ver {@link RankingService#armar}), tengan o no un perfil guardado.
 * <p>
 * Un administrador también puede cerrar un mes a mano (por ejemplo, el mes en curso para una demostración). Cerrar
 * un mes reemplaza el cierre anterior de ese mismo mes: así el cierre automático del día 1 vuelve a cerrarlo con la
 * actividad completa y nunca hay dos rankings del mismo mes.
 */
@Service
public class SchedulerIncentivosService {

    private final PerfilIncentivosDonanteRepository perfilRepository;
    private final RankingMensualDonantesRepository rankingRepository;
    private final RankingService rankingService;

    public SchedulerIncentivosService(PerfilIncentivosDonanteRepository perfilRepository,
                                      RankingMensualDonantesRepository rankingRepository,
                                      RankingService rankingService) {
        this.perfilRepository = perfilRepository;
        this.rankingRepository = rankingRepository;
        this.rankingService = rankingService;
    }

    // Se ejecuta el dia 1 de cada mes a las 00:00, cerrando el mes anterior.
    @Scheduled(cron = "0 0 0 1 * *")
    @Transactional
    public void cerrarRankingMensual() {
        YearMonth periodoCerrado = YearMonth.now().minusMonths(1);
        System.out.println("[Scheduler] Cerrando ranking mensual de donantes: " + periodoCerrado);
        cerrar(periodoCerrado);
    }

    /**
     * Cierra el ranking de {@code periodo} (el mes en curso o uno pasado) y lo devuelve. Si ya estaba cerrado, el
     * cierre nuevo reemplaza al anterior. Un mes futuro no se puede cerrar.
     */
    @Transactional
    public RankingMensualDonantes cerrar(YearMonth periodo) {
        if (periodo.isAfter(YearMonth.now())) {
            throw new IllegalArgumentException("No se puede cerrar un mes que todavía no empezó: " + periodo);
        }
        rankingRepository.findByPeriodo(periodo.atDay(1)).ifPresent(anterior -> {
            rankingRepository.delete(anterior);
            rankingRepository.flush();
        });

        RankingMensualDonantes ranking = rankingService.armar(periodo);
        ranking.cerrarPeriodo();

        perfilRepository.saveAll(ranking.getEntradas().stream().map(EntradaRankingMensual::getPerfil).toList());
        return rankingRepository.save(ranking);
    }
}
