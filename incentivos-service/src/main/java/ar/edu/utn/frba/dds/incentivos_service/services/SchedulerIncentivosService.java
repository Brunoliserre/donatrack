package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.EntradaRankingMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import ar.edu.utn.frba.dds.incentivos_service.repositories.RankingMensualDonantesRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;

/**
 * Cierra el ranking mensual de donantes mas activos y lo persiste. Corre el
 * dia 1 de cada mes a las 00:00, cerrando el periodo que acaba de terminar.
 * Rankea los perfiles que ya existen en Perfiles_Incentivos (los que se
 * consultaron via la API en algun momento del mes).
 */
@Service
public class SchedulerIncentivosService {

    private final PerfilIncentivosDonanteRepository perfilRepository;
    private final RankingMensualDonantesRepository rankingRepository;

    public SchedulerIncentivosService(PerfilIncentivosDonanteRepository perfilRepository,
                                      RankingMensualDonantesRepository rankingRepository) {
        this.perfilRepository = perfilRepository;
        this.rankingRepository = rankingRepository;
    }

    // Se ejecuta el dia 1 de cada mes a las 00:00, cerrando el mes anterior.
    @Scheduled(cron = "0 0 0 1 * *")
    @Transactional
    public void cerrarRankingMensual() {
        YearMonth periodoCerrado = YearMonth.now().minusMonths(1);
        System.out.println("[Scheduler] Cerrando ranking mensual de donantes: " + periodoCerrado);

        RankingMensualDonantes ranking = new RankingMensualDonantes(periodoCerrado.atDay(1));

        List<PerfilIncentivosDonante> perfiles = perfilRepository.findAll();
        perfiles.forEach(perfil -> ranking.agregarEntrada(new EntradaRankingMensual(perfil, periodoCerrado)));

        ranking.cerrarPeriodo();

        rankingRepository.save(ranking);
        perfilRepository.saveAll(perfiles);
    }
}
