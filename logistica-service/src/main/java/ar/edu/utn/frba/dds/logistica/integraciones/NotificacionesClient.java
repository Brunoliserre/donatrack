package ar.edu.utn.frba.dds.logistica.integraciones;

import ar.edu.utn.frba.dds.logistica.config.ServiceTokenInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Cliente HTTP hacia el Servicio de Notificaciones.
 * Envía notificaciones en los eventos de logística: inicio de ruta,
 * entrega exitosa y entrega fallida.
 */
@Component
public class NotificacionesClient {

    private final RestTemplate restTemplate;
    private final String notificacionesUrl;

    public NotificacionesClient(@Value("${notificaciones.service.url}") String notificacionesUrl,
                                ServiceTokenInterceptor token) {
        this.restTemplate = new RestTemplate();
        this.restTemplate.getInterceptors().add(token);
        this.notificacionesUrl = notificacionesUrl;
    }

    // usuarioId ("DONANTE:<id>"): además de enviarse por el medio elegido, el aviso aparece en su campanita.

    public void notificarInicioRuta(String destinatario, String tipoMedio, String usuarioId) {
        enviar(Map.of(
                "tipo", "INICIO_RUTA",
                "destinatario", destinatario,
                "tipoMedio", tipoMedio,
                "mensaje", "Tu donación está en camino. Podés seguir el camión en tiempo real desde Seguimiento, en DonaTrack."
        ), usuarioId);
    }

    public void notificarEntregaExitosa(String destinatario, String tipoMedio, String comprobante, String usuarioId) {
        enviar(Map.of(
                "tipo", "ENTREGA_EXITOSA",
                "destinatario", destinatario,
                "tipoMedio", tipoMedio,
                "mensaje", "La donación fue entregada exitosamente. " + comprobante
        ), usuarioId);
    }

    public void notificarEntregaFallida(String destinatario, String tipoMedio, String motivo, String usuarioId) {
        enviar(Map.of(
                "tipo", "ENTREGA_FALLIDA",
                "destinatario", destinatario,
                "tipoMedio", tipoMedio,
                "mensaje", "La entrega de tu donación no pudo concretarse. Motivo: " + motivo
        ), usuarioId);
    }

    private void enviar(Map<String, String> datos, String usuarioId) {
        Map<String, String> payload = new java.util.HashMap<>(datos);
        if (usuarioId != null) payload.put("usuarioId", usuarioId);
        try {
            restTemplate.postForEntity(notificacionesUrl + "/notificaciones", payload, Void.class);
        } catch (RestClientException e) {
            System.err.println("[NotificacionesClient] Error al enviar notificacion: " + e.getMessage());
        }
    }
}
