package ar.edu.utn.frba.dds.web.clients;

import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Component
public class DonacionesClient {
    private final RestClient http;

    public DonacionesClient(ApiClientFactory factory, @Value("${web.apis.donaciones}") String url) {
        http = factory.create(url);
    }

    public Landing landingPublico() {
        return ApiCalls.execute("Donaciones", () -> http.get().uri("/public/landing")
                .retrieve().body(Landing.class));
    }

    public List<Donacion> donaciones(Long donanteId, String estado, String subcategoria) {
        return ApiCalls.execute("Donaciones", () -> list(http.get().uri(uri -> uri.path("/donaciones")
                .queryParamIfPresent("donanteId", Optional.ofNullable(donanteId))
                .queryParamIfPresent("estado", nonBlank(estado))
                .queryParamIfPresent("subcategoria", nonBlank(subcategoria)).build())
                .retrieve().body(Donacion[].class)));
    }

    public Donacion donacion(long id) {
        return ApiCalls.execute("Donaciones", () -> http.get().uri("/donaciones/{id}", id)
                .retrieve().body(Donacion.class));
    }

    public List<Cambio> historial(long id) {
        return ApiCalls.execute("Donaciones", () -> list(http.get().uri("/donaciones/{id}/historial", id)
                .retrieve().body(Cambio[].class)));
    }

    public List<CategoriaCatalogo> catalogo() {
        return ApiCalls.execute("Donaciones", () -> list(http.get().uri("/categorias")
                .retrieve().body(CategoriaCatalogo[].class)));
    }

    public List<Entidad> entidades() {
        return ApiCalls.execute("Donaciones", () -> list(http.get().uri("/entidades-beneficiarias")
                .retrieve().body(Entidad[].class)));
    }

    public Entidad entidad(long id) {
        return ApiCalls.execute("Donaciones", () -> http.get().uri("/entidades-beneficiarias/{id}", id)
                .retrieve().body(Entidad.class));
    }

    public List<Donante> donantes() {
        return ApiCalls.execute("Donaciones", () -> list(http.get().uri("/donantes")
                .retrieve().body(Donante[].class)));
    }

    public DonanteSelectorPage buscarDonantesParaSelector(String texto, int pagina, int tamano) {
        return ApiCalls.execute("Donaciones", () -> http.get().uri(uri -> uri.path("/donantes/selector")
                .queryParam("texto", texto).queryParam("pagina", pagina).queryParam("tamano", tamano).build())
                .retrieve().body(DonanteSelectorPage.class));
    }

    /** Devuelve el donante creado (con su id), para seguir con la carga de su donación. */
    public Donante registrarDonante(long adminId, Object request) {
        return ApiCalls.execute("Donaciones", () -> http.post().uri("/administradores/{id}/registrar-donante", adminId)
                .body(request).retrieve().body(Donante.class));
    }

    /** Devuelve las donaciones en que el sistema separó la carga (una por subcategoría y vencimiento). */
    public List<Donacion> cargar(long adminId, long donanteId, Object request) {
        return ApiCalls.execute("Donaciones", () -> list(http.post()
                .uri("/administradores/{id}/carga-donacion/{donanteId}", adminId, donanteId)
                .body(request).retrieve().body(Donacion[].class)));
    }

    public void cambiarEstado(long id, String accion, String justificacion) {
        post("/donaciones/{id}/{accion}", Map.of("justificacion", justificacion), id, accion);
    }

    public Ranking ejecutarMatchmaking(long id) {
        return ApiCalls.execute("Donaciones", () -> http.post()
                .uri("/donaciones/{id}/ejecutar-matchmaking", id).retrieve().body(Ranking.class));
    }

    public Ranking ranking(long id) {
        return ApiCalls.execute("Donaciones", () -> http.get().uri("/donaciones/{id}/ranking", id)
                .retrieve().body(Ranking.class));
    }

    public void asignar(long id, long necesidadId) {
        post("/donaciones/{id}/confirmar-asignacion/{necesidadId}", Map.of(), id, necesidadId);
    }

    public void crearNecesidad(long entidadId, String tipo, Object request) {
        post("/necesidades/entidad/{id}/{tipo}", request, entidadId, tipo);
    }

    public void eliminarNecesidad(long id) {
        ApiCalls.execute("Donaciones", () -> http.delete().uri("/necesidades/{id}", id)
                .retrieve().toBodilessEntity());
    }

    public ImportJob iniciarImportacion(long adminId, byte[] contenido, String nombreArchivo) {
        ByteArrayResource archivo = new ByteArrayResource(contenido) {
            @Override
            public String getFilename() {
                return nombreArchivo;
            }
        };
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDisposition(ContentDisposition.formData()
                .name("archivo")
                .filename(nombreArchivo)
                .build());
        MultiValueMap<String, HttpEntity<?>> partes = new LinkedMultiValueMap<>();
        partes.add("archivo", new HttpEntity<>(archivo, headers));
        return ApiCalls.execute("Donaciones", () -> http.post()
                .uri("/administradores/{id}/importar-donantes", adminId)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .retrieve().body(ImportJob.class));
    }

    public ImportJob estadoImportacion(long adminId, UUID jobId) {
        return ApiCalls.execute("Donaciones", () -> http.get()
                .uri("/administradores/{id}/importar-donantes/{jobId}", adminId, jobId)
                .retrieve().body(ImportJob.class));
    }

    private void post(String path, Object body, Object... variables) {
        ApiCalls.execute("Donaciones", () -> http.post().uri(path, variables).body(body)
                .retrieve().toBodilessEntity());
    }

    private static Optional<String> nonBlank(String value) {
        return Optional.ofNullable(value).filter(v -> !v.isBlank());
    }

    private static <T> List<T> list(T[] values) {
        return values == null ? List.of() : Arrays.asList(values);
    }
}
