package ar.edu.utn.frba.dds.logistica.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Qué rol puede llamar a qué. No hay controllers en este contexto: si la regla autoriza, el servidor
 * responde 404 (no hay handler); si no autoriza, 403. Cada fila prueba una regla para los cuatro roles.
 */
@SpringBootTest(classes = RoleAuthorizationTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RoleAuthorizationTest {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(excludeName = {
            "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration"
    })
    @Import(ResourceServerConfig.class)
    static class TestConfig {
    }

    static final TestTokens tokens = new TestTokens();
    static final List<String> ROLES = List.of("ADMIN", "DONANTE", "ENTIDAD", "SERVICE");

    @DynamicPropertySource
    static void auth(DynamicPropertyRegistry registry) {
        registry.add("auth.jwk-set-uri", tokens::jwkSetUri);
    }

    @AfterAll
    static void stop() { tokens.stop(); }

    @LocalServerPort int port;

    record Rule(String method, String path, String... allowed) { }

    static final List<Rule> RULES = List.of(
            new Rule("GET", "/rutas", "ADMIN", "DONANTE", "ENTIDAD"),
            new Rule("GET", "/rutas/1", "ADMIN", "DONANTE", "ENTIDAD"),
            new Rule("POST", "/rutas", "ADMIN"),
            new Rule("PUT", "/rutas/1", "ADMIN"),
            new Rule("POST", "/rutas/1/iniciar", "ADMIN"),
            new Rule("DELETE", "/rutas/1", "ADMIN"),
            new Rule("POST", "/rutas/1/entregas/2/confirmar-recepcion", "ADMIN", "ENTIDAD"),
            new Rule("POST", "/rutas/1/entregas/2/no-recibida", "ADMIN", "ENTIDAD"),
            new Rule("POST", "/planificaciones", "ADMIN"),
            new Rule("GET", "/planificaciones/abc", "ADMIN"),
            new Rule("GET", "/camiones", "ADMIN"),
            new Rule("GET", "/camiones/1", "ADMIN"),
            new Rule("POST", "/camiones", "ADMIN"),
            new Rule("PUT", "/camiones/1", "ADMIN"),
            new Rule("DELETE", "/camiones/1", "ADMIN"),
            new Rule("GET", "/ruta-que-no-esta-en-la-matriz", "ADMIN"));

    @TestFactory
    Stream<DynamicTest> eachRuleAllowsOnlyItsRoles() {
        return RULES.stream().flatMap(rule -> ROLES.stream().map(role -> {
            boolean allowed = Set.of(rule.allowed()).contains(role);
            return dynamicTest(rule.method() + " " + rule.path() + " como " + role
                    + (allowed ? " -> permitido" : " -> 403"), () -> {
                int status = status(rule.method(), rule.path(), tokens.token(role));
                if (allowed) {
                    assertNotEquals(403, status, "debería estar permitido");
                    assertNotEquals(401, status, "el token es válido");
                } else {
                    assertEquals(403, status, "debería estar prohibido");
                }
            });
        }));
    }

    @Test
    void tokenWithoutRoleIsForbiddenEverywhere() throws Exception {
        for (Rule rule : RULES) {
            assertEquals(403, status(rule.method(), rule.path(), tokens.token(null)),
                    rule.method() + " " + rule.path() + " sin rol");
        }
    }

    @Test
    void swaggerStaysPublic() throws Exception {
        assertNotEquals(401, status("GET", "/v3/api-docs", null));
        assertNotEquals(403, status("GET", "/v3/api-docs", null));
    }

    @Test
    void webhookAndGpsStayOpenUntilTheyGetTheirOwnAuthentication() throws Exception {
        // Transitorio: el planificador externo y los camiones no pueden presentar un JWT de persona.
        // Cuando tengan su autenticación propia, este test debe cambiar junto con ResourceServerConfig.
        for (String path : List.of("/webhook", "/gps/reportes")) {
            assertNotEquals(401, status("POST", path, null), path);
            assertNotEquals(403, status("POST", path, null), path);
        }
    }

    private int status(String method, String path, String bearer) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, method.equals("GET") || method.equals("DELETE") ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString("{}"))
                .header("Content-Type", "application/json");
        if (bearer != null) request.header("Authorization", "Bearer " + bearer);
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }
}
