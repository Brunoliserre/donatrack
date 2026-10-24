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

    /** Si el camión trae GPS, la respuesta incluye la clave del dispositivo (la única vez que se ve). */
    public Camion crearCamion(Object body) {
        return ApiCalls.execute("Logística", () -> http.post().uri("/camiones").body(body)
                .retrieve().body(Camion.class));
    }

    public Camion camion(String id) {
        return ApiCalls.execute("Logística", () -> http.get().uri("/camiones/{id}", id)
                .retrieve().body(Camion.class));
    }

    /** Si cambia el GPS, la respuesta incluye la clave del dispositivo nuevo (la única vez que se ve). */
    public Camion actualizarCamion(String id, Object body) {
        return ApiCalls.execute("Logística", () -> http.put().uri("/camiones/{id}", id).body(body)
                .retrieve().body(Camion.class));
    }

    /** Genera una clave nueva para el GPS del camión; la anterior deja de valer. */
    public Camion regenerarClaveGps(String id) {
        return ApiCalls.execute("Logística", () -> http.post().uri("/camiones/{id}/dispositivo-gps/clave", id)
                .retrieve().body(Camion.class));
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

    /** Lo inicia el chofer: logística registra quién fue a partir de su token. */
    public void iniciarRuta(String rutaId) {
        ApiCalls.execute("Logística", () -> http.post().uri("/rutas/{id}/iniciar", rutaId)
                .body(Map.of()).retrieve().toBodilessEntity());
    }

    /** Lo mismo que el proceso nocturno: las donaciones asignadas sin ruta, con todos los camiones. */
    public PlanificacionPedida planificarAhora() {
        return ApiCalls.execute("Logística", () -> http.post().uri("/planificaciones/ahora")
                .body(Map.of()).retrieve().body(PlanificacionPedida.class));
    }

    public List<Chofer> choferes() {
        return ApiCalls.execute("Logística", () -> {
            var result = http.get().uri("/choferes").retrieve().body(Chofer[].class);
            return result == null ? List.of() : Arrays.asList(result);
        });
    }

    /** El chofer que tiene la sesión, con su camión. */
    public Chofer miChofer() {
        return ApiCalls.execute("Logística", () -> http.get().uri("/choferes/yo").retrieve().body(Chofer.class));
    }

    public void asignarCamionAChofer(long choferId, String camionId) {
        ApiCalls.execute("Logística", () -> http.put().uri("/choferes/{id}/camion", choferId)
                .body(Map.of("camionId", camionId == null ? "" : camionId)).retrieve().toBodilessEntity());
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
