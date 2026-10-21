package ar.edu.utn.frba.dds.web.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import java.util.Optional;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class OAuthAccessTokenProvider implements AccessTokenProvider {
    private final OAuth2AuthorizedClientManager manager;
    private final HttpServletRequest request;
    private final HttpServletResponse response;
    public OAuthAccessTokenProvider(OAuth2AuthorizedClientManager manager,
            HttpServletRequest request, HttpServletResponse response) {
        this.manager = manager; this.request = request; this.response = response;
    }
    @Override public Optional<String> accessToken() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof OAuth2AuthenticationToken oauth)) return Optional.empty();
        var session = request.getSession(false);
        if (session == null) throw new CredentialsExpiredException("La sesión venció");
        // Serializar renovaciones de una misma sesión evita reutilizar refresh tokens rotados en dos pestañas.
        synchronized (session) {
            try {
                var client = manager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId(
                        oauth.getAuthorizedClientRegistrationId()).principal(oauth)
                        .attribute(HttpServletRequest.class.getName(), request)
                        .attribute(HttpServletResponse.class.getName(), response).build());
                if (client == null || client.getAccessToken().getExpiresAt() == null
                        || !client.getAccessToken().getExpiresAt().isAfter(Instant.now())) {
                    throw new CredentialsExpiredException("La sesión venció");
                }
                return Optional.of(client.getAccessToken().getTokenValue());
            } catch (org.springframework.security.oauth2.core.OAuth2AuthorizationException exception) {
                session.invalidate();
                SecurityContextHolder.clearContext();
                throw new CredentialsExpiredException("No se pudo renovar la sesión", exception);
            }
        }
    }
}
