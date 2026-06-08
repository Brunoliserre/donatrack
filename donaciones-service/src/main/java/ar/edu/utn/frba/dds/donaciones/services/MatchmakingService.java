package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.matchmaking.AlgoritmoCompatibilidadSemantica;
import ar.edu.utn.frba.dds.donaciones.models.entities.matchmaking.AlgoritmoPrioridadSubAtendidos;
import ar.edu.utn.frba.dds.donaciones.models.entities.matchmaking.Matchmaking;
import ar.edu.utn.frba.dds.donaciones.models.entities.matchmaking.RankingNecesidades;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MatchmakingService {

    private final Matchmaking matchmaking;
    private final DonacionRepository donacionRepository;
    private final NecesidadRepository necesidadRepository;
    private final NotificacionesClient notificacionesClient;

    // Rankings generados, en espera de confirmacion del administrador
    private final Map<Long, RankingNecesidades> rankingsPendientes = new HashMap<>();

    public MatchmakingService(DonacionRepository donacionRepository,
                              NecesidadRepository necesidadRepository,
                              NotificacionesClient notificacionesClient) {
        this.donacionRepository = donacionRepository;
        this.necesidadRepository = necesidadRepository;
        this.notificacionesClient = notificacionesClient;
        this.matchmaking = new Matchmaking(List.of(
                new AlgoritmoPrioridadSubAtendidos(0.1),
                new AlgoritmoCompatibilidadSemantica(0.40, 0.40, 0.20)
        ));
    }

    // Genera y guarda el ranking para una donacion puntual (ejecucion a demanda)
    public RankingNecesidades ejecutarParaDonacion(Long donacionId) {
        Donacion donacion = donacionRepository.buscarPorId(donacionId)
                .orElseThrow(() -> new IllegalArgumentException("Donacion no encontrada: " + donacionId));

        RankingNecesidades ranking = generarRanking(donacion);
        rankingsPendientes.put(donacionId, ranking);
        return ranking;
    }

    // Obtiene el ranking ya generado para que el admin lo consulte
    public RankingNecesidades obtenerRanking(Long donacionId) {
        if (!rankingsPendientes.containsKey(donacionId)) {
            return ejecutarParaDonacion(donacionId);
        }
        return rankingsPendientes.get(donacionId);
    }

    // El administrador confirma la necesidad elegida del ranking
    public Donacion confirmarAsignacion(Long donacionId, Long necesidadId) {
        Donacion donacion = donacionRepository.buscarPorId(donacionId)
                .orElseThrow(() -> new IllegalArgumentException("Donacion no encontrada: " + donacionId));

        Necesidad necesidad = necesidadRepository.buscarPorId(necesidadId)
                .orElseThrow(() -> new IllegalArgumentException("Necesidad no encontrada: " + necesidadId));

        RankingNecesidades ranking = rankingsPendientes.get(donacionId);
        if (ranking == null) {
            throw new IllegalStateException("No hay ranking generado para esta donacion. Ejecute el matchmaking primero.");
        }

        double score = ranking.getResultados().stream()
                .filter(r -> r.getNecesidad() == necesidad)
                .mapToDouble(r -> r.getScore())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("La necesidad no figura en el ranking de esta donacion"));

        AsignacionDonacion asignacion = new AsignacionDonacion(donacion, necesidad, score, LocalDate.now());
        donacion.asignar(LocalDate.now());
        necesidad.registrarAsignacionParcial(asignacion);
        donacion.marcarAsignacionRealizada(asignacion);
        donacionRepository.guardar(donacion);

        rankingsPendientes.remove(donacionId);

        notificacionesClient.notificarAsignacionAEntidad(necesidad);
        if (donacion.getDonante() != null) {
            notificacionesClient.notificarAsignacionADonante(donacion.getDonante());
        }

        return donacion;
    }

    // Corre el matchmaking para todas las donaciones en deposito (scheduler diario)
    public void ejecutarParaTodas() {
        donacionRepository.listarTodas().stream()
                .filter(d -> d.getEstadoActual() == EstadoDonacion.EN_DEPOSITO)
                .forEach(d -> {
                    RankingNecesidades ranking = generarRanking(d);
                    rankingsPendientes.put(d.getId(), ranking);
                });
    }

    private RankingNecesidades generarRanking(Donacion donacion) {
        List<Necesidad> necesidadesCompatibles = necesidadRepository.listarTodas().stream()
                .filter(n -> !n.fueSatisfecha())
                .filter(n -> n.getSubcategoria().getNombre().equals(donacion.getSubcategoria().getNombre()))
                .toList();
        return matchmaking.ejecutar(donacion, necesidadesCompatibles);
    }
}
