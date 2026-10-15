package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookPayload;
import ar.edu.utn.frba.dds.logistica.services.WebhookService;
import ar.edu.utn.frba.dds.logistica.services.PlanificacionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

  private final WebhookService webhookService;
  private final PlanificacionService planificacionService;

  public WebhookController(WebhookService webhookService, PlanificacionService planificacionService) {
    this.webhookService = webhookService;
    this.planificacionService = planificacionService;
  }

  @PostMapping
  public ResponseEntity<Void> recibirCallback(
      @RequestBody byte[] rawBody,
      @RequestHeader(value = "X-Signature", required = false) String signature) {

    // 1. Verificar firma HMAC SHA-256
    if (!webhookService.verificarFirma(rawBody, signature)) {
      return ResponseEntity.status(401).build();
    }

    // 2. Parsear el payload
    WebhookPayload payload = webhookService.parsearPayload(rawBody);

    // 3. Procesar según tipo de evento
    if ("routing.completed".equals(payload.getEventType())) {
      planificacionService.procesarResultadoExitoso(
          payload.getRequestId(),
          payload.getData()
      );
    } else if ("routing.failed".equals(payload.getEventType())) {
      planificacionService.procesarResultadoFallido(
          payload.getRequestId(),
          payload.getError()
      );
    }

    // 4. Responder 200 OK en menos de 5 segundos
    return ResponseEntity.ok().build();
  }
}