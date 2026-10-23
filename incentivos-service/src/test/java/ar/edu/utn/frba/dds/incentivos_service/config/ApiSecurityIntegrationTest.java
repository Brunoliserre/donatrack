package ar.edu.utn.frba.dds.incentivos_service.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import ar.edu.utn.frba.dds.incentivos_service.controllers.IncentivosController;
import ar.edu.utn.frba.dds.incentivos_service.controllers.RankingController;
import ar.edu.utn.frba.dds.incentivos_service.dto.RankingMensualResponse;
import ar.edu.utn.frba.dds.incentivos_service.services.IncentivosService;
import ar.edu.utn.frba.dds.incentivos_service.services.RankingService;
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
    @Import({OpenApiConfig.class, ServiceTokenConfig.class, ResourceServerConfig.class, IncentivosController.class,
            RankingController.class})
    static class TestConfig {
    }

    static final TestTokens tokens = new TestTokens();

    @DynamicPropertySource
    static void auth(DynamicPropertyRegistry registry) {
        registry.add("auth.jwk-set-uri", tokens::jwkSetUri);
    }

    @AfterAll
    static void stop() { tokens.stop(); }

    @MockitoBean IncentivosService service;
    @MockitoBean RankingService ranking;
    @MockitoBean ar.edu.utn.frba.dds.incentivos_service.services.SchedulerIncentivosService cierre;

    @LocalServerPort int port;

    @Test
    void withoutTokenIsUnauthorized() throws Exception {
        assertEquals(401, status("GET", "/donantes/1/metricas", null));
    }

    @Test
    void writesWithoutTokenAreUnauthorizedNotForbidden() throws Exception {
        assertEquals(401, status("GET", "/donantes/1/metricas", null));
    }

    @Test
    void malformedTokenIsUnauthorized() throws Exception {
        assertEquals(401, status("GET", "/donantes/1/metricas", "esto-no-es-un-jwt"));
    }

    @Test
    void tokenSignedWithAnotherKeyIsUnauthorized() throws Exception {
        assertEquals(401, status("GET", "/donantes/1/metricas", tokens.forged("ADMIN")));
    }

    @Test
    void validTokenWithRoleDonanteIsAccepted() throws Exception {
        assertPasses(status("GET", "/donantes/1/metricas", tokens.token("DONANTE")));
    }

    @Test
    void validTokenWithRoleServiceButWithoutPermissionIsForbidden() throws Exception {
        // Autenticado pero sin el rol que exige esta ruta: 403, no 401.
        assertEquals(403, status("GET", "/donantes/1/metricas", tokens.token("SERVICE")));
    }

    @Test
    void rankingIsOnlyForAdministrators() throws Exception {
        org.mockito.Mockito.when(ranking.obtener(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new RankingMensualResponse("2026-10", false, java.util.List.of()));
        assertEquals(401, status("GET", "/rankings/mensual", null));
        assertEquals(403, status("GET", "/rankings/mensual", tokens.token("DONANTE")));
        assertEquals(403, status("GET", "/rankings/mensual", tokens.token("ENTIDAD")));
        assertEquals(403, status("GET", "/rankings/mensual", tokens.token("SERVICE")));
        assertEquals(200, status("GET", "/rankings/mensual?periodo=2026-10", tokens.token("ADMIN")));
    }

    @Test
    void rankingWithAMalformedPeriodIsBadRequest() throws Exception {
        assertEquals(400, status("GET", "/rankings/mensual?periodo=octubre", tokens.token("ADMIN")));
        assertEquals(400, status("GET", "/rankings/mensual?periodo=2026-13", tokens.token("ADMIN")));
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
