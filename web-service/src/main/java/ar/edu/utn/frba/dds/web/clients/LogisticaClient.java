package ar.edu.utn.frba.dds.web.clients;

import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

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

    public List<Foto> cargarFotos(String rutaId, String entregaId, List<MultipartFile> fotos) {
        MultiValueMap<String, HttpEntity<?>> partes = new LinkedMultiValueMap<>();
        for (MultipartFile foto : fotos) {
            ByteArrayResource contenido;
            try { contenido = new ByteArrayResource(foto.getBytes()) { @Override public String getFilename() { return foto.getOriginalFilename(); } }; }
            catch (java.io.IOException exception) { throw new IllegalArgumentException("No se pudo leer una de las fotos seleccionadas.", exception); }
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(foto.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : foto.getContentType()));
            headers.setContentDisposition(ContentDisposition.formData().name("fotos").filename(foto.getOriginalFilename() == null ? "foto" : foto.getOriginalFilename()).build());
            partes.add("fotos", new HttpEntity<>(contenido, headers));
        }
        return ApiCalls.execute("Logística", () -> {
            Foto[] resultado = http.post().uri("/rutas/{ruta}/entregas/{entrega}/fotos", rutaId, entregaId).contentType(MediaType.MULTIPART_FORM_DATA).body(partes).retrieve().body(Foto[].class);
            return resultado == null ? List.of() : Arrays.asList(resultado);
        });
    }

    public void publicarFoto(String rutaId, String entregaId, String fotoId, boolean publicada) {
        ApiCalls.execute("Logística", () -> http.patch().uri("/rutas/{ruta}/entregas/{entrega}/fotos/{foto}/publicacion", rutaId, entregaId, fotoId).body(Map.of("publicada", publicada)).retrieve().toBodilessEntity());
    }

    public List<GaleriaItem> galeria(int limit) {
        return ApiCalls.execute("Logística", () -> {
            GaleriaItem[] resultado = http.get().uri(uri -> uri.path("/public/galeria").queryParam("limit", limit).build()).retrieve().body(GaleriaItem[].class);
            return resultado == null ? List.of() : Arrays.asList(resultado);
        });
    }

    public Imagen descargarFoto(String fotoId) {
        return ApiCalls.execute("Logística", () -> {
            var respuesta = http.get().uri("/public/fotos/{id}", fotoId).retrieve().toEntity(byte[].class);
            return new Imagen(respuesta.getBody() == null ? new byte[0] : respuesta.getBody(), respuesta.getHeaders().getContentType());
        });
    }

    public record Imagen(byte[] contenido, MediaType contentType) { }
}
