package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.config.OpenApiConfig;
import ar.edu.utn.frba.dds.donaciones.config.ResourceServerConfig;
import ar.edu.utn.frba.dds.donaciones.config.ServiceTokenConfig;
import ar.edu.utn.frba.dds.donaciones.controllers.DonanteController;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.DonanteService;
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
    @EnableAutoConfiguration(excludeName = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
    @Import({OpenApiConfig.class, ServiceTokenConfig.class, ResourceServerConfig.class, DonanteController.class})
    static class TestConfig {
    }

    @MockitoBean
    DonanteService donanteService;

    @MockitoBean
    DonacionService donacionService;

    @LocalServerPort
    int port;

    @Test
    void documentaEndpointsYPublicaSwaggerUi() throws Exception {
        HttpResponse<String> docs = get("/v3/api-docs");
        assertEquals(200, docs.statusCode());
        assertTrue(docs.body().contains("API de Donaciones"));
        assertTrue(docs.body().contains("\"/donantes/{id}/carga\""));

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
