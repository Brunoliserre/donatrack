package ar.edu.utn.frba.dds.incentivos_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("API de Incentivos")
                .description("Consulta de métricas de actividad, misiones e insignias de los donantes.")
                .version("1.0"));
    }
}
