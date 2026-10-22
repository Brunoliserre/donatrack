package ar.edu.utn.frba.dds.logistica.integraciones;

import ar.edu.utn.frba.dds.logistica.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Único punto de contacto con el Servicio de Donaciones.
 * Obtiene donaciones asignadas para planificar y actualiza sus estados.
 */
@Component
public class DonacionesClient {

    private final RestClient restClient;

    public DonacionesClient(@Value("${donaciones.service.url}") String baseUrl, ServiceTokenInterceptor token) {
        // Con timeouts: sin ellos un donaciones caído deja colgado el hilo del pedido hasta que el sistema se rinde (~40 s).
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).requestInterceptor(token).build();
    }

    public List<DonacionLogisticaDTO> obtenerDonacionesAsignadas() {
        try {
            DonacionResponse[] respuestas = restClient.get()
                    .uri("/donaciones?estado=ASIGNACION_REALIZADA")
                    .retrieve()
                    .body(DonacionResponse[].class);

            if (respuestas == null) return List.of();
            return Arrays.stream(respuestas)
                    .map(this::mapearALogisticaDTO)
                    .toList();
        } catch (RestClientException e) {
            System.err.println("[DonacionesClient] Error al obtener donaciones asignadas: " + e.getMessage());
            return List.of();
        }
    }

    /**
     * Ids de las donaciones de un donante. A diferencia del resto de los métodos no traga los errores: quien lo usa
     * para decidir qué puede ver una persona tiene que poder negar el acceso si no se pudo averiguar.
     */
    public Set<String> idsDeDonacionesDelDonante(long donanteId) {
        DonacionResponse[] respuestas = restClient.get()
                .uri("/donaciones?donanteId={id}", donanteId)
                .retrieve()
                .body(DonacionResponse[].class);
        if (respuestas == null) return Set.of();
        return Arrays.stream(respuestas).filter(r -> r.id != null).map(r -> String.valueOf(r.id)).collect(Collectors.toSet());
    }

    public InfoNotificacionDonacion obtenerInfoNotificacion(String donacionId) {
        try {
            DonacionResponse respuesta = restClient.get()
                    .uri("/donaciones/{id}", donacionId)
                    .retrieve()
                    .body(DonacionResponse.class);
            if (respuesta == null) return null;
            return new InfoNotificacionDonacion(
                    respuesta.id,
                    respuesta.donante != null ? respuesta.donante.mediosContactos : List.of(),
                    respuesta.entidadBeneficiariaDestino
            );
        } catch (RestClientException e) {
            System.err.println("[DonacionesClient] Error al obtener info para notificacion [" + donacionId + "]: " + e.getMessage());
            return null;
        }
    }

    public void marcarListaParaEntregar(String donacionId) {
        llamarPost("/donaciones/" + donacionId + "/lista-para-entregar", null);
    }

    public void marcarEnTraslado(String donacionId) {
        llamarPost("/donaciones/" + donacionId + "/iniciar-traslado", null);
    }

    public void confirmarEntrega(String donacionId) {
        llamarPost("/donaciones/" + donacionId + "/confirmar-entrega", null);
    }

    public void reportarEntregaFallida(String donacionId, String justificacion) {
        llamarPost(
                "/donaciones/" + donacionId + "/reportar-entrega-fallida",
                Map.of("justificacion", justificacion != null ? justificacion : "")
        );
    }

    private void llamarPost(String uri, Object body) {
        try {
            var spec = restClient.post().uri(uri);
            if (body != null) {
                spec.body(body);
            }
            spec.retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            System.err.println("[DonacionesClient] Error al llamar POST " + uri + ": " + e.getMessage());
        }
    }

    private DonacionLogisticaDTO mapearALogisticaDTO(DonacionResponse r) {
        return new DonacionLogisticaDTO(
                String.valueOf(r.id),
                r.entidadBeneficiariaDestino != null ? r.entidadBeneficiariaDestino : "",
                0.0, 0.0,
                0.0, 0.0,
                r.entidadBeneficiariaDestino != null ? r.entidadBeneficiariaDestino : "",
                String.valueOf(r.id)
        );
    }

    // --- DTO interno para notificaciones ---

    public record InfoNotificacionDonacion(
            Long donacionId,
            List<MedioContactoResponse> mediosContacto,
            String nombreEntidad
    ) {
        public String primerDetalle() {
            if (mediosContacto == null || mediosContacto.isEmpty()) return null;
            return mediosContacto.get(0).detalle;
        }

        public String primerTipo() {
            if (mediosContacto == null || mediosContacto.isEmpty()) return null;
            return mediosContacto.get(0).tipo;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DonacionResponse {
        public Long id;
        public DonanteResponse donante;
        public String entidadBeneficiariaDestino;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DonanteResponse {
        public List<MedioContactoResponse> mediosContactos;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MedioContactoResponse {
        public String tipo;
        public String detalle;
    }
}
