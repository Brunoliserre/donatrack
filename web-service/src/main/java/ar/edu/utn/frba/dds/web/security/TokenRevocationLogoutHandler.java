package ar.edu.utn.frba.dds.web.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

@Component
public class TokenRevocationLogoutHandler implements LogoutHandler {
    private final OAuth2AuthorizedClientRepository repository;
    private final RestClient http;
    private final String secret;
    public TokenRevocationLogoutHandler(OAuth2AuthorizedClientRepository repository,
            @Value("${web.auth.internal-url}") String internalUrl, @Value("${web.auth.client-secret}") String secret) {
        this.repository = repository; this.secret = secret;
        this.http = ar.edu.utn.frba.dds.web.config.OAuthClientConfig.tokenHttp().mutate().baseUrl(internalUrl).build();
    }
    @Override public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (!(authentication instanceof OAuth2AuthenticationToken oauth)) return;
        var client = repository.loadAuthorizedClient(oauth.getAuthorizedClientRegistrationId(), oauth, request);
        if (client == null) return;
        try {
            if (client.getRefreshToken() != null) revoke(client.getRefreshToken().getTokenValue());
            revoke(client.getAccessToken().getTokenValue());
        } catch (RuntimeException exception) {
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("No se pudo completar la revocación remota durante logout");
        } finally {
            repository.removeAuthorizedClient(oauth.getAuthorizedClientRegistrationId(), oauth, request, response);
        }
    }
    private void revoke(String token) {
        var form = new LinkedMultiValueMap<String, String>(); form.add("token", token);
        // client_secret_basic exige form-encoding antes de Base64 (también para secretos con '+' o '/').
        http.post().uri("/oauth2/revoke").headers(headers -> headers.setBasicAuth("donatrack-web",
                        java.net.URLEncoder.encode(secret, java.nio.charset.StandardCharsets.UTF_8)))
                .body(form).retrieve().toBodilessEntity();
    }
}
