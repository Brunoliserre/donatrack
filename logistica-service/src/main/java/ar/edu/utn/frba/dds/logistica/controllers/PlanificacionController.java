package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.dto.PlanificacionEstadoResponseDTO;
import ar.edu.utn.frba.dds.logistica.dto.PlanificacionRequestDTO;
import ar.edu.utn.frba.dds.logistica.dto.PlanificacionResponseDTO;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookPayload;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.services.PlanificacionService;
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

    public PlanificacionController(PlanificacionService planificacionService, WebhookService webhookService, CamionRepository camionRepository) {
        this.planificacionService = planificacionService;
        this.webhookService = webhookService;
        this.camionRepository = camionRepository;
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

    @GetMapping("/{requestId}")
    public PlanificacionEstadoResponseDTO obtenerEstado(@PathVariable String requestId) {
        return new PlanificacionEstadoResponseDTO(requestId, planificacionService.estadoDe(requestId));
    }

    @PostMapping("/callback")
    public ResponseEntity<Void> recibirCallback(
            @RequestBody String rawBody,
            @RequestHeader("X-Signature") String signature) {

        if (!webhookService.verificarFirma(rawBody, signature)) {
            return ResponseEntity.status(401).build();
        }

        WebhookPayload payload = webhookService.parsearPayload(rawBody);

        if ("routing.completed".equals(payload.getEventType())) {
            planificacionService.procesarResultadoExitoso(payload.getRequestId(), payload.getData());
        } else if ("routing.failed".equals(payload.getEventType())) {
            planificacionService.procesarResultadoFallido(payload.getRequestId(), payload.getError());
        }

        return ResponseEntity.ok().build();
    }

    private List<Camion> obtenerCamiones(PlanificacionRequestDTO request) {
        if (request.getCamionesIds() == null || request.getCamionesIds().isEmpty()) {
            return camionRepository.listarTodos();
        }

        return request.getCamionesIds().stream()
                .map(id -> camionRepository.buscarPorId(id)
                        .orElseThrow(() -> new IllegalArgumentException("Camion no encontrado: " + id)))
                .collect(Collectors.toList());
    }
}
