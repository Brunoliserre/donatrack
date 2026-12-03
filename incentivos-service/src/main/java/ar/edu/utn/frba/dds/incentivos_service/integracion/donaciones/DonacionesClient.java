package ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones;

import ar.edu.utn.frba.dds.incentivos_service.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.DonacionExternaDTO;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.EstadoDonacion;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    /** Trae todas las donaciones en una sola llamada y las agrupa en memoria por donanteId (evita N+1 en el ranking). */
    public DonacionesPorDonante obtenerTodasLasDonacionesPorDonante() {
        DonacionApiResponse[] respuestas = restClient.get()
                .uri("/donaciones")
                .retrieve()
                .body(DonacionApiResponse[].class);
        if (respuestas == null) {
            return new DonacionesPorDonante(Map.of(), Map.of());
        }
        Map<Long, List<DonacionExternaDTO>> porDonante = new LinkedHashMap<>();
        Map<Long, String> nombres = new LinkedHashMap<>();
        for (DonacionApiResponse r : respuestas) {
            if (r == null || r.donante == null || r.donante.id == null) continue;
            porDonante.computeIfAbsent(r.donante.id, ignored -> new ArrayList<>()).add(mapearAExterna(r));
            if (r.donante.nombreRazonSocial != null && !r.donante.nombreRazonSocial.isBlank()) {
                nombres.putIfAbsent(r.donante.id, r.donante.nombreRazonSocial);
            }
        }
        return new DonacionesPorDonante(porDonante, nombres);
    }

    public record DonacionesPorDonante(Map<Long, List<DonacionExternaDTO>> donaciones, Map<Long, String> nombres) { }

    private DonacionExternaDTO mapearAExterna(DonacionApiResponse respuesta) {
        if (respuesta == null) {
            return null;
        }

        String subcategoria = respuesta.subcategoria != null ? respuesta.subcategoria.nombre : null;

        DonacionExternaDTO donacion = new DonacionExternaDTO(
                respuesta.fechaDeAsignacion,
                respuesta.estadoDonacion(),
                respuesta.cantidad,
                subcategoria,
                respuesta.entidadBeneficiariaDestino
        );
        if (respuesta.subcategoria != null && respuesta.subcategoria.categoria != null) {
            donacion.setCategoria(respuesta.subcategoria.categoria.nombre);
        }
        return donacion;
    }

    /** El nombre o la razón social del donante, para mencionarlo al difundir sus insignias. */
    public String obtenerNombreDonante(Long donanteId) {
        DonanteApiResponse respuesta = restClient.get().uri("/donantes/{id}", donanteId).retrieve()
                .body(DonanteApiResponse.class);
        return respuesta == null ? null : respuesta.nombreRazonSocial;
    }

    /** Por dónde avisarle al donante: el medio que marcó como predeterminado o, si no marcó ninguno, el primero. */
    public Contacto obtenerContacto(Long donanteId) {
        try {
            DonanteApiResponse respuesta = restClient.get().uri("/donantes/{id}", donanteId).retrieve()
                    .body(DonanteApiResponse.class);
            if (respuesta == null || respuesta.mediosContactos == null || respuesta.mediosContactos.isEmpty()) return null;
            MedioContactoApiResponse medio = respuesta.mediosContactos.stream().filter(m -> m.esPredeterminado)
                    .findFirst().orElse(respuesta.mediosContactos.get(0));
            return medio.tipo == null || medio.detalle == null ? null : new Contacto(medio.tipo, medio.detalle);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public record Contacto(String tipo, String detalle) { }

    /**
     * Espejo minimo del JSON que expone GET /donaciones/{id}. Solo se mapean
     * los campos que Incentivos necesita; el resto se ignora.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DonacionApiResponse {
        public java.time.LocalDate fechaDeAsignacion;
        // Donaciones publica el estado como objeto: "estado": {"tipo": "ENTREGADA"}. Antes se leía "estadoActual",
        // que no existe: todas las donaciones quedaban sin estado y ninguna contaba como exitosa.
        public EstadoApiResponse estado;
        public int cantidad;
        public SubcategoriaApiResponse subcategoria;
        public String entidadBeneficiariaDestino;
        public DonanteApiResponse donante;

        EstadoDonacion estadoDonacion() {
            if (estado == null || estado.tipo == null) return null;
            try {
                return EstadoDonacion.valueOf(estado.tipo);
            } catch (IllegalArgumentException desconocido) {
                return null;   // un estado nuevo en donaciones no rompe el perfil
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class EstadoApiResponse {
        public String tipo;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DonanteApiResponse {
        public Long id;
        public String nombreRazonSocial;
        public List<MedioContactoApiResponse> mediosContactos;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class MedioContactoApiResponse {
        public String tipo;
        public String detalle;
        public boolean esPredeterminado;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class SubcategoriaApiResponse {
        public String nombre;
        public CategoriaApiResponse categoria;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class CategoriaApiResponse {
        public String nombre;
    }
}
