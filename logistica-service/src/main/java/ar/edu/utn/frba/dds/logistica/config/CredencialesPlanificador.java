package ar.edu.utn.frba.dds.logistica.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Credenciales obtenidas al registrar el grupo en la API de planificación
 * (POST /api/v1/groups devuelve apiKey y clientSecret).
 */
@Component
public class CredencialesPlanificador {

    @Value("${planificador.api-key}")
    private String apiKey;

    @Value("${planificador.api-key-header}")
    private String apiKeyHeader;

    @Value("${planificador.client-secret}")
    private String clientSecret;

    public String getApiKey() {
        return apiKey;
    }

    public String getApiKeyHeader() {
        return apiKeyHeader;
    }

    public String getClientSecret() {
        return clientSecret;
    }
}
