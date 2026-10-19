package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.config.CredencialesPlanificador;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.DeliveryDTO;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.TimeWindow;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.TruckDTO;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.Warehouse;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookPayload;
import ar.edu.utn.frba.dds.logistica.services.WebhookService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Verifica que los DTOs respeten el contrato (swagger) de la API externa de
 * planificación de rutas.
 */
class ContratoPlanificadorTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("La solicitud a /api/v1/plan-route usa los nombres de campo del swagger")
    void solicitudRespetaNombresDelSwagger() {
        SolicitudPlanificacion solicitud = new SolicitudPlanificacion(
            "req-1",
            new TimeWindow("2025-09-21T09:00:00Z", "2025-09-21T18:00:00Z"),
            new Warehouse(-34.35, -58.42, "Av. Corrientes 1234, CABA"),
            List.of(new DeliveryDTO("DEL-001", -34.6, -58.38, "Av. Libertador 5000", 25.5, 0.5)),
            List.of(new TruckDTO("CAMION-CHICO", 1000.0, 10.0))
        );

        JsonNode json = mapper.valueToTree(solicitud);

        assertEquals("req-1", json.get("requestId").asText());
        assertEquals("2025-09-21T09:00:00Z", json.get("timeWindow").get("start").asText());
        assertEquals("2025-09-21T18:00:00Z", json.get("timeWindow").get("end").asText());
        assertEquals("Av. Corrientes 1234, CABA", json.get("warehouse").get("address").asText());

        JsonNode delivery = json.get("deliveries").get(0);
        assertEquals("DEL-001", delivery.get("deliveryCode").asText());
        assertEquals(25.5, delivery.get("WeightKg").asDouble());
        assertEquals(0.5, delivery.get("VolumeM3").asDouble());
        assertFalse(delivery.has("weightKg"));

        JsonNode truck = json.get("trucks").get(0);
        assertEquals("CAMION-CHICO", truck.get("truckId").asText());
        assertEquals(1000.0, truck.get("weightCapacityKg").asDouble());
        assertEquals(10.0, truck.get("volumeCapacityM3").asDouble());

        assertFalse(json.has("callbackUrl"));
        assertFalse(json.has("callback_url"));
    }

    @Test
    @DisplayName("El webhook de ejemplo del swagger se parsea completo")
    void webhookDeEjemploSeParsea() {
        String body = """
            {"event_id":"evt_1","event_type":"routing.completed","request_id":"req-1",
             "timestamp":"2026-03-18T08:05:00.000Z",
             "data":{"routes":[{"truckId":"CAMION-CHICO","assignedRouteId":"ROUTE-1",
               "totalDistanceKm":8.27,"totalDurationMins":47,
               "stops":[{"stopNumber":1,"deliveryCode":"ENT-001","estimatedArrivalTime":"2026-03-18T08:04:00.000Z"}]}],
               "unassignedDeliveries":[{"deliveryCode":"ENT-003","reason":"Capacity exceeded"}]}}
            """;

        WebhookPayload payload = webhookService("secreto").parsearPayload(body.getBytes(StandardCharsets.UTF_8));

        assertEquals("routing.completed", payload.getEventType());
        assertEquals("req-1", payload.getRequestId());
        assertEquals("ENT-001", payload.getData().getRoutes().get(0).getStops().get(0).getDeliveryCode());
        assertEquals("ENT-003", payload.getData().getUnassignedDeliveries().get(0).getDeliveryCode());
    }

    @Test
    @DisplayName("Acepta una firma HMAC SHA-256 válida sobre el body crudo")
    void aceptaFirmaValida() throws Exception {
        byte[] body = "{\"event_type\":\"routing.completed\",\"msg\":\"ñandú\"}".getBytes(StandardCharsets.UTF_8);

        assertTrue(webhookService("secreto").verificarFirma(body, "sha256=" + hmac("secreto", body)));
    }

    @Test
    @DisplayName("Rechaza firmas inválidas, sin prefijo o ausentes")
    void rechazaFirmasInvalidas() throws Exception {
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
        WebhookService service = webhookService("secreto");

        assertFalse(service.verificarFirma(body, "sha256=" + hmac("otro-secreto", body)));
        assertFalse(service.verificarFirma(body, hmac("secreto", body)));
        assertFalse(service.verificarFirma(body, null));
    }

    private WebhookService webhookService(String clientSecret) {
        CredencialesPlanificador credenciales = Mockito.mock(CredencialesPlanificador.class);
        when(credenciales.getClientSecret()).thenReturn(clientSecret);
        return new WebhookService(credenciales);
    }

    private String hmac(String secreto, byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body));
    }
}
