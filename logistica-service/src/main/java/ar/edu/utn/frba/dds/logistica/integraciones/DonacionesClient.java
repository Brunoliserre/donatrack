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

    // Peso y volumen por unidad cuando la carga no los informa: el planificador exige valores mayores a cero.
    @Value("${planificador.estimacion.peso-kg-por-unidad:1.0}")
    private double pesoEstimadoPorUnidad = 1.0;
    @Value("${planificador.estimacion.volumen-m3-por-unidad:0.02}")
    private double volumenEstimadoPorUnidad = 0.02;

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
                    respuesta.donante != null ? respuesta.donante.id : null,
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

    /**
     * A diferencia de los demás avisos, este no puede perderse: si donaciones no lo registra, la entrega queda
     * "Confirmación pendiente" y la entidad puede reintentar (ver RutaService.confirmarRecepcion).
     */
    public void confirmarEntrega(String donacionId) {
        try {
            restClient.post().uri("/donaciones/" + donacionId + "/confirmar-entrega").retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new DonacionesNoDisponibleException(
                    "La recepción quedó registrada, pero no se pudo confirmar la donación. Reintentá en unos minutos.", e);
        }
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

    /**
     * La donación como entrega para el planificador: adónde va (dirección y ubicación de la entidad) y cuánto ocupa.
     * Sin ubicación, latitud y longitud quedan en null y quien planifica la deja afuera. Sin peso o volumen cargados se
     * estiman por la cantidad de unidades.
     */
    DonacionLogisticaDTO mapearALogisticaDTO(DonacionResponse r) {
        EntidadDestinoResponse destino = r.entidadDestino;
        int unidades = r.cantidad == null || r.cantidad <= 0 ? 1 : r.cantidad;
        double peso = r.pesoTotalKg != null && r.pesoTotalKg > 0 ? r.pesoTotalKg : unidades * pesoEstimadoPorUnidad;
        double volumen = r.volumenTotalM3 != null && r.volumenTotalM3 > 0 ? r.volumenTotalM3 : unidades * volumenEstimadoPorUnidad;
        String nombre = destino != null && destino.razonSocial != null ? destino.razonSocial
                : r.entidadBeneficiariaDestino != null ? r.entidadBeneficiariaDestino : "";
        return new DonacionLogisticaDTO(
                String.valueOf(r.id),
                destino != null && destino.direccion != null ? destino.direccion : "",
                destino != null ? destino.latitud : null,
                destino != null ? destino.longitud : null,
                peso, volumen,
                nombre,
                destino != null && destino.id != null ? String.valueOf(destino.id) : null
        );
    }

    // --- DTO interno para notificaciones ---

    public record InfoNotificacionDonacion(
            Long donacionId,
            Long donanteId,
            List<MedioContactoResponse> mediosContacto,
            String nombreEntidad
    ) {
        /** El medio por el que el donante eligió que le avisen; si no marcó ninguno, el primero. */
        private MedioContactoResponse medio() {
            if (mediosContacto == null || mediosContacto.isEmpty()) return null;
            return mediosContacto.stream().filter(m -> m.esPredeterminado).findFirst().orElse(mediosContacto.get(0));
        }

        public String primerDetalle() {
            MedioContactoResponse medio = medio();
            return medio == null ? null : medio.detalle;
        }

        public String primerTipo() {
            MedioContactoResponse medio = medio();
            return medio == null ? null : medio.tipo;
        }

        /** A quién se le muestra en la campanita (rol e id de su cuenta, como los lee notificaciones del token). */
        public String usuarioId() {
            return donanteId == null ? null : "DONANTE:" + donanteId;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class DonacionResponse {
        public Long id;
        public DonanteResponse donante;
        public String entidadBeneficiariaDestino;
        public Integer cantidad;
        public Double pesoTotalKg;
        public Double volumenTotalM3;
        public EntidadDestinoResponse entidadDestino;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class EntidadDestinoResponse {
        public Long id;
        public String razonSocial;
        public String direccion;
        public Double latitud;
        public Double longitud;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DonanteResponse {
        public Long id;
        public List<MedioContactoResponse> mediosContactos;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MedioContactoResponse {
        public String tipo;
        public String detalle;
        public boolean esPredeterminado;
    }
}
