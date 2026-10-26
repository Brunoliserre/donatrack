package ar.edu.utn.frba.dds.auth.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

/**
 * Credenciales de servicio: el alta de perfiles (ProfileProvisioner) llama a donaciones sin un usuario de
 * por medio, así que se identifica con client_credentials ante este mismo servidor de autorización.
 * No define SecurityFilterChain: las cadenas de este servicio son AuthorizationConfig y LoginConfig.
 *
 * El mismo repositorio de clientes registra a Google cuando hay credenciales (GOOGLE_CLIENT_ID y GOOGLE_CLIENT_SECRET):
 * con un solo bean, Spring lo usa tanto para el token de servicio como para el ingreso con Google (LoginConfig).
 */
@Configuration
public class ServiceTokenConfig {
    static final String REGISTRATION_ID = "donatrack-service";
    public static final String GOOGLE = "google";

    @Bean
    ClientRegistrationRepository serviceClientRegistrations(
            @Value("${auth.service-token-uri}") String tokenUri,
            @Value("${auth.service-client-secret}") String clientSecret,
            @Value("${auth.google.client-id}") String googleId,
            @Value("${auth.google.client-secret}") String googleSecret) {
        var registrations = new java.util.ArrayList<ClientRegistration>();
        registrations.add(ClientRegistration.withRegistrationId(REGISTRATION_ID)
                .clientId(REGISTRATION_ID).clientSecret(clientSecret)
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .scope(AuthorizationConfig.INTERNAL_SCOPE).tokenUri(tokenUri).build());
        if (!googleId.isBlank() && !googleSecret.isBlank()) {
            registrations.add(CommonOAuth2Provider.GOOGLE.getBuilder(GOOGLE)
                    .clientId(googleId).clientSecret(googleSecret).build());
        }
        return new InMemoryClientRegistrationRepository(registrations);
    }

    @Bean
    OAuth2AuthorizedClientManager serviceClientManager(ClientRegistrationRepository registrations) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                registrations, new InMemoryOAuth2AuthorizedClientService(registrations));
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
        return manager;
    }
}
