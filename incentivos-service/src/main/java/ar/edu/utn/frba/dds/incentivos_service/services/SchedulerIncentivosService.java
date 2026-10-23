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

        // Si el mes ya se cerró (por ejemplo, el cierre corrió dos veces) no se duplica.
        if (rankingRepository.findByPeriodo(periodoCerrado.atDay(1)).isPresent()) return;

        RankingMensualDonantes ranking = rankingService.armar(periodoCerrado);
        ranking.cerrarPeriodo();

        rankingRepository.save(ranking);
        perfilRepository.saveAll(ranking.getEntradas().stream().map(EntradaRankingMensual::getPerfil).toList());
    }
}
