package ar.edu.utn.frba.dds.auth.config;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.authorization.*;
import org.springframework.security.oauth2.server.authorization.client.*;
import org.springframework.security.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.config.annotation.web.configurers.oauth2.server.authorization.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.settings.*;
import org.springframework.security.oauth2.server.authorization.token.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;

@Configuration
public class AuthorizationConfig {
    static final String INTERNAL_SCOPE = "donatrack.internal";

    @Bean @Order(1)
    SecurityFilterChain protocol(HttpSecurity http, @Value("${auth.web-base-url}") String web) throws Exception {
        var server = new OAuth2AuthorizationServerConfigurer();
        http.securityMatcher(server.getEndpointsMatcher())
                .with(server, config -> config.oidc(oidc -> oidc.logoutEndpoint(logout -> logout
                        .errorResponseHandler((request, response, exception) -> {
                            var error = exception instanceof OAuth2AuthenticationException oauth ? oauth.getError() : null;
                            org.slf4j.LoggerFactory.getLogger(AuthorizationConfig.class).warn(
                                    "Logout OIDC rechazado ({}); se cierra la sesión local igualmente",
                                    error == null ? exception.getMessage() : error.getErrorCode() + ": " + error.getDescription());
                            new org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler()
                                    .logout(request, response, org.springframework.security.core.context.SecurityContextHolder
                                            .getContext().getAuthentication());
                            response.sendRedirect(web + "/");
                        }))))
                .authorizeHttpRequests(request -> request.anyRequest().authenticated())
                .exceptionHandling(errors -> errors.defaultAuthenticationEntryPointFor(
                        new LoginUrlAuthenticationEntryPoint("/auth/login"),
                        new MediaTypeRequestMatcher(MediaType.TEXT_HTML)));
        return http.build();
    }
    @Bean PasswordEncoder passwords() { return PasswordEncoderFactories.createDelegatingPasswordEncoder(); }

    @Bean
    RegisteredClientRepository clients(PasswordEncoder passwords,
            @Value("${auth.client-secret}") String secret, @Value("${auth.web-base-url}") String web,
            @Value("${auth.service-client-secret}") String serviceSecret,
            @Value("${auth.access-token-ttl}") Duration accessTtl,
            @Value("${auth.refresh-token-ttl}") Duration refreshTtl) {
        requireSecret("AUTH_WEB_CLIENT_SECRET", secret);
        requireSecret("AUTH_SERVICE_CLIENT_SECRET", serviceSecret);
        if (accessTtl.isNegative() || accessTtl.isZero() || accessTtl.compareTo(Duration.ofMinutes(15)) > 0) {
            throw new IllegalArgumentException("La duración del access token debe ser de hasta 15 minutos");
        }
        RegisteredClient client = RegisteredClient.withId("donatrack-web")
                .clientId("donatrack-web").clientSecret(passwords.encode(secret))
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .redirectUri(web + "/login/oauth2/code/donatrack").postLogoutRedirectUri(web + "/")
                .scope("openid").scope("profile").scope("donatrack.api")
                .clientSettings(ClientSettings.builder().requireProofKey(true).requireAuthorizationConsent(false).build())
                .tokenSettings(TokenSettings.builder().accessTokenTimeToLive(accessTtl)
                        .authorizationCodeTimeToLive(Duration.ofMinutes(2))
                        .refreshTokenTimeToLive(refreshTtl).reuseRefreshTokens(false).build()).build();
        // Llamadas servicio a servicio: sin usuario, sin refresh token y con un único scope interno.
        RegisteredClient service = RegisteredClient.withId("donatrack-service")
                .clientId("donatrack-service").clientSecret(passwords.encode(serviceSecret))
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .scope(INTERNAL_SCOPE)
                .tokenSettings(TokenSettings.builder().accessTokenTimeToLive(accessTtl).build()).build();
        return new InMemoryRegisteredClientRepository(client, service);
    }

    private static void requireSecret(String name, String secret) {
        if (secret.length() < 32 || secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(name + " requiere al menos 32 caracteres y hasta 72 bytes");
        }
    }
    @Bean
    OAuth2AuthorizationService authorizations(JdbcTemplate jdbc, RegisteredClientRepository clients) throws Exception {
        // El esquema oficial se inicializa una sola vez; las autorizaciones sobreviven reinicios.
        try (var connection = jdbc.getDataSource().getConnection();
             var tables = connection.getMetaData().getTables(null, null, "OAUTH2_AUTHORIZATION", null)) {
            if (!tables.next()) new ResourceDatabasePopulator(new ClassPathResource(
                    "org/springframework/security/oauth2/server/authorization/oauth2-authorization-schema.sql"))
                    .execute(jdbc.getDataSource());
        }
        return new JdbcOAuth2AuthorizationService(jdbc, clients);
    }
    @Bean
    AuthorizationServerSettings issuer(@Value("${auth.issuer}") String issuer) {
        return AuthorizationServerSettings.builder().issuer(issuer).build();
    }
    @Bean
    JwtDecoder jwtDecoder(JWKSource<SecurityContext> source) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(source);
    }
    @Bean
    OAuth2TokenCustomizer<JwtEncodingContext> claims(AccountRepository accounts) {
        return context -> {
            if (AuthorizationGrantType.CLIENT_CREDENTIALS.equals(context.getAuthorizationGrantType())) {
                // El principal es un cliente, no una cuenta: el token no lleva perfil de negocio.
                context.getClaims().claim("role", "SERVICE")
                        .audience(new java.util.ArrayList<>(List.of("donatrack-api")));
                return;
            }
            var account = accounts.byId(context.getPrincipal().getName()).orElseThrow(
                    () -> new OAuth2AuthenticationException(new OAuth2Error("invalid_grant")));
            if (!"ACTIVE".equals(account.status()) || account.businessId() == null) {
                throw new OAuth2AuthenticationException(new OAuth2Error("invalid_grant"));
            }
            context.getClaims().subject(account.id()).claim("name", account.displayName())
                    .claim("role", account.role()).claim("business_id", account.businessId().toString());
            if (OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())) {
                // Colección compatible con la lista permitida del serializador JDBC de Spring Security.
                context.getClaims().audience(new java.util.ArrayList<>(List.of("donatrack-api")));
            }
        };
    }
}
