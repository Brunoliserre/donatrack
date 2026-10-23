package ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones;

import ar.edu.utn.frba.dds.incentivos_service.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.DonacionExternaDTO;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.EstadoDonacion;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;

/**
 * Unico punto de contacto con el Servicio de Donaciones: consume su API REST
 * y traduce la respuesta al modelo propio de Incentivos (DonacionExternaDTO),
 * evitando cualquier dependencia en tiempo de compilacion con ese servicio.
 */
@Component
public class DonacionesClient {

    private final RestClient restClient;

    public DonacionesClient(@Value("${donaciones.service.url}") String baseUrl, ServiceTokenInterceptor token) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestInterceptor(token).build();
    }

    public DonacionExternaDTO obtenerDonacion(Long id) {
        DonacionApiResponse respuesta = restClient.get()
                .uri("/donaciones/{id}", id)
                .retrieve()
                .body(DonacionApiResponse.class);

        return mapearAExterna(respuesta);
    }

    public List<DonacionExternaDTO> obtenerDonacionesDeDonante(Long donanteId) {
        DonacionApiResponse[] respuestas = restClient.get()
                .uri("/donaciones?donanteId={id}", donanteId)
                .retrieve()
                .body(DonacionApiResponse[].class);

        if (respuestas == null) {
            return List.of();
        }
        return Arrays.stream(respuestas)
                .map(this::mapearAExterna)
                .toList();
    }

    /** Los ids de todos los donantes registrados: el ranking tiene que incluirlos aunque nadie haya consultado su perfil. */
    public List<Long> obtenerIdsDeDonantes() {
        DonanteApiResponse[] respuestas = restClient.get().uri("/donantes").retrieve().body(DonanteApiResponse[].class);
        return respuestas == null ? List.of() : Arrays.stream(respuestas).map(d -> d.id).toList();
    }

    private DonacionExternaDTO mapearAExterna(DonacionApiResponse respuesta) {
        if (respuesta == null) {
            return null;
        }

        String subcategoria = respuesta.subcategoria != null ? respuesta.subcategoria.nombre : null;

        return new DonacionExternaDTO(
                respuesta.fechaDeAsignacion,
                respuesta.estadoActual,
                respuesta.cantidad,
                subcategoria,
                respuesta.entidadBeneficiariaDestino
        );
    }

    /**
     * Espejo minimo del JSON que expone GET /donaciones/{id}. Solo se mapean
     * los campos que Incentivos necesita; el resto se ignora.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DonacionApiResponse {
        public java.time.LocalDate fechaDeAsignacion;
        public EstadoDonacion estadoActual;
        public int cantidad;
        public SubcategoriaApiResponse subcategoria;
        public String entidadBeneficiariaDestino;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DonanteApiResponse {
        public Long id;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class SubcategoriaApiResponse {
        public String nombre;
    }
}
