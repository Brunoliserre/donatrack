package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.EstadoPlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificacionRutas;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.PlanificacionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SchedulerLogisticaService {

    /** Cuánto se espera la respuesta de una solicitud antes de volver a pedir sus donaciones. */
    static final java.time.Duration ESPERA_MAXIMA = java.time.Duration.ofMinutes(30);

    private final DonacionesClient donacionesClient;
    private final PlanificacionService planificacionService;
    private final CamionRepository camionRepository;
    private final PlanificacionRepository planificacionRepository;
    private final RutaRepository rutaRepository;

    public SchedulerLogisticaService(DonacionesClient donacionesClient,
                                      PlanificacionService planificacionService,
                                      CamionRepository camionRepository,
                                      PlanificacionRepository planificacionRepository,
                                      RutaRepository rutaRepository) {
        this.donacionesClient = donacionesClient;
        this.planificacionService = planificacionService;
        this.camionRepository = camionRepository;
        this.planificacionRepository = planificacionRepository;
        this.rutaRepository = rutaRepository;
    }

    /**
     * Cuántas donaciones y camiones se mandaron al planificador (0 donaciones: no había nada que planificar) y cuántas
     * quedaron afuera porque su entidad no tiene ubicación (sin coordenadas el planificador no puede ordenar la ruta).
     */
    public record Resultado(int donaciones, int camiones, int sinUbicacion, List<String> requestIds) { }

    @Scheduled(cron = "${planificador.cron}")
    public void planificarJornadaAutomatica() {
        System.out.println("[Scheduler] Iniciando planificación automática de jornada...");
        Resultado resultado = planificarPendientes();
        System.out.println("[Scheduler] Planificadas " + resultado.donaciones() + " donaciones con "
                + resultado.camiones() + " camiones (" + resultado.sinUbicacion() + " sin ubicación, no enviadas).");
    }

    /**
     * Manda al planificador las donaciones asignadas que todavía no están en una ruta, con todos los camiones. La usan
     * el proceso nocturno y "Planificar ahora" del administrador. Se saltean las que ya esperan el resultado de una
     * solicitud anterior: pedirlas de nuevo generaría rutas duplicadas cuando lleguen los dos resultados.
     */
    public Resultado planificarPendientes() {
        Set<String> enEspera = java.util.stream.Stream.concat(
                planificacionRepository.findByEstado(EstadoPlanificacion.SOLICITADA).stream()
                    .filter(p -> p.esperaResultado(ESPERA_MAXIMA)),
                planificacionRepository.findByEstado(EstadoPlanificacion.PENDIENTE).stream())
                .map(PlanificacionRutas::getDonacionesSolicitadas)
                .flatMap(List::stream)
                .map(DonacionLogisticaDTO::getDonacionId)
                .collect(Collectors.toSet());
        List<DonacionLogisticaDTO> pendientes = donacionesClient.obtenerDonacionesAsignadas().stream()
                .filter(d -> !enEspera.contains(d.getDonacionId()))
                .toList();
        List<DonacionLogisticaDTO> donaciones = pendientes.stream()
                .filter(d -> d.getLatitudDestino() != null && d.getLongitudDestino() != null).toList();
        int sinUbicacion = pendientes.size() - donaciones.size();
        java.time.LocalDate fechaOperativa = java.time.LocalDate.now().plusDays(1);
        Set<String> camionesOcupados = rutaRepository.findByFechaOperativa(fechaOperativa).stream()
                .map(RutaReparto::getCamionId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        List<Camion> camiones = camionRepository.findAll().stream()
                .filter(camion -> !camionesOcupados.contains(camion.getId()))
                .toList();
        if (donaciones.isEmpty() || camiones.isEmpty()) {
            return new Resultado(donaciones.size(), camiones.size(), sinUbicacion, List.of());
        }
        return new Resultado(donaciones.size(), camiones.size(), sinUbicacion,
                planificacionService.planificarJornada(donaciones, camiones));
    }
}
