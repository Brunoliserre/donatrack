package ar.edu.utn.frba.dds.incentivos_service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.GeneradorImagenSimple;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.PublicadorSimple;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class PublicadorSimpleTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void enviaWebhookConMensajeYEmbedCuandoEstaConfigurado() throws Exception {
        AtomicReference<String> metodo = new AtomicReference<>();
        AtomicReference<String> cuerpo = new AtomicReference<>();
        AtomicInteger estado = new AtomicInteger(204);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/webhook", exchange -> {
            metodo.set(exchange.getRequestMethod());
            cuerpo.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(estado.get(), -1);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/webhook";
            PublicadorSimple publicador = new PublicadorSimple(url,
                    HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
            Insignia insignia = new Insignia("Solidario", "Primera donación entregada", "img.png",
                    new GeneradorImagenSimple(), publicador);

            insignia.publicar("Ana");

            assertEquals("POST", metodo.get());
            JsonNode payload = JSON.readTree(cuerpo.get());
            assertTrue(payload.get("content").asText().contains("Ana"));
            assertTrue(payload.get("content").asText().contains("Solidario"));
            assertEquals("Solidario", payload.get("embeds").get(0).get("title").asText());
            assertEquals("Primera donación entregada", payload.get("embeds").get(0).get("description").asText());

            estado.set(500);
            assertDoesNotThrow(() -> insignia.publicar("Ana"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void sinWebhookOConErrorDeRedNoLanzaExcepcion() {
        PublicadorSimple sinUrl = new PublicadorSimple("", HttpClient.newHttpClient());
        assertDoesNotThrow(() -> sinUrl.publicar("Solidario", "Desc", "Texto", "img.png", "Ana"));

        PublicadorSimple urlCaida = new PublicadorSimple("http://127.0.0.1:1/webhook",
                HttpClient.newBuilder().connectTimeout(Duration.ofMillis(500)).build());
        assertDoesNotThrow(() -> urlCaida.publicar("Solidario", "Desc", "Texto", "img.png", "Ana"));
    }
}
