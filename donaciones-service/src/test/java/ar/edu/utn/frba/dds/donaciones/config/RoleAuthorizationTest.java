package ar.edu.utn.frba.dds.donaciones.config;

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
    @EnableAutoConfiguration(excludeName = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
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
            // donaciones
            new Rule("GET", "/donaciones", "ADMIN", "DONANTE", "ENTIDAD", "SERVICE"),
            new Rule("GET", "/donaciones/1", "ADMIN", "DONANTE", "ENTIDAD", "SERVICE"),
            new Rule("GET", "/donaciones/1/historial", "ADMIN", "DONANTE", "ENTIDAD", "SERVICE"),
            new Rule("GET", "/donaciones/1/ranking", "ADMIN"),
            new Rule("PUT", "/donaciones/1", "ADMIN"),
            new Rule("POST", "/donaciones/1/lista-para-entregar", "ADMIN", "SERVICE"),
            new Rule("POST", "/donaciones/1/iniciar-traslado", "ADMIN", "SERVICE"),
            new Rule("POST", "/donaciones/1/confirmar-entrega", "ADMIN", "SERVICE"),
            new Rule("POST", "/donaciones/1/reportar-entrega-fallida", "ADMIN", "SERVICE"),
            new Rule("POST", "/donaciones/1/marcar-vencida", "ADMIN"),
            new Rule("POST", "/donaciones/1/ejecutar-matchmaking", "ADMIN"),
            new Rule("POST", "/donaciones/1/confirmar-asignacion/2", "ADMIN"),
            // administradores
            new Rule("GET", "/administradores", "ADMIN"),
            new Rule("GET", "/administradores/1", "ADMIN"),
            new Rule("POST", "/administradores", "ADMIN"),
            new Rule("DELETE", "/administradores/1", "ADMIN"),
            new Rule("POST", "/administradores/1/registrar-donante", "ADMIN"),
            new Rule("POST", "/administradores/1/carga-donacion/2", "ADMIN"),
            new Rule("POST", "/administradores/1/importar-donantes", "ADMIN"),
            new Rule("GET", "/administradores/1/importar-donantes/1", "ADMIN"),
            new Rule("POST", "/administradores/1/marcar-vencida/2", "ADMIN"),
            // donantes
            new Rule("GET", "/donantes", "ADMIN", "SERVICE"),
            new Rule("GET", "/donantes/selector?texto=ana", "ADMIN", "SERVICE"),
            new Rule("GET", "/donantes/1", "ADMIN", "SERVICE"),
            new Rule("POST", "/donantes", "SERVICE"),
            new Rule("PUT", "/donantes/1", "ADMIN"),
            new Rule("DELETE", "/donantes/1", "ADMIN"),
            new Rule("POST", "/donantes/1/carga", "ADMIN"),
            new Rule("POST", "/donantes/verificar-inactivos", "ADMIN"),
            // entidades beneficiarias
            new Rule("GET", "/entidades-beneficiarias", "ADMIN", "DONANTE", "ENTIDAD", "SERVICE"),
            new Rule("GET", "/entidades-beneficiarias/1", "ADMIN", "DONANTE", "ENTIDAD", "SERVICE"),
            new Rule("POST", "/entidades-beneficiarias", "SERVICE"),
            new Rule("PUT", "/entidades-beneficiarias/1", "ADMIN"),
            new Rule("DELETE", "/entidades-beneficiarias/1", "ADMIN"),
            // necesidades
            new Rule("GET", "/categorias", "ADMIN", "DONANTE", "ENTIDAD"),
            new Rule("GET", "/necesidades", "ADMIN", "DONANTE", "ENTIDAD"),
            new Rule("GET", "/necesidades/1", "ADMIN", "DONANTE", "ENTIDAD"),
            new Rule("POST", "/necesidades/entidad/1/extraordinaria", "ADMIN", "ENTIDAD"),
            new Rule("POST", "/necesidades/entidad/1/recurrente", "ADMIN", "ENTIDAD"),
            new Rule("PUT", "/necesidades/1/extraordinaria", "ADMIN", "ENTIDAD"),
            new Rule("PUT", "/necesidades/1/recurrente", "ADMIN", "ENTIDAD"),
            new Rule("DELETE", "/necesidades/1", "ADMIN", "ENTIDAD"),
            // lo que no está listado es solo de administración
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
    void entityOnlyCreatesNeedsForItself() throws Exception {
        for (String tipo : List.of("extraordinaria", "recurrente")) {
            String propia = tokens.token("ENTIDAD", "7");
            assertNotEquals(403, status("POST", "/necesidades/entidad/7/" + tipo, propia), "propia " + tipo);
            assertEquals(403, status("POST", "/necesidades/entidad/8/" + tipo, propia), "ajena " + tipo);
        }
    }

    @Test
    void adminCreatesNeedsForAnyEntityAndDonorNever() throws Exception {
        assertNotEquals(403, status("POST", "/necesidades/entidad/8/extraordinaria", tokens.token("ADMIN", "1")));
        assertEquals(403, status("POST", "/necesidades/entidad/7/extraordinaria", tokens.token("DONANTE", "7")));
    }

    @Test
    void adminOnlyActsAsItself() throws Exception {
        for (String accion : List.of("registrar-donante", "carga-donacion/9", "importar-donantes", "marcar-vencida/9")) {
            assertNotEquals(403, status("POST", "/administradores/1/" + accion, tokens.token("ADMIN", "1")), "como si mismo " + accion);
            assertEquals(403, status("POST", "/administradores/2/" + accion, tokens.token("ADMIN", "1")), "como otro admin " + accion);
        }
    }

    @Test
    void adminOnlyReadsItsOwnImportJobs() throws Exception {
        assertNotEquals(403, status("GET", "/administradores/1/importar-donantes/1",
                tokens.token("ADMIN", "1")));
        assertEquals(403, status("GET", "/administradores/2/importar-donantes/1",
                tokens.token("ADMIN", "1")));
    }

    @Test
    void ownershipRulesDenyWhenTheTokenHasNoBusinessId() throws Exception {
        assertEquals(403, status("POST", "/necesidades/entidad/7/extraordinaria", tokens.token("ENTIDAD", null)));
        assertEquals(403, status("POST", "/administradores/1/registrar-donante", tokens.token("ADMIN", null)));
        assertEquals(403, status("POST", "/necesidades/entidad/abc/extraordinaria", tokens.token("ENTIDAD", "7")));
    }

    @Test
    void adminCrudOverAdministratorsIsNotTiedToTheOwnId() throws Exception {
        // Solo las acciones atribuidas (registrar, cargar, importar, vencer) exigen ser uno mismo.
        assertNotEquals(403, status("GET", "/administradores/2", tokens.token("ADMIN", "1")));
        assertNotEquals(403, status("DELETE", "/administradores/2", tokens.token("ADMIN", "1")));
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

    private int status(String method, String path, String bearer) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, method.equals("GET") || method.equals("DELETE") ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString("{}"))
                .header("Content-Type", "application/json");
        if (bearer != null) request.header("Authorization", "Bearer " + bearer);
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }
}
