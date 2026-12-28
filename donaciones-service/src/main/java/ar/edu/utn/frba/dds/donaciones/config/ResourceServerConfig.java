package ar.edu.utn.frba.dds.donaciones.config;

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
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/graphiql", "/graphiql/**").permitAll()
                        // GraphQL expone nombre y email de los donantes: solo administración (desde /graphiql hay que
                        // mandar un token de ADMIN en el header Authorization).
                        .requestMatchers("/graphql", "/actuator/**").hasRole(ADMIN)
                        // Agregados públicos de la landing: sin token y sin datos personales.
                        .requestMatchers(HttpMethod.GET, "/public/landing").permitAll()
                        // Donaciones: lectura para personas y servicios. Las acciones de estado de la entrega las
                        // ejecuta logística (SERVICE) o un administrador; el resto de /donaciones es solo ADMIN.
                        .requestMatchers(HttpMethod.GET, "/donaciones", "/donaciones/*", "/donaciones/*/historial")
                                .hasAnyRole(ADMIN, DONANTE, ENTIDAD, SERVICE)
                        .requestMatchers(HttpMethod.POST, "/donaciones/*/lista-para-entregar", "/donaciones/*/iniciar-traslado",
                                "/donaciones/*/confirmar-entrega", "/donaciones/*/reportar-entrega-fallida")
                                .hasAnyRole(ADMIN, SERVICE)
                        // Acciones de un administrador: solo puede actuar como él mismo (queda atribuida a su id).
                        .requestMatchers(HttpMethod.POST, "/administradores/{adminId}/registrar-donante",
                                "/administradores/{adminId}/carga-donacion/*", "/administradores/{adminId}/importar-donantes",
                                "/administradores/{adminId}/marcar-vencida/*").access(Propiedad.adminPropio("adminId"))
                        .requestMatchers(HttpMethod.GET, "/administradores/{adminId}/importar-donantes/*")
                                .access(Propiedad.adminPropio("adminId"))
                        // Donantes: el alta la hace el auth-service al registrarse; el padrón es de administración.
                        .requestMatchers(HttpMethod.GET, "/donantes", "/donantes/*").hasAnyRole(ADMIN, SERVICE)
                        .requestMatchers(HttpMethod.POST, "/donantes").hasRole(SERVICE)
                        // Entidades beneficiarias: las personas y logística las consultan; el alta la hace el auth-service.
                        .requestMatchers(HttpMethod.GET, "/entidades-beneficiarias", "/entidades-beneficiarias/*")
                                .hasAnyRole(ADMIN, DONANTE, ENTIDAD, SERVICE)
                        .requestMatchers(HttpMethod.POST, "/entidades-beneficiarias").hasRole(SERVICE)
                        // Necesidades: las ve cualquier persona; las gestiona la entidad (o un administrador).
                        // Catálogo de categorías: solo lectura, para sugerir en los formularios.
                        .requestMatchers(HttpMethod.GET, "/categorias").hasAnyRole(ADMIN, DONANTE, ENTIDAD)
                        .requestMatchers(HttpMethod.GET, "/necesidades", "/necesidades/*").hasAnyRole(ADMIN, DONANTE, ENTIDAD)
                        // Alta de necesidades: cada entidad las crea para sí misma (un administrador, para cualquiera).
                        .requestMatchers(HttpMethod.POST, "/necesidades/entidad/{entidadId}/extraordinaria",
                                "/necesidades/entidad/{entidadId}/recurrente").access(Propiedad.adminOPropio(ENTIDAD, "entidadId"))
                        .requestMatchers(HttpMethod.POST, "/necesidades/**").hasAnyRole(ADMIN, ENTIDAD)
                        .requestMatchers(HttpMethod.PUT, "/necesidades/**").hasAnyRole(ADMIN, ENTIDAD)
                        .requestMatchers(HttpMethod.DELETE, "/necesidades/**").hasAnyRole(ADMIN, ENTIDAD)
                        // Por defecto, lo que no está listado es solo de administración (/administradores/**, etc.).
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
