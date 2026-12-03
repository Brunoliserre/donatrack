package ar.edu.utn.frba.dds.web.config;

import ar.edu.utn.frba.dds.web.security.WebIdentity;
import ar.edu.utn.frba.dds.web.security.TokenRevocationLogoutHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.endpoint.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.*;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain security(HttpSecurity http, ClientRegistrationRepository clients,
            OAuth2AuthorizedClientRepository authorizedClients, TokenRevocationLogoutHandler revocation,
            OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> codeTokens) throws Exception {
        var resolver = new DefaultOAuth2AuthorizationRequestResolver(clients, "/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
        var logout = new OidcClientInitiatedLogoutSuccessHandler(clients);
        logout.setPostLogoutRedirectUri("{baseUrl}/");
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/legal", "/privacidad", "/galeria/fotos/**", "/auth/**", "/oauth2/**", "/login/oauth2/**", "/css/**", "/js/**", "/images/**", "/error", "/actuator/**").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/donante/**").hasRole("DONANTE")
                .requestMatchers("/entidad/**").hasRole("ENTIDAD")
                .requestMatchers("/chofer/**").hasRole("CHOFER")
                .requestMatchers("/notificaciones/**").authenticated()
                .anyRequest().denyAll())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/auth/login")))
                .oauth2Login(login -> login.loginPage("/auth/login").authorizedClientRepository(authorizedClients)
                        .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(resolver))
                        .tokenEndpoint(endpoint -> endpoint.accessTokenResponseClient(codeTokens))
                        .userInfoEndpoint(endpoint -> endpoint.oidcUserService(request -> {
                            // El framework ya verificó firma, issuer, audience, nonce y vencimiento del ID token.
                            var user = new DefaultOidcUser(java.util.List.of(), request.getIdToken(), "sub");
                            var identity = WebIdentity.from(user);
                            return new DefaultOidcUser(AuthorityUtils.createAuthorityList("ROLE_" + identity.role()),
                                    request.getIdToken(), "sub");
                        }))
                        .successHandler((request, response, authentication) -> {
                            var user = (org.springframework.security.oauth2.core.oidc.user.OidcUser) authentication.getPrincipal();
                            new org.springframework.security.web.savedrequest.HttpSessionRequestCache().removeRequest(request, response);
                            response.sendRedirect(request.getContextPath() + WebIdentity.from(user).home());
                        }).failureUrl("/auth/error"))
                .logout(config -> config.logoutUrl("/auth/logout").addLogoutHandler(revocation)
                        .logoutSuccessHandler(logout))
                .build();
    }
}
