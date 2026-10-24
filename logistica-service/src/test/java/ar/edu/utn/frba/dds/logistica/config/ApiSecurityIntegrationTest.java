package ar.edu.utn.frba.dds.logistica.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import ar.edu.utn.frba.dds.logistica.controllers.CamionController;
import ar.edu.utn.frba.dds.logistica.services.CamionService;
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
    @EnableAutoConfiguration(excludeName = {
            "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration"
    })
    @Import({OpenApiConfig.class, ServiceTokenConfig.class, ResourceServerConfig.class, CamionController.class})
    static class TestConfig {
    }

    static final TestTokens tokens = new TestTokens();

    @DynamicPropertySource
    static void auth(DynamicPropertyRegistry registry) {
        registry.add("auth.jwk-set-uri", tokens::jwkSetUri);
    }

    @AfterAll
    static void stop() { tokens.stop(); }

    @MockitoBean CamionService service;
    @MockitoBean ar.edu.utn.frba.dds.logistica.services.ChoferService choferes;

    @LocalServerPort int port;

    @Test
    void withoutTokenIsUnauthorized() throws Exception {
        assertEquals(401, status("GET", "/camiones", null));
    }

    @Test
    void writesWithoutTokenAreUnauthorizedNotForbidden() throws Exception {
        assertEquals(401, status("GET", "/camiones", null));
    }

    @Test
    void malformedTokenIsUnauthorized() throws Exception {
        assertEquals(401, status("GET", "/camiones", "esto-no-es-un-jwt"));
    }

    @Test
    void tokenSignedWithAnotherKeyIsUnauthorized() throws Exception {
        assertEquals(401, status("GET", "/camiones", tokens.forged("ADMIN")));
    }

    @Test
    void validTokenWithRoleAdminIsAccepted() throws Exception {
        assertPasses(status("GET", "/camiones", tokens.token("ADMIN")));
    }

    @Test
    void validTokenWithRoleServiceButWithoutPermissionIsForbidden() throws Exception {
        // Autenticado pero sin el rol que exige esta ruta: 403, no 401.
        assertEquals(403, status("GET", "/camiones", tokens.token("SERVICE")));
    }

    @Test
    void validTokenWithRoleDonanteButWithoutPermissionIsForbidden() throws Exception {
        // Autenticado pero sin el rol que exige esta ruta: 403, no 401.
        assertEquals(403, status("GET", "/camiones", tokens.token("DONANTE")));
    }

    @Test
    void swaggerDocumentationStaysPublic() throws Exception {
        assertEquals(200, status("GET", "/v3/api-docs", null));
    }

    @Test
    void publicLandingStaysOpenWithoutToken() throws Exception {
        // La landing anónima no exige token: si security la cortara, devolvería 401 o 403.
        assertPasses(status("GET", "/public/landing", null));
    }

    private static void assertPasses(int status) {
        assertNotEquals(401, status);
        assertNotEquals(403, status);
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
