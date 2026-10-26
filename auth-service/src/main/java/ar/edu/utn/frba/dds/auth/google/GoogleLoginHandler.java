package ar.edu.utn.frba.dds.auth.google;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * Vuelta de Google. Google solo confirma quién es la persona (correo verificado); la cuenta es siempre de DonaTrack:
 * - Ya vinculada (por el subject de Google) o con el mismo correo: entra con esa cuenta, y queda vinculada.
 *   Si la administración la había registrado en el depósito (INVITED), este es su primer ingreso y se habilita.
 * - Sin cuenta: completa el registro con los datos que Google no da (GoogleRegistrationController).
 * La pestaña elegida (donante o entidad) se valida contra el rol de la cuenta, como en el login con contraseña.
 */
@Component
public class GoogleLoginHandler implements AuthenticationSuccessHandler {
    public static final String ROLE_KEY = GoogleLoginHandler.class.getName() + ".role";

    private final AccountRepository accounts;
    private final SessionLogin sessions;
    private final String web;

    public GoogleLoginHandler(AccountRepository accounts, SessionLogin sessions, @Value("${auth.web-base-url}") String web) {
        this.accounts = accounts; this.sessions = sessions; this.web = web;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException {
        var session = request.getSession();
        String role = "ENTIDAD".equals(session.getAttribute(ROLE_KEY)) ? "ENTIDAD" : "DONANTE";
        session.removeAttribute(ROLE_KEY);
        sessions.logout(request, response);
        if (!(authentication.getPrincipal() instanceof OidcUser google) || google.getEmail() == null
                || !Boolean.TRUE.equals(google.getEmailVerified())) {
            fail(request, response, "google-email", role);
            return;
        }
        var account = accounts.byGoogleSub(google.getSubject()).or(() -> accounts.byEmail(google.getEmail()));
        if (account.isEmpty()) {
            session.setAttribute(GoogleIdentity.SESSION_KEY, new GoogleIdentity(google.getSubject(),
                    AccountRepository.normalize(google.getEmail()), google.getGivenName(), google.getFamilyName(),
                    google.getFullName(), role));
            response.sendRedirect(request.getContextPath() + "/auth/registro/google");
            return;
        }
        var cuenta = account.get();
        if (!role.equals(cuenta.role())) {
            fail(request, response, "rol", role);
            return;
        }
        if (!"ACTIVE".equals(cuenta.status()) && !"INVITED".equals(cuenta.status())) {
            fail(request, response, "google", role);
            return;
        }
        if (!accounts.linkGoogle(cuenta.id(), google.getSubject())) {
            // El correo coincide, pero la cuenta ya está vinculada a otra cuenta de Google.
            fail(request, response, "google-otra", role);
            return;
        }
        if ("INVITED".equals(cuenta.status())) accounts.enableInvited(cuenta.id(), null);
        sessions.login(cuenta.email(), request, response);
        response.sendRedirect(web + "/oauth2/authorization/donatrack");
    }

    private static void fail(HttpServletRequest request, HttpServletResponse response, String error, String role)
            throws IOException {
        response.sendRedirect(request.getContextPath() + "/auth/login?error=" + error + "&role=" + role);
    }
}
