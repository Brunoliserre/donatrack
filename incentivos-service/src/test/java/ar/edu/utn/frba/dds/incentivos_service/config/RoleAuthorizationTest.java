package ar.edu.utn.frba.dds.incentivos_service.config;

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
    @EnableAutoConfiguration(excludeName = "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration")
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
            new Rule("GET", "/donantes/1/metricas", "ADMIN", "DONANTE"),
            new Rule("GET", "/donantes/1/misiones", "ADMIN", "DONANTE"),
            new Rule("GET", "/donantes/1/insignias", "ADMIN", "DONANTE"),
            new Rule("GET", "/donantes/1/misiones/estado", "ADMIN", "DONANTE"),
            new Rule("PATCH", "/donantes/1/insignias/5", "ADMIN", "DONANTE"),
            new Rule("GET", "/rankings/mensual", "ADMIN"),
            new Rule("GET", "/metricas/globales", "ADMIN"),
            new Rule("POST", "/rankings/mensual/cierres", "ADMIN"),
            new Rule("GET", "/rankings/mensual/destacados", "ADMIN", "DONANTE", "ENTIDAD", "SERVICE"),
            new Rule("POST", "/donantes/1/metricas", "ADMIN"),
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

    /** Propiedad: el id de la ruta tiene que ser el del token. Los ids de otros dan 403, aunque el rol sea el correcto. */
    @Test
    void donorOnlySeesItsOwnIncentives() throws Exception {
        for (String recurso : List.of("metricas", "misiones", "insignias")) {
            String propio = tokens.token("DONANTE", "7");
            assertNotEquals(403, status("GET", "/donantes/7/" + recurso, propio), "propio " + recurso);
            assertEquals(403, status("GET", "/donantes/8/" + recurso, propio), "ajeno " + recurso);
        }
    }

    @Test
    void donorOnlyChangesTheVisibilityOfItsOwnBadges() throws Exception {
        String propio = tokens.token("DONANTE", "7");
        assertNotEquals(403, status("PATCH", "/donantes/7/insignias/1", propio));
        assertEquals(403, status("PATCH", "/donantes/8/insignias/1", propio));
        assertEquals(403, status("PATCH", "/donantes/7/insignias/1", tokens.token("ENTIDAD", "7")));
    }

    @Test
    void theMonthlyPodiumIsPublicButTheFullRankingIsNot() throws Exception {
        assertNotEquals(401, status("GET", "/rankings/mensual/destacados", null));
        assertNotEquals(403, status("GET", "/rankings/mensual/destacados", null));
        assertEquals(401, status("GET", "/rankings/mensual", null));
        assertEquals(401, status("GET", "/metricas/globales", null));
    }

    @Test
    void adminSeesAnyDonorsIncentives() throws Exception {
        assertNotEquals(403, status("GET", "/donantes/8/metricas", tokens.token("ADMIN", "1")));
    }

    @Test
    void donorWithoutBusinessIdOrWithNonNumericIdIsForbidden() throws Exception {
        assertEquals(403, status("GET", "/donantes/7/metricas", tokens.token("DONANTE", null)));
        assertEquals(403, status("GET", "/donantes/abc/metricas", tokens.token("DONANTE", "7")));
        assertEquals(403, status("GET", "/donantes/7/metricas", tokens.token("DONANTE", "no-es-un-numero")));
    }

    @Test
    void entityCannotSeeDonorIncentivesEvenWithTheSameId() throws Exception {
        assertEquals(403, status("GET", "/donantes/7/metricas", tokens.token("ENTIDAD", "7")));
    }

    @Test
    void tokenWithoutRoleIsForbiddenEverywhere() throws Exception {
        for (Rule rule : RULES) {
            if (rule.path().equals("/rankings/mensual/destacados")) continue;   // público
            assertEquals(403, status(rule.method(), rule.path(), tokens.token(null)),
                    rule.method() + " " + rule.path() + " sin rol");
        }
    }

    @Test
    void swaggerStaysPublic() throws Exception {
        assertNotEquals(401, status("GET", "/v3/api-docs", null));
        assertNotEquals(403, status("GET", "/v3/api-docs", null));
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
