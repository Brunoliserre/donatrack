package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.dto.RankingDestacadosResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.RankingMensualResponse;
import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient.DonacionesPorDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.DonacionExternaDTO;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

    @Transactional(readOnly = true)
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

    /** Un ranking sin posicionar ni guardar, incluyendo únicamente donantes con actividad en el período. */
    public RankingMensualDonantes armar(YearMonth periodo) {
        RankingMensualDonantes ranking = new RankingMensualDonantes(periodo.atDay(1));
        perfilesAlDia().stream()
                .map(perfil -> new EntradaRankingMensual(perfil, periodo))
                .filter(entrada -> entrada.getMisionesCumplidasEnPeriodo() > 0 || entrada.getDonacionesEnPeriodo() > 0)
                .forEach(ranking::agregarEntrada);
        return ranking;
    }

    /**
     * Los perfiles de todos los donantes registrados, recalculados desde sus donaciones.
     * Trae todas las donaciones en una sola llamada HTTP y agrupa por donanteId en memoria para evitar N+1.
     */
    private List<PerfilIncentivosDonante> perfilesAlDia() {
        Map<Long, PerfilIncentivosDonante> guardadosPorId = new LinkedHashMap<>();
        perfilRepository.findAll().forEach(p -> guardadosPorId.put(p.getDonanteId(), p));

        DonacionesPorDonante batch = cargarDonacionesEnLote();

        Set<Long> ids = new LinkedHashSet<>(guardadosPorId.keySet());
        if (batch != null) {
            ids.addAll(batch.donaciones().keySet());
        }
        try {
            ids.addAll(donacionesClient.obtenerIdsDeDonantes());
        } catch (RuntimeException exception) {
            log.warn("No se pudo listar los donantes en donaciones; el ranking usa solo los perfiles y donaciones disponibles: {}",
                    exception.getMessage());
        }

        if (batch == null) {
            return ids.stream().map(id -> perfilAlDia(id, Optional.ofNullable(guardadosPorId.get(id)))).toList();
        }
        return ids.stream()
                .map(id -> perfilDesdeLote(id, batch, Optional.ofNullable(guardadosPorId.get(id))))
                .toList();
    }

    private DonacionesPorDonante cargarDonacionesEnLote() {
        try {
            return donacionesClient.obtenerTodasLasDonacionesPorDonante();
        } catch (RuntimeException exception) {
            log.warn("No se pudo obtener el lote de donaciones; se intenta por perfil: {}", exception.getMessage());
            return null;
        }
    }

    private PerfilIncentivosDonante perfilDesdeLote(Long donanteId, DonacionesPorDonante batch,
                                                    Optional<PerfilIncentivosDonante> guardado) {
        List<DonacionExternaDTO> delDonante = batch.donaciones().get(donanteId);
        if (delDonante != null && !delDonante.isEmpty()) {
            return incentivosService.calcularPerfil(
                    donanteId,
                    batch.nombres().get(donanteId),
                    delDonante,
                    guardado
            );
        }
        return new PerfilIncentivosDonante(donanteId, "donante-" + donanteId, List.of());
    }

    private PerfilIncentivosDonante perfilAlDia(Long donanteId, Optional<PerfilIncentivosDonante> guardado) {
        try {
            List<DonacionExternaDTO> donaciones = donacionesClient.obtenerDonacionesDeDonante(donanteId);
            return incentivosService.calcularPerfil(donanteId, null, donaciones, guardado);
        } catch (RuntimeException exception) {
            log.warn("No se pudo actualizar el perfil del donante {}; se usa el guardado: {}", donanteId,
                    exception.getMessage());
            return guardado.orElseThrow(() -> exception);
        }
    }
}
