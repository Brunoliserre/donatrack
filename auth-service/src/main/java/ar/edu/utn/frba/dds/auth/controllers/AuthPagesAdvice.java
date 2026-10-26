package ar.edu.utn.frba.dds.auth.controllers;

import ar.edu.utn.frba.dds.auth.google.GoogleRegistrationController;
import ar.edu.utn.frba.dds.auth.invitations.FirstAccessController;
import ar.edu.utn.frba.dds.auth.passwords.PasswordResetController;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Datos comunes de las páginas del auth: el link de vuelta a la web y si se ofrece el ingreso con Google. */
@ControllerAdvice(assignableTypes = {AuthPagesController.class, GoogleRegistrationController.class, FirstAccessController.class,
        PasswordResetController.class})
public class AuthPagesAdvice {
    private final String web;
    private final boolean googleEnabled;

    public AuthPagesAdvice(@Value("${auth.web-base-url}") String web, @Value("${auth.google.client-id}") String googleId,
            @Value("${auth.google.client-secret}") String googleSecret) {
        this.web = web;
        this.googleEnabled = !googleId.isBlank() && !googleSecret.isBlank();
    }

    public String web() { return web; }
    public boolean googleEnabled() { return googleEnabled; }

    @ModelAttribute
    public void common(Model model) {
        model.addAttribute("webBaseUrl", web);
        model.addAttribute("googleEnabled", googleEnabled);
    }
}
