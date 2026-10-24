package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.dto.PlanificacionEstadoResponseDTO;
import ar.edu.utn.frba.dds.logistica.dto.PlanificacionRequestDTO;
import ar.edu.utn.frba.dds.logistica.dto.PlanificacionResponseDTO;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookPayload;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.services.PlanificacionService;
import ar.edu.utn.frba.dds.logistica.services.SchedulerLogisticaService;
import ar.edu.utn.frba.dds.logistica.services.WebhookService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/planificaciones")
public class PlanificacionController {

    private final PlanificacionService planificacionService;
    private final WebhookService webhookService;
    private final CamionRepository camionRepository;

    private final SchedulerLogisticaService scheduler;

    public PlanificacionController(PlanificacionService planificacionService, WebhookService webhookService,
                                   CamionRepository camionRepository, SchedulerLogisticaService scheduler) {
        this.planificacionService = planificacionService;
        this.webhookService = webhookService;
        this.camionRepository = camionRepository;
        this.scheduler = scheduler;
    }

    @PostMapping
    public PlanificacionResponseDTO iniciarPlanificacion(@RequestBody PlanificacionRequestDTO request) {
        if (request.getDonaciones() == null || request.getDonaciones().isEmpty()) {
            throw new IllegalArgumentException("Debe informar al menos una donacion para planificar");
        }

        List<Camion> camiones = obtenerCamiones(request);
        if (camiones.isEmpty()) {
            throw new IllegalArgumentException("Debe existir al menos un camion disponible para planificar");
        }

        List<String> requestIds = planificacionService.planificarJornada(request.getDonaciones(), camiones);
        return new PlanificacionResponseDTO("Planificacion solicitada", requestIds);
    }

    /**
     * Lo mismo que el proceso nocturno, a pedido del administrador: las donaciones asignadas que todavía no están en
     * una ruta, con todos los camiones. Las rutas aparecen cuando el planificador externo responde por el webhook.
     */
    @PostMapping("/ahora")
    public SchedulerLogisticaService.Resultado planificarAhora() {
        return scheduler.planificarPendientes();
    }

    @GetMapping("/{requestId}")
    public PlanificacionEstadoResponseDTO obtenerEstado(@PathVariable String requestId) {
        return new PlanificacionEstadoResponseDTO(requestId, planificacionService.estadoDe(requestId));
    }

    private List<Camion> obtenerCamiones(PlanificacionRequestDTO request) {
        if (request.getCamionesIds() == null || request.getCamionesIds().isEmpty()) {
            return camionRepository.findAll();
        }

        return request.getCamionesIds().stream()
            .map(id -> camionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Camion no encontrado: " + id)))
            .collect(Collectors.toList());
    }
}
