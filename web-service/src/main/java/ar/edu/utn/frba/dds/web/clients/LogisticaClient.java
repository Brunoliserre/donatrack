package ar.edu.utn.frba.dds.web.clients;

import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class LogisticaClient {
    private final RestClient http;

    public LogisticaClient(ApiClientFactory factory, @Value("${web.apis.logistica}") String url) {
        http = factory.create(url);
    }

    public Landing landingPublico() {
        return ApiCalls.execute("Logística", () -> http.get().uri("/public/landing")
                .retrieve().body(Landing.class));
    }

    public List<Camion> camiones() {
        return ApiCalls.execute("Logística", () -> {
            var result = http.get().uri("/camiones").retrieve().body(Camion[].class);
            return result == null ? List.of() : Arrays.asList(result);
        });
    }

    public void crearCamion(Object body) {
        ApiCalls.execute("Logística", () -> http.post().uri("/camiones").body(body)
                .retrieve().toBodilessEntity());
    }

    public void eliminarCamion(String id) {
        ApiCalls.execute("Logística", () -> http.delete().uri("/camiones/{id}", id)
                .retrieve().toBodilessEntity());
    }

    public List<Ruta> rutas() {
        return ApiCalls.execute("Logística", () -> {
            var result = http.get().uri("/rutas").retrieve().body(Ruta[].class);
            return result == null ? List.of() : Arrays.asList(result);
        });
    }

    public UbicacionCamion seguimiento(String rutaId) {
        return ApiCalls.execute("Logística", () -> http.get().uri("/rutas/{id}/seguimiento", rutaId)
                .retrieve().body(UbicacionCamion.class));
    }

    public void recepcion(String rutaId, String entregaId, boolean recibida, String motivo) {
        String action = recibida ? "confirmar-recepcion" : "no-recibida";
        ApiCalls.execute("Logística", () -> http.post()
                .uri("/rutas/{ruta}/entregas/{entrega}/{action}", rutaId, entregaId, action)
                .body(Map.of("motivo", motivo)).retrieve().toBodilessEntity());
    }
}
