package ar.edu.utn.frba.dds.incentivos_service.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/** Servidores falsos: uno hace de /oauth2/token del auth-service y otro de la API destino. */
class ServiceTokenInterceptorTest {
    static final String SECRET = "secret-de-prueba";

    HttpServer auth;
    HttpServer api;
    final AtomicInteger tokenRequests = new AtomicInteger();
    final List<String> tokenAuthorization = new CopyOnWriteArrayList<>();
    final List<String> tokenBodies = new CopyOnWriteArrayList<>();
    final List<String> apiAuthorization = new CopyOnWriteArrayList<>();

    @BeforeEach
    void start() throws IOException {
        auth = server("/oauth2/token", exchange -> {
            tokenRequests.incrementAndGet();
            tokenAuthorization.add(exchange.getRequestHeaders().getFirst("Authorization"));
            tokenBodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            json(exchange, "{\"access_token\":\"tok-1\",\"token_type\":\"Bearer\",\"expires_in\":300,"
                    + "\"scope\":\"donatrack.internal\"}");
        });
        api = server("/", exchange -> {
            apiAuthorization.add(exchange.getRequestHeaders().getFirst("Authorization"));
            json(exchange, "{}");
        });
    }

    @AfterEach
    void stop() {
        auth.stop(0);
        api.stop(0);
    }

    @Test
    void sendsServiceTokenAsBearer() {
        client().get().uri("/donaciones/1").retrieve().toBodilessEntity();

        assertThat(apiAuthorization).containsExactly("Bearer tok-1");
        String basic = Base64.getEncoder().encodeToString(
                ("donatrack-service:" + SECRET).getBytes(StandardCharsets.UTF_8));
        assertThat(tokenAuthorization).containsExactly("Basic " + basic);
        assertThat(tokenBodies.get(0)).contains("grant_type=client_credentials").contains("scope=donatrack.internal");
    }

    @Test
    void reusesTokenWhileItIsStillValid() {
        var client = client();
        client.get().uri("/donaciones/1").retrieve().toBodilessEntity();
        client.get().uri("/donaciones/2").retrieve().toBodilessEntity();

        assertThat(apiAuthorization).containsExactly("Bearer tok-1", "Bearer tok-1");
        assertThat(tokenRequests.get()).isEqualTo(1);
    }

    @Test
    void authServiceDownIsReportedAsNetworkErrorAndNothingIsSent() {
        var client = client();
        auth.stop(0);

        // Debe ser el mismo tipo que ya capturan los clientes con catch (RestClientException).
        assertThatThrownBy(() -> client.get().uri("/donaciones/1").retrieve().toBodilessEntity())
                .isInstanceOf(ResourceAccessException.class);
        assertThat(apiAuthorization).isEmpty();
    }

    private RestClient client() {
        var config = new ServiceTokenConfig();
        var registrations = config.serviceClientRegistrations(
                "http://127.0.0.1:" + auth.getAddress().getPort() + "/oauth2/token", "donatrack-service", SECRET);
        var interceptor = new ServiceTokenInterceptor(config.serviceClientManager(registrations));
        return RestClient.builder().baseUrl("http://127.0.0.1:" + api.getAddress().getPort())
                .requestInterceptor(interceptor).build();
    }

    private static HttpServer server(String path, HttpHandler handler) throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(path, exchange -> {
            handler.handle(exchange);
            exchange.close();
        });
        server.start();
        return server;
    }

    private static void json(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
