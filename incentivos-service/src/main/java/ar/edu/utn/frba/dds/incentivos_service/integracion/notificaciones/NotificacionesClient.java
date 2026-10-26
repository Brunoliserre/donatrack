package ar.edu.utn.frba.dds.incentivos_service.integracion.notificaciones;

import ar.edu.utn.frba.dds.incentivos_service.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient.Contacto;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Avisos de incentivos al donante (misión cumplida, nueva categoría), por el medio que eligió y en su campanita.
 * Un aviso que no sale no rompe el cálculo del perfil.
 */
@Component
public class NotificacionesClient {

    private final RestClient restClient;

    public NotificacionesClient(@Value("${notificaciones.service.url}") String baseUrl, ServiceTokenInterceptor token) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestInterceptor(token).build();
    }

    public void notificar(String tipo, Long donanteId, Contacto contacto, String mensaje) {
        if (contacto == null) return;
        Map<String, String> body = new HashMap<>(Map.of(
                "tipo", tipo,
                "destinatario", contacto.detalle(),
                "tipoMedio", contacto.tipo(),
                "mensaje", mensaje));
        if (donanteId != null) body.put("usuarioId", "DONANTE:" + donanteId);
        try {
            restClient.post().uri("/notificaciones").body(body).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            System.err.println("[NotificacionesClient] No se pudo enviar " + tipo + ": " + e.getMessage());
        }
    }
}
