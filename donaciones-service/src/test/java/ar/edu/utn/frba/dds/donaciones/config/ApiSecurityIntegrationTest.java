package ar.edu.utn.frba.dds.donaciones.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import ar.edu.utn.frba.dds.donaciones.controllers.DonanteController;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.DonanteService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** La API real por HTTP: sin token o con un token inválido no se llega al controller. */
@SpringBootTest(classes = ApiSecurityIntegrationTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiSecurityIntegrationTest {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(excludeName = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
    @Import({OpenApiConfig.class, ServiceTokenConfig.class, ResourceServerConfig.class, DonanteController.class})
    static class TestConfig {
    }

    static final TestTokens tokens = new TestTokens();

    @DynamicPropertySource
    static void auth(DynamicPropertyRegistry registry) {
        registry.add("auth.jwk-set-uri", tokens::jwkSetUri);
    }

    @AfterAll
    static void stop() { tokens.stop(); }

    @MockitoBean DonanteService donanteService;
    @MockitoBean DonacionService donacionService;

    @LocalServerPort int port;

    @Test
    void withoutTokenIsUnauthorized() throws Exception {
        assertEquals(401, status("GET", "/donantes", null));
    }

    @Test
    void writesWithoutTokenAreUnauthorizedNotForbidden() throws Exception {
        assertEquals(401, status("POST", "/donantes", null));
    }

    @Test
    void malformedTokenIsUnauthorized() throws Exception {
        assertEquals(401, status("GET", "/donantes", "esto-no-es-un-jwt"));
    }

    @Test
    void tokenSignedWithAnotherKeyIsUnauthorized() throws Exception {
        assertEquals(401, status("GET", "/donantes", tokens.forged("ADMIN")));
    }

    @Test
    void validServiceTokenIsAccepted() throws Exception {
        assertEquals(200, status("GET", "/donantes", tokens.token("SERVICE")));
    }

    @Test
    void validAdminTokenIsAccepted() throws Exception {
        assertEquals(200, status("GET", "/donantes", tokens.token("ADMIN")));
    }

    @Test
    void validTokenWithoutPermissionIsForbidden() throws Exception {
        // Autenticado pero sin el rol: 403, no 401 (el padrón de donantes es de administración y servicios).
        assertEquals(403, status("GET", "/donantes", tokens.token("DONANTE")));
    }

    @Test
    void swaggerDocumentationStaysPublic() throws Exception {
        assertEquals(200, status("GET", "/v3/api-docs", null));
    }

    @Test
    void graphqlRequiresAdmin() throws Exception {
        // GraphQL devuelve nombre y email de donantes: sin token 401, con otro rol 403.
        assertEquals(401, status("POST", "/graphql", null));
        assertEquals(403, status("POST", "/graphql", tokens.token("DONANTE")));
        assertEquals(403, status("POST", "/graphql", tokens.token("SERVICE")));
    }

    @Test
    void actuatorRequiresAdmin() throws Exception {
        assertEquals(401, status("GET", "/actuator/health", null));
        assertEquals(403, status("GET", "/actuator/health", tokens.token("ENTIDAD")));
    }

    @Test
    void publicLandingStaysOpenWithoutToken() throws Exception {
        // La landing anónima no exige token: si security la cortara, devolvería 401 o 403.
        assertNotEquals(401, status("GET", "/public/landing", null));
        assertNotEquals(403, status("GET", "/public/landing", null));
    }

    private int status(String method, String path, String bearer) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, method.equals("GET") ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString("{}"))
                .header("Content-Type", "application/json");
        if (bearer != null) request.header("Authorization", "Bearer " + bearer);
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }
}
