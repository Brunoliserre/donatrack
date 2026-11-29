package ar.edu.utn.frba.dds.auth.config;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import ar.edu.utn.frba.dds.auth.controllers.AuthPagesAdvice;
import ar.edu.utn.frba.dds.auth.google.GoogleLoginHandler;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationDetailsSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

@Configuration
public class LoginConfig {
    static final Set<String> ROLES = Set.of("DONANTE", "ENTIDAD", "CHOFER", "ADMIN");

    @Bean @Order(2)
    SecurityFilterChain pages(HttpSecurity http, @Value("${auth.web-base-url}") String web,
            UserDetailsService users, PasswordEncoder passwords, AuthPagesAdvice pages,
            GoogleLoginHandler google) throws Exception {
        var provider = new RoleCheckingProvider(users);
        provider.setPasswordEncoder(passwords);
        if (pages.googleEnabled()) {
            // Google solo identifica a la persona; GoogleLoginHandler la lleva a su cuenta de DonaTrack (o al registro).
            http.oauth2Login(login -> login.loginPage("/auth/login").successHandler(google)
                    .failureHandler((request, response, exception) -> response.sendRedirect(
                            request.getContextPath() + "/auth/login?error=google")));
        }
        return http.authorizeHttpRequests(request -> request
                .requestMatchers("/", "/auth/login", "/auth/registro", "/auth/registro/google", "/auth/google",
                        "/auth/primer-ingreso", "/auth/recuperar", "/auth/restablecer", "/css/**", "/js/**", "/error", "/actuator/**")
                        .permitAll()
                .anyRequest().authenticated())
                .authenticationProvider(provider)
                .formLogin(login -> login.loginPage("/auth/login").loginProcessingUrl("/auth/login")
                        .usernameParameter("email").passwordParameter("password")
                        .authenticationDetailsSource(new SelectedRoleDetails())
                        // Se conserva la pestaña elegida y se distingue "cuenta de otro tipo" de credenciales inválidas.
                        .failureHandler((request, response, exception) -> response.sendRedirect(request.getContextPath()
                                + "/auth/login?error" + (exception instanceof RoleMismatchException ? "=rol" : "")
                                + "&role=" + selectedRole(request)))
                        .defaultSuccessUrl(web + "/oauth2/authorization/donatrack"))
                .logout(logout -> logout.logoutUrl("/auth/logout").logoutSuccessUrl(web + "/"))
                .build();
    }
    @Bean
    UserDetailsService users(AccountRepository accounts) {
        return email -> {
            var account = accounts.byEmail(email).orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));
            // El subject es el UUID estable, no el email. El rol sale de la cuenta, la pestaña solo se valida contra él.
            return User.withUsername(account.id()).password(account.passwordHash())
                    .disabled(!"ACTIVE".equals(account.status()))
                    .authorities("ROLE_" + account.role()).build();
        };
    }

    private static String selectedRole(HttpServletRequest request) {
        String role = request.getParameter("role");
        return role != null && ROLES.contains(role) ? role : "DONANTE";
    }

    /** Pestaña elegida; solo vive durante la autenticación porque la autorización se serializa con allowlist. */
    record SelectedRole(String role, WebAuthenticationDetails web) {}

    static class SelectedRoleDetails implements AuthenticationDetailsSource<HttpServletRequest, SelectedRole> {
        @Override public SelectedRole buildDetails(HttpServletRequest request) {
            String role = request.getParameter("role");
            return new SelectedRole(role != null && ROLES.contains(role) ? role : null, new WebAuthenticationDetails(request));
        }
    }

    // AccountStatusException corta la cadena: si no, ProviderManager probaría el proveedor global sin chequeo de rol.
    static class RoleMismatchException extends org.springframework.security.authentication.AccountStatusException {
        RoleMismatchException() { super("La cuenta no corresponde al tipo de ingreso elegido"); }
    }

    // Valida la contraseña y después que la cuenta sea del tipo de la pestaña elegida.
    static class RoleCheckingProvider extends DaoAuthenticationProvider {
        RoleCheckingProvider(UserDetailsService users) { super(users); }
        @Override protected void additionalAuthenticationChecks(UserDetails user,
                UsernamePasswordAuthenticationToken authentication) throws AuthenticationException {
            super.additionalAuthenticationChecks(user, authentication);
            String selected = authentication.getDetails() instanceof SelectedRole details ? details.role() : null;
            if (selected == null || user.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_" + selected))) {
                throw new RoleMismatchException();
            }
        }
        @Override protected org.springframework.security.core.Authentication createSuccessAuthentication(Object principal,
                org.springframework.security.core.Authentication authentication, UserDetails user) {
            var result = (UsernamePasswordAuthenticationToken) super.createSuccessAuthentication(principal, authentication, user);
            if (authentication.getDetails() instanceof SelectedRole details) result.setDetails(details.web());
            return result;
        }
    }
}
