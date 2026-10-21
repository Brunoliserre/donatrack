package ar.edu.utn.frba.dds.incentivos_service;

import ar.edu.utn.frba.dds.incentivos_service.config.OpenApiConfig;
import ar.edu.utn.frba.dds.incentivos_service.config.ResourceServerConfig;
import ar.edu.utn.frba.dds.incentivos_service.config.ServiceTokenConfig;
import ar.edu.utn.frba.dds.incentivos_service.controllers.IncentivosController;
import ar.edu.utn.frba.dds.incentivos_service.services.IncentivosService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = SwaggerIntegrationTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SwaggerIntegrationTest {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(excludeName = "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration")
    @Import({OpenApiConfig.class, ResourceServerConfig.class, ServiceTokenConfig.class, IncentivosController.class})
    static class TestConfig {
    }

    @MockitoBean
    IncentivosService incentivosService;

    @LocalServerPort
    int port;

    @Test
    void documentaEndpointsYPublicaSwaggerUi() throws Exception {
        HttpResponse<String> docs = get("/v3/api-docs");
        assertEquals(200, docs.statusCode());
        assertTrue(docs.body().contains("API de Incentivos"));
        assertTrue(docs.body().contains("\"/donantes/{donanteId}/metricas\""));

        HttpResponse<String> ui = get("/swagger-ui.html");
        assertEquals(200, ui.statusCode());
        assertTrue(ui.body().contains("swagger-ui"));

        HttpResponse<String> config = get("/v3/api-docs/swagger-config");
        assertEquals(200, config.statusCode());
        assertTrue(config.body().contains("\"url\":\"/v3/api-docs\""));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
                .send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
    }
}
