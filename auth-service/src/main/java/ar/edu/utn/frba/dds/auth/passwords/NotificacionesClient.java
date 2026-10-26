package ar.edu.utn.frba.dds.auth.passwords;

import ar.edu.utn.frba.dds.auth.config.ServiceTokenInterceptor;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Correos que manda el auth (recuperar la contraseña), por notificaciones-service y con el token de servicio. */
@Component
public class NotificacionesClient {
    private final RestClient http;

    public NotificacionesClient(RestClient.Builder builder, @Value("${auth.notificaciones-url}") String url,
            ServiceTokenInterceptor token) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build());
        factory.setReadTimeout(Duration.ofSeconds(15));
        http = builder.clone().baseUrl(url).requestFactory(factory).requestInterceptor(token).build();
    }

    /** Devuelve false si no se pudo enviar; quien lo pidió ve el mismo mensaje igual (ver PasswordResetService). */
    public boolean enviarEmail(String tipo, String destinatario, String mensaje) {
        try {
            http.post().uri("/notificaciones").body(Map.of("tipo", tipo, "destinatario", destinatario,
                    "tipoMedio", "EMAIL", "mensaje", mensaje)).retrieve().toBodilessEntity();
            return true;
        } catch (RestClientException exception) {
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("No se pudo enviar el correo {} ({})", tipo,
                    exception.getMessage());
            return false;
        }
    }
}
