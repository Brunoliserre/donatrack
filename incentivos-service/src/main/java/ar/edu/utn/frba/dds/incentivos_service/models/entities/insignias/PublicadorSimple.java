package ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Difunde logros en un canal de Discord vía Webhook cuando {@code DISCORD_WEBHOOK_URL} está configurada.
 * Si la variable está vacía o la llamada HTTP falla, registra la difusión en el log sin lanzar excepciones.
 */
public class PublicadorSimple implements Publicador {

    private static final Logger log = LoggerFactory.getLogger(PublicadorSimple.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(3);
    private static final int COLOR_VERDE = 3066993;
    private static final ObjectMapper JSON = new ObjectMapper();

    private final String webhookUrl;
    private final HttpClient http;

    public PublicadorSimple() {
        this(System.getenv("DISCORD_WEBHOOK_URL"),
                HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
    }

    public PublicadorSimple(String webhookUrl, HttpClient http) {
        this.webhookUrl = webhookUrl == null ? "" : webhookUrl.trim();
        this.http = http;
    }

    @Override
    public void publicar(String texto, String imagen, String nombreUsuario) {
        publicar(null, null, texto, imagen, nombreUsuario);
    }

    @Override
    public void publicar(String tituloInsignia, String descripcionInsignia, String texto, String imagen, String nombreUsuario) {
        log.info("[Difusión Social] Usuario: {} | Imagen: {} | Texto: {}", nombreUsuario, imagen, texto);
        if (webhookUrl.isEmpty()) return;

        try {
            String body = JSON.writeValueAsString(armarPayload(tituloInsignia, descripcionInsignia, texto));
            HttpRequest request = HttpRequest.newBuilder(URI.create(webhookUrl))
                    .timeout(TIMEOUT)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                log.warn("Discord devolvió estado {} al publicar el logro.", response.statusCode());
            } else {
                log.info("[Discord] Logro publicado correctamente (status {}).", response.statusCode());
            }
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("No se pudo publicar el logro en Discord ({}): {}", e.getClass().getSimpleName(), e.getMessage());
        }
    }

    private static Map<String, Object> armarPayload(String tituloInsignia, String descripcionInsignia, String texto) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("content", texto);
        String titulo = (tituloInsignia != null && !tituloInsignia.isBlank()) ? tituloInsignia : "Nuevo logro en DonaTrack";
        Map<String, Object> embed = new LinkedHashMap<>();
        embed.put("title", titulo);
        if (descripcionInsignia != null && !descripcionInsignia.isBlank()) {
            embed.put("description", descripcionInsignia);
        }
        embed.put("color", COLOR_VERDE);
        payload.put("embeds", List.of(embed));
        return payload;
    }
}
