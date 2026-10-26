package ar.edu.utn.frba.dds.auth.google;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

/**
 * Deja la sesión del auth autenticada con la cuenta, igual que el login con contraseña: el principal es el usuario
 * cuyo nombre es el id de la cuenta, que es lo que lee el servidor de autorización al emitir los tokens
 * (AuthorizationConfig.claims). Así, después de Google, el resto del flujo OIDC hacia la web no cambia.
 */
@Component
public class SessionLogin {
    private final UserDetailsService users;
    private final SecurityContextRepository contexts = new HttpSessionSecurityContextRepository();

    public SessionLogin(UserDetailsService users) { this.users = users; }

    public void login(String email, HttpServletRequest request, HttpServletResponse response) {
        var user = (User) users.loadUserByUsername(email);
        user.eraseCredentials();
        // Además del rol, el factor con el que se autenticó (Google: authorization code) y cuándo: el servidor de
        // autorización lo exige para el auth_time del id_token. El login con contraseña lo agrega solo (FACTOR_PASSWORD).
        var authorities = new java.util.ArrayList<org.springframework.security.core.GrantedAuthority>(user.getAuthorities());
        authorities.add(FactorGrantedAuthority.fromAuthority(FactorGrantedAuthority.AUTHORIZATION_CODE_AUTHORITY));
        var authentication = UsernamePasswordAuthenticationToken.authenticated(user, null, authorities);
        authentication.setDetails(new WebAuthenticationDetails(request));
        if (request.getSession(false) != null) request.changeSessionId();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
    }

    /** Descarta la autenticación de Google: sola, no es una cuenta de DonaTrack. */
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        SecurityContextHolder.clearContext();
        contexts.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
    }
}
