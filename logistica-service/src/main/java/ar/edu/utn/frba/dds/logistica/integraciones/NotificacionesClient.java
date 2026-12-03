package ar.edu.utn.frba.dds.logistica.integraciones;

import ar.edu.utn.frba.dds.logistica.config.ServiceTokenInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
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
    private final String webBaseUrl;

    public NotificacionesClient(String notificacionesUrl, ServiceTokenInterceptor token) {
        this(notificacionesUrl, token, "http://localhost:8080");
    }

    @Autowired
    public NotificacionesClient(@Value("${notificaciones.service.url}") String notificacionesUrl,
                                ServiceTokenInterceptor token,
                                @Value("${web.base-url:http://localhost:8080}") String webBaseUrl) {
        this.restTemplate = new RestTemplate();
        this.restTemplate.getInterceptors().add(token);
        this.notificacionesUrl = notificacionesUrl;
        this.webBaseUrl = normalizarBaseUrl(webBaseUrl);
    }

    private static String normalizarBaseUrl(String url) {
        if (url == null || url.isBlank()) return "http://localhost:8080";
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    // usuarioId ("DONANTE:<id>" / "ENTIDAD:<id>"): además de enviarse por el medio elegido, el aviso aparece en su campanita.

    public void notificarInicioRuta(String destinatario, String tipoMedio, String usuarioId) {
        enviar(Map.of(
                "tipo", "INICIO_RUTA",
                "destinatario", destinatario,
                "tipoMedio", tipoMedio,
                "mensaje", "Tu donación está en camino. Podés seguir el camión en tiempo real en "
                        + webBaseUrl + "/donante/seguimiento"
        ), usuarioId);
    }

    public void notificarInicioRutaEntidad(String destinatario, String tipoMedio, String usuarioId) {
        enviar(Map.of(
                "tipo", "INICIO_RUTA",
                "destinatario", destinatario,
                "tipoMedio", tipoMedio,
                "mensaje", "Una donación para tu entidad está en camino. Podés seguir el camión en tiempo real en "
                        + webBaseUrl + "/entidad/seguimiento"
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
