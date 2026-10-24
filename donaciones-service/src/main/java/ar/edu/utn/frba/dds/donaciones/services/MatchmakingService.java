package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.NombreCatalogo;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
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

    public RankingNecesidades ejecutarParaDonacion(Long donacionId) {
        Donacion donacion = donacionRepository.buscarPorId(donacionId)
                .orElseThrow(() -> new IllegalArgumentException("Donacion no encontrada: " + donacionId));

        RankingNecesidades ranking = generarRanking(donacion);
        rankingsPendientes.put(donacionId, ranking);
        return ranking;
    }

    public RankingNecesidades obtenerRanking(Long donacionId) {
        if (!rankingsPendientes.containsKey(donacionId)) {
            return ejecutarParaDonacion(donacionId);
        }
        return rankingsPendientes.get(donacionId);
    }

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
                .filter(r -> esLaMisma(r.getNecesidad(), necesidad))
                .mapToDouble(r -> r.getScore())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("La necesidad no figura en el ranking de esta donacion"));

        AsignacionDonacion asignacion = new AsignacionDonacion(donacion, necesidad, score, LocalDate.now());
        donacion.asignar(LocalDate.now());
        donacion.marcarAsignacionRealizada(asignacion);
        Donacion guardada = donacionRepository.guardar(donacion);
        // La asignación cuelga de la donación y de la necesidad, las dos con cascade. Se persiste por la donación y la
        // necesidad recibe la ya persistida: agregarle antes el objeto original lo insertaba por segunda vez, y con dos
        // filas la relación uno a uno impedía volver a leer la donación.
        necesidad.registrarAsignacionParcial(guardada.getAsignacion());

        rankingsPendientes.remove(donacionId);

        notificacionesClient.notificarAsignacionAEntidad(necesidad);
        if (donacion.getDonante() != null) {
            notificacionesClient.notificarAsignacionADonante(donacion.getDonante());
        }

        return guardada;
    }

    public void ejecutarParaTodas() {
        donacionRepository.listarTodas().stream()
                .filter(d -> d.getEstado().getTipo() == EstadosDonacion.EN_DEPOSITO)
                .forEach(d -> {
                    RankingNecesidades ranking = generarRanking(d);
                    rankingsPendientes.put(d.getId(), ranking);
                });
    }

    /**
     * El ranking se generó en otro pedido y la necesidad se volvió a cargar de la base: es otro objeto con el
     * mismo id, así que no se puede comparar por identidad. Dos necesidades sin id (sin guardar) no son la misma.
     */
    private static boolean esLaMisma(Necesidad delRanking, Necesidad confirmada) {
        return delRanking.getId() != null && delRanking.getId().equals(confirmada.getId());
    }

    private RankingNecesidades generarRanking(Donacion donacion) {
        List<Necesidad> necesidadesCompatibles = necesidadRepository.listarTodas().stream()
                .filter(n -> !n.fueSatisfecha())
                // Las subcategorías se escriben a mano: "Abrigo" y "abrigo " son la misma.
                .filter(n -> n.getSubcategoria() != null && NombreCatalogo.mismo(n.getSubcategoria().getNombre(),
                        donacion.getSubcategoria().getNombre()))
                .toList();
        return matchmaking.ejecutar(donacion, necesidadesCompatibles);
    }
}
