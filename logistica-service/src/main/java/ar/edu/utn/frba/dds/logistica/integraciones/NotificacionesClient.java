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

    public void notificarInicioRuta(String destinatario, String tipoMedio) {
        notificarInicioRuta(destinatario, tipoMedio, "/mapa/seguimiento");
    }

    public void notificarInicioRuta(String destinatario, String tipoMedio, String mapaUrl) {
        String urlSeguimiento = mapaUrl != null ? mapaUrl : "/mapa/seguimiento";
        enviar(Map.of(
                "tipo", "INICIO_RUTA",
                "destinatario", destinatario,
                "tipoMedio", tipoMedio,
                "mensaje", "Tu donación está en camino. Podés seguir la ubicación del camión en el mapa: " + urlSeguimiento,
                "mapaUrl", urlSeguimiento
        ));
    }

    public void notificarEntregaExitosa(String destinatario, String tipoMedio, String comprobante) {
        enviar(Map.of(
                "tipo", "ENTREGA_EXITOSA",
                "destinatario", destinatario,
                "tipoMedio", tipoMedio,
                "mensaje", "La donación fue entregada exitosamente. " + comprobante
        ));
    }

    public void notificarEntregaFallida(String destinatario, String tipoMedio, String motivo) {
        enviar(Map.of(
                "tipo", "ENTREGA_FALLIDA",
                "destinatario", destinatario,
                "tipoMedio", tipoMedio,
                "mensaje", "La entrega de tu donación no pudo concretarse. Motivo: " + motivo
        ));
    }

    private void enviar(Map<String, String> payload) {
        try {
            restTemplate.postForEntity(notificacionesUrl + "/notificaciones", payload, Void.class);
        } catch (RestClientException e) {
            System.err.println("[NotificacionesClient] Error al enviar notificacion: " + e.getMessage());
        }
    }
}
