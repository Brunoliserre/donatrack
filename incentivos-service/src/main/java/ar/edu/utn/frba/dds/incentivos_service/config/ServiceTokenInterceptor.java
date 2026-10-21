package ar.edu.utn.frba.dds.incentivos_service.config;

import java.io.IOException;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

/**
 * Agrega el token de servicio (client_credentials) a cada llamada saliente hacia otro backend.
 * El token se cachea y se renueva antes de vencer; ver ServiceTokenConfig.
 */
@Component
public class ServiceTokenInterceptor implements ClientHttpRequestInterceptor {
    private final OAuth2AuthorizedClientManager manager;

    public ServiceTokenInterceptor(OAuth2AuthorizedClientManager manager) {
        this.manager = manager;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        try {
            var client = manager.authorize(OAuth2AuthorizeRequest
                    .withClientRegistrationId(ServiceTokenConfig.REGISTRATION_ID)
                    .principal(ServiceTokenConfig.REGISTRATION_ID).build());
            if (client == null) throw new IOException("No se obtuvo el token de servicio");
            request.getHeaders().setBearerAuth(client.getAccessToken().getTokenValue());
        } catch (OAuth2AuthorizationException | RestClientException e) {
            // Como error de red: los catch (RestClientException) de los clientes siguen degradando igual.
            throw new IOException("No se pudo obtener el token de servicio", e);
        }
        return execution.execute(request, body);
    }
}
