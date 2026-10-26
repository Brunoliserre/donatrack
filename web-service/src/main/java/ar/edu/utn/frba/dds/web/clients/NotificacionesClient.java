package ar.edu.utn.frba.dds.web.clients;

import ar.edu.utn.frba.dds.web.dto.NotificacionesDtos.Notificacion;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificacionesClient {
    private final RestClient http;

    public NotificacionesClient(ApiClientFactory factory, @Value("${web.apis.notificaciones}") String url) {
        http = factory.create(url);
    }

    public List<Notificacion> mias() {
        return ApiCalls.execute("Notificaciones", () -> {
            var result = http.get().uri("/notificaciones/mias").retrieve().body(Notificacion[].class);
            return result == null ? List.of() : Arrays.asList(result);
        });
    }

    public void marcarLeidas() {
        ApiCalls.execute("Notificaciones", () -> http.post().uri("/notificaciones/mias/leidas")
                .retrieve().toBodilessEntity());
    }
}
