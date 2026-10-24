package ar.edu.utn.frba.dds.auth.choferes;

import ar.edu.utn.frba.dds.auth.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.auth.registration.ProfileProvisioner.ProfileResponse;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Crea el perfil del chofer en logística (con el token de servicio): su id es el business_id de la cuenta. */
@Component
public class ChoferProvisioner {
    private final RestClient http;

    public ChoferProvisioner(RestClient.Builder builder, @Value("${auth.logistica-url}") String url,
            ServiceTokenInterceptor token) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        http = builder.clone().baseUrl(url).requestFactory(factory).requestInterceptor(token).build();
    }

    public long create(String nombre, String email, String camionId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("nombre", nombre);
        body.put("email", email);
        body.put("camionId", camionId);
        var response = http.post().uri("/choferes").body(body).retrieve().body(ProfileResponse.class);
        if (response == null || response.id() == null || response.id() <= 0) {
            throw new IllegalStateException("Logística no devolvió un identificador de chofer válido");
        }
        return response.id();
    }
}
