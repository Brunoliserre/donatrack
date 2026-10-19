package ar.edu.utn.frba.dds.notificaciones.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("API de Notificaciones")
                .description("Envío de notificaciones por correo electrónico, SMS y WhatsApp.")
                .version("1.0"));
    }
}
