package ar.edu.utn.frba.dds.web.clients;

import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.NuevoChofer;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** API de cuentas del auth-service. Como las demás, va con el token de la persona que tiene la sesión. */
@Component
public class AuthClient {
    private final RestClient http;

    public AuthClient(ApiClientFactory factory, @Value("${web.apis.auth}") String url) {
        http = factory.create(url);
    }

    /** Crea la cuenta del chofer y su perfil en logística; la contraseña temporal solo viene en esta respuesta. */
    public NuevoChofer crearChofer(String nombre, String email, String camionId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("nombre", nombre);
        body.put("email", email);
        body.put("camionId", camionId == null ? "" : camionId);
        return ApiCalls.execute("Cuentas", () -> http.post().uri("/api/choferes").body(body)
                .retrieve().body(NuevoChofer.class));
    }
}
