package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.dto.RankingDestacadosResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.RankingMensualResponse;
import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.EntradaRankingMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import ar.edu.utn.frba.dds.incentivos_service.repositories.RankingMensualDonantesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Consulta del ranking mensual. Un mes ya cerrado sale de lo persistido por el cierre mensual; el mes en curso se
 * calcula en el momento (sin guardarlo ni tocar las métricas de nadie) con los perfiles al día. Cualquier otro mes
 * (futuro, o pasado de antes de que existiera el cierre) no tiene ranking: devuelve la lista vacía.
 */
@Service
public class RankingService {

    private static final Logger log = LoggerFactory.getLogger(RankingService.class);

    private final RankingMensualDonantesRepository rankingRepository;
    private final PerfilIncentivosDonanteRepository perfilRepository;
    private final IncentivosService incentivosService;
    private final DonacionesClient donacionesClient;

    public RankingService(RankingMensualDonantesRepository rankingRepository,
                          PerfilIncentivosDonanteRepository perfilRepository, IncentivosService incentivosService,
                          DonacionesClient donacionesClient) {
        this.rankingRepository = rankingRepository;
        this.perfilRepository = perfilRepository;
        this.incentivosService = incentivosService;
        this.donacionesClient = donacionesClient;
    }

    @Transactional
    public RankingMensualResponse obtener(YearMonth periodo) {
        var cerrado = rankingRepository.findByPeriodo(periodo.atDay(1));
        if (cerrado.isPresent()) {
            return RankingMensualResponse.de(periodo, true, cerrado.get().getEntradas());
        }
        if (!periodo.equals(YearMonth.now())) {
            return RankingMensualResponse.de(periodo, false, List.of());
        }
        RankingMensualDonantes enCurso = armar(periodo);
        enCurso.posicionar();
        return RankingMensualResponse.de(periodo, false, enCurso.getEntradas());
    }

    /** Los tres primeros del último mes cerrado (lo que se destaca en la parte pública de la aplicación). */
    @Transactional(readOnly = true)
    public RankingDestacadosResponse destacados() {
        return rankingRepository.findFirstByOrderByPeriodoDesc()
                .map(RankingDestacadosResponse::de)
                .orElseGet(RankingDestacadosResponse::vacio);
    }

    /** Un ranking sin posicionar ni guardar, con un perfil al día por cada donante registrado. */
    public RankingMensualDonantes armar(YearMonth periodo) {
        RankingMensualDonantes ranking = new RankingMensualDonantes(periodo.atDay(1));
        perfilesAlDia().forEach(perfil -> ranking.agregarEntrada(new EntradaRankingMensual(perfil, periodo)));
        return ranking;
    }

    /**
     * Los perfiles de todos los donantes registrados, recalculados desde sus donaciones. Un perfil se crea la primera
     * vez que se consulta, así que sin esto quien nunca lo consultó quedaría fuera del ranking. Si donaciones no
     * responde se usan los perfiles ya guardados (puede estar algo desactualizado): mejor eso que perder el cierre.
     */
    private List<PerfilIncentivosDonante> perfilesAlDia() {
        Set<Long> ids = new LinkedHashSet<>();
        perfilRepository.findAll().forEach(perfil -> ids.add(perfil.getDonanteId()));
        try {
            ids.addAll(donacionesClient.obtenerIdsDeDonantes());
        } catch (RuntimeException exception) {
            log.warn("No se pudo listar los donantes en donaciones; el ranking usa solo los perfiles guardados: {}",
                    exception.getMessage());
        }
        return ids.stream().map(this::perfilAlDia).toList();
    }

    private PerfilIncentivosDonante perfilAlDia(Long donanteId) {
        try {
            return incentivosService.obtenerPerfil(donanteId);
        } catch (RuntimeException exception) {
            log.warn("No se pudo actualizar el perfil del donante {}; se usa el guardado: {}", donanteId,
                    exception.getMessage());
            return perfilRepository.findByDonanteId(donanteId).orElseThrow(() -> exception);
        }
    }
}
