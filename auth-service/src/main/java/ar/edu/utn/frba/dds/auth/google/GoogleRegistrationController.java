package ar.edu.utn.frba.dds.auth.google;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import ar.edu.utn.frba.dds.auth.registration.RegistrationForm;
import ar.edu.utn.frba.dds.auth.registration.RegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

/**
 * Registro de quien entró con Google sin tener cuenta: el mismo formulario del registro tradicional, sin contraseña y
 * con el correo que verificó Google. El correo y la contraseña nunca se toman del formulario (ver protect).
 */
@Controller
@RequestMapping("/auth/registro/google")
public class GoogleRegistrationController {
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final RegistrationService registration;
    private final AccountRepository accounts;
    private final SessionLogin sessions;
    private final String web;

    public GoogleRegistrationController(RegistrationService registration, AccountRepository accounts,
            SessionLogin sessions, @Value("${auth.web-base-url}") String web) {
        this.registration = registration; this.accounts = accounts; this.sessions = sessions; this.web = web;
    }

    @InitBinder("registrationForm")
    void protect(WebDataBinder binder) {
        binder.setDisallowedFields("email", "password", "confirmPassword");
    }

    /** El formulario arranca con lo que dio Google; el correo y una contraseña aleatoria (nadie la conoce) son fijos. */
    @ModelAttribute("registrationForm")
    RegistrationForm form(HttpSession session) {
        var form = new RegistrationForm();
        GoogleIdentity google = pending(session);
        if (google != null) {
            form.setRole(google.role());
            form.setNombre(google.nombre());
            form.setApellido(google.apellido());
            form.setRazonSocial(google.nombreCompleto());
            form.setEmail(google.email());
            form.getContacts().getFirst().setDetalle(google.email());
            byte[] bytes = new byte[32];
            ALEATORIO.nextBytes(bytes);
            String password = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            form.setPassword(password);
            form.setConfirmPassword(password);
        }
        return form;
    }

    @GetMapping
    public String page(@ModelAttribute("registrationForm") RegistrationForm form, HttpSession session, Model model) {
        if (pending(session) == null) return "redirect:/auth/login";
        return show(form, model);
    }

    @PostMapping
    public String register(@Valid @ModelAttribute("registrationForm") RegistrationForm form, BindingResult errors,
            HttpSession session, HttpServletRequest request, HttpServletResponse response, Model model) {
        GoogleIdentity google = pending(session);
        if (google == null) return "redirect:/auth/login";
        if (!errors.hasErrors()) {
            try {
                String accountId = registration.register(form);
                accounts.linkGoogle(accountId, google.sub());
                session.removeAttribute(GoogleIdentity.SESSION_KEY);
                sessions.login(google.email(), request, response);
                return "redirect:" + web + "/oauth2/authorization/donatrack";
            } catch (RegistrationService.RegistrationException exception) {
                errors.reject("registration", exception.getMessage());
            }
        }
        return show(form, model);
    }

    private static String show(RegistrationForm form, Model model) {
        form.erasePasswords();
        model.addAttribute("google", true);
        model.addAttribute("selectedRole", "ENTIDAD".equals(form.getRole()) ? "ENTIDAD" : "DONANTE");
        return "auth/registro";
    }

    private static GoogleIdentity pending(HttpSession session) {
        return session.getAttribute(GoogleIdentity.SESSION_KEY) instanceof GoogleIdentity google ? google : null;
    }
}
