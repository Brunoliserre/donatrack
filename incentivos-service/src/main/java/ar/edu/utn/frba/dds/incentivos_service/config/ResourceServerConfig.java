package ar.edu.utn.frba.dds.incentivos_service.config;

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
 * Esta API exige un JWT emitido por el auth-service: personas (ADMIN, DONANTE, ENTIDAD) y
 * servicios (SERVICE, ver ServiceTokenConfig para el lado cliente).
 */
@Configuration
public class ResourceServerConfig {
    // Valores del claim role que emite el auth-service.
    static final String ADMIN = "ADMIN";
    static final String DONANTE = "DONANTE";
    static final String ENTIDAD = "ENTIDAD";
    static final String SERVICE = "SERVICE";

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
                        // Métricas, misiones e insignias: cada donante ve las suyas (un administrador, las de cualquiera).
                        .requestMatchers(HttpMethod.GET, "/donantes/{donanteId}/metricas", "/donantes/{donanteId}/misiones",
                                "/donantes/{donanteId}/misiones/estado", "/donantes/{donanteId}/insignias")
                                .access(Propiedad.adminOPropio(DONANTE, "donanteId"))
                        // Mostrar u ocultar sus insignias: el propio donante (o un administrador).
                        .requestMatchers(HttpMethod.PATCH, "/donantes/{donanteId}/insignias/{insigniaId}")
                                .access(Propiedad.adminOPropio(DONANTE, "donanteId"))
                        // El podio del último mes cerrado es público (se muestra en la landing). El ranking completo
                        // y las métricas globales caen en la regla por defecto: solo administración.
                        .requestMatchers(HttpMethod.GET, "/rankings/mensual/destacados").permitAll()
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
