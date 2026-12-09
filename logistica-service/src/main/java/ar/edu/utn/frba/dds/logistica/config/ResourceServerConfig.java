package ar.edu.utn.frba.dds.logistica.config;

import jakarta.servlet.DispatcherType;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Esta API exige un JWT emitido por el auth-service: personas (ADMIN, DONANTE, ENTIDAD, CHOFER) y
 * servicios (SERVICE, ver ServiceTokenConfig para el lado cliente).
 */
@Configuration
public class ResourceServerConfig {
    // Valores del claim role que emite el auth-service.
    static final String ADMIN = "ADMIN";
    static final String DONANTE = "DONANTE";
    static final String ENTIDAD = "ENTIDAD";
    static final String SERVICE = "SERVICE";
    static final String CHOFER = "CHOFER";

    /**
     * El emisor (claim iss) es la URL pública del auth-service, pero las claves se leen por la URL interna:
     * dentro de Docker son direcciones distintas, por eso no se usa issuer-uri.
     * Spring valida firma, vencimiento y emisor; la audiencia se agrega acá.
     */
    @Bean
    JwtDecoder jwtDecoder(@Value("${auth.jwk-set-uri}") String jwkSetUri,
                          @Value("${auth.issuer}") String issuer,
                          @Value("${auth.audience}") String audience) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> audiences = jwt -> jwt.getAudience() != null && jwt.getAudience().contains(audience)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "El token no es para esta API", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer), audiences));
        return decoder;
    }

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // El reenvío interno a /error también pasa por la seguridad: sin esto, un 400, 404 o 500 de un
                        // controller se vería como 403 para cualquier rol que no sea ADMIN.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Agregados públicos de la landing: sin token y sin datos personales.
                        .requestMatchers(HttpMethod.GET, "/public/landing", "/public/galeria", "/public/fotos/*").permitAll()
                        // Sin JWT porque no los llaman personas, pero no están abiertos: el webhook del planificador
                        // verifica la firma HMAC (WebhookService) y cada GPS se autentica con la clave de su dispositivo
                        // (GpsService). Solo se aceptan POST.
                        .requestMatchers(HttpMethod.POST, "/webhook", "/gps/reportes").permitAll()
                        // Seguimiento: donantes y entidades consultan las rutas; la entidad confirma la recepción. Camiones, planificación
                        // y el alta o cambio de rutas quedan en el default (ADMIN).
                        .requestMatchers(HttpMethod.GET, "/rutas", "/rutas/*", "/rutas/*/seguimiento")
                                .hasAnyRole(ADMIN, DONANTE, ENTIDAD, CHOFER)
                        .requestMatchers(HttpMethod.POST, "/rutas/*/entregas/*/confirmar-recepcion", "/rutas/*/entregas/*/fotos")
                                .hasAnyRole(ADMIN, ENTIDAD)
                        .requestMatchers(HttpMethod.POST, "/rutas/*/entregas/*/no-recibida")
                                .hasAnyRole(ADMIN, ENTIDAD, CHOFER)
                        .requestMatchers(HttpMethod.PATCH, "/rutas/*/entregas/*/fotos/*/publicacion").hasAnyRole(ADMIN, ENTIDAD)
                        // El chofer inicia las rutas de su camión (AccesoPropio); el administrador, como respaldo.
                        .requestMatchers(HttpMethod.POST, "/rutas/*/iniciar").hasAnyRole(ADMIN, CHOFER)
                        .requestMatchers(HttpMethod.GET, "/choferes/yo").hasRole(CHOFER)
                        // El alta de choferes la hace el auth-service junto con su cuenta: no hay choferes sin cuenta.
                        .requestMatchers(HttpMethod.POST, "/choferes").hasRole(SERVICE)
                        // Por defecto, lo que no está listado es solo de administración.
                        .anyRequest().hasRole(ADMIN))
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(roles())))
                .build();
    }

    /** El claim role (ADMIN, DONANTE, ENTIDAD, SERVICE) pasa a la autoridad ROLE_<role>. */
    private static JwtAuthenticationConverter roles() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            String role = jwt.getClaimAsString("role");
            return role == null ? List.<GrantedAuthority>of() : List.<GrantedAuthority>of(new SimpleGrantedAuthority("ROLE_" + role));
        });
        return converter;
    }
}
