package ar.edu.utn.frba.dds.auth.config;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class LoginConfig {
    @Bean @Order(2)
    SecurityFilterChain pages(HttpSecurity http, @Value("${auth.web-base-url}") String web) throws Exception {
        return http.authorizeHttpRequests(request -> request
                .requestMatchers("/", "/auth/login", "/auth/registro", "/css/**", "/js/**", "/error").permitAll()
                .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/auth/login").loginProcessingUrl("/auth/login")
                        .usernameParameter("email").passwordParameter("password")
                        .failureUrl("/auth/login?error").defaultSuccessUrl(web + "/oauth2/authorization/donatrack"))
                .logout(logout -> logout.logoutUrl("/auth/logout").logoutSuccessUrl(web + "/"))
                .build();
    }
    @Bean
    UserDetailsService users(AccountRepository accounts) {
        return email -> {
            var account = accounts.byEmail(email).orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));
            // El subject es el UUID estable, no el email. Las pestañas del login nunca asignan roles.
            return User.withUsername(account.id()).password(account.passwordHash())
                    .disabled(!"ACTIVE".equals(account.status()))
                    .authorities("ROLE_" + account.role()).build();
        };
    }
}
