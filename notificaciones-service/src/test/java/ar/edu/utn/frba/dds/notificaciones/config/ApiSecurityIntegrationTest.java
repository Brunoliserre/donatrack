package ar.edu.utn.frba.dds.notificaciones.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import ar.edu.utn.frba.dds.notificaciones.controllers.NotificacionController;
import ar.edu.utn.frba.dds.notificaciones.services.NotificacionService;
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
    @EnableAutoConfiguration(excludeName = "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration")
    @Import({OpenApiConfig.class, ResourceServerConfig.class, NotificacionController.class})
    static class TestConfig {
    }

    static final TestTokens tokens = new TestTokens();

    @DynamicPropertySource
    static void auth(DynamicPropertyRegistry registry) {
        registry.add("auth.jwk-set-uri", tokens::jwkSetUri);
    }

    @AfterAll
    static void stop() { tokens.stop(); }

    @MockitoBean NotificacionService service;

    @LocalServerPort int port;

    @Test
    void withoutTokenIsUnauthorized() throws Exception {
        assertEquals(401, status("POST", "/notificaciones", null));
    }

    @Test
    void writesWithoutTokenAreUnauthorizedNotForbidden() throws Exception {
        assertEquals(401, status("POST", "/notificaciones", null));
    }

    @Test
    void malformedTokenIsUnauthorized() throws Exception {
        assertEquals(401, status("POST", "/notificaciones", "esto-no-es-un-jwt"));
    }

    @Test
    void tokenSignedWithAnotherKeyIsUnauthorized() throws Exception {
        assertEquals(401, status("POST", "/notificaciones", tokens.forged("ADMIN")));
    }

    @Test
    void validTokenWithRoleServiceIsAccepted() throws Exception {
        assertPasses(status("POST", "/notificaciones", tokens.token("SERVICE")));
    }

    @Test
    void validTokenWithRoleDonanteButWithoutPermissionIsForbidden() throws Exception {
        // Autenticado pero sin el rol que exige esta ruta: 403, no 401.
        assertEquals(403, status("POST", "/notificaciones", tokens.token("DONANTE")));
    }

    // --- La campanita: cada persona ve y marca como leídas solo las suyas ---
    @Test
    void eachPersonListsOnlyTheirOwnNotifications() throws Exception {
        org.mockito.Mockito.when(service.listarDeUsuario("DONANTE:7")).thenReturn(java.util.List.of());
        assertEquals(200, status("GET", "/notificaciones/mias", tokens.token("DONANTE", 7)));
        org.mockito.Mockito.verify(service).listarDeUsuario("DONANTE:7");
    }

    @Test
    void eachPersonMarksOnlyTheirOwnAsRead() throws Exception {
        assertEquals(204, status("POST", "/notificaciones/mias/leidas", tokens.token("ENTIDAD", 3)));
        org.mockito.Mockito.verify(service).marcarLeidas("ENTIDAD:3");
    }

    @Test
    void servicesDoNotReadTheBell() throws Exception {
        assertEquals(403, status("GET", "/notificaciones/mias", tokens.token("SERVICE")));
    }

    @Test
    void swaggerDocumentationStaysPublic() throws Exception {
        assertEquals(200, status("GET", "/v3/api-docs", null));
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
