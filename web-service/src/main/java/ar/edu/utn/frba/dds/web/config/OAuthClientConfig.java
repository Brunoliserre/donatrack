package ar.edu.utn.frba.dds.web.config;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.endpoint.*;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.oauth2.client.web.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.web.client.RestClient;

@Configuration
public class OAuthClientConfig {
    @Bean
    ClientRegistrationRepository oauthClients(@Value("${web.auth.issuer}") String issuer,
            @Value("${web.auth.internal-url}") String internalUrl,
            @Value("${web.auth.client-secret}") String secret, @Value("${web.auth.base-url}") String web) {
        if (secret.length() < 32 || secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("AUTH_WEB_CLIENT_SECRET requiere al menos 32 caracteres y hasta 72 bytes");
        }
        // Endpoints explícitos: la web puede arrancar aun si auth-service está temporalmente apagado.
        var client = ClientRegistration.withRegistrationId("donatrack").clientName("DonaTrack")
                .clientId("donatrack-web").clientSecret(secret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(web + "/login/oauth2/code/donatrack")
                .scope("openid", "profile", "donatrack.api")
                // El navegador debe usar el issuer público; las llamadas servidor-a-servidor
                // usan la URL interna para que Docker no dependa de localhost del host.
                .authorizationUri(issuer + "/oauth2/authorize").tokenUri(internalUrl + "/oauth2/token")
                .jwkSetUri(internalUrl + "/oauth2/jwks").issuerUri(issuer).userNameAttributeName("sub")
                .providerConfigurationMetadata(Map.of("end_session_endpoint", issuer + "/connect/logout"))
                .build();
        return new InMemoryClientRegistrationRepository(client);
    }
    @Bean
    OAuth2AuthorizedClientRepository authorizedClients() { return new HttpSessionOAuth2AuthorizedClientRepository(); }

    public static RestClient tokenHttp() {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        return RestClient.builder().requestFactory(factory)
                .messageConverters(converters -> {
                    converters.clear();
                    converters.add(new org.springframework.http.converter.FormHttpMessageConverter());
                    converters.add(new org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter());
                }).defaultStatusHandler(new org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler()).build();
    }
    @Bean
    OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> codeTokens() {
        var client = new RestClientAuthorizationCodeTokenResponseClient();
        client.setRestClient(tokenHttp());
        return client;
    }
    @Bean
    OAuth2AuthorizedClientManager tokenManager(ClientRegistrationRepository clients, OAuth2AuthorizedClientRepository authorized,
            ar.edu.utn.frba.dds.web.security.RefreshIdentityUpdater identity) {
        var refresh = new RestClientRefreshTokenTokenResponseClient();
        refresh.setRestClient(tokenHttp());
        var manager = new DefaultOAuth2AuthorizedClientManager(clients, authorized);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .authorizationCode().refreshToken(config -> config.accessTokenResponseClient(request -> {
                    var tokens = refresh.getTokenResponse(request);
                    identity.update(request.getClientRegistration(), tokens);
                    return tokens;
                })).build());
        return manager;
    }
}
