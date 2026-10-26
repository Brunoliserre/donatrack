package ar.edu.utn.frba.dds.auth.controllers;

import ar.edu.utn.frba.dds.auth.registration.RegistrationForm;
import ar.edu.utn.frba.dds.auth.registration.RegistrationService;
import ar.edu.utn.frba.dds.auth.config.ServiceTokenConfig;
import ar.edu.utn.frba.dds.auth.google.GoogleLoginHandler;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthPagesController {
    private final RegistrationService registration;
    private final String web;
    private final boolean googleEnabled;
    public AuthPagesController(RegistrationService registration, AuthPagesAdvice pages) {
        this.registration = registration; this.web = pages.web(); this.googleEnabled = pages.googleEnabled();
    }
    @GetMapping("/") public String home() { return "redirect:" + web + "/"; }
    @GetMapping("/auth/login")
    public String login(@RequestParam(defaultValue = "DONANTE") String role, Model model) {
        model.addAttribute("selectedRole", java.util.Set.of("DONANTE", "ENTIDAD", "CHOFER", "ADMIN").contains(role) ? role : "DONANTE");
        return "auth/login";
    }
    /** Ingreso o registro con Google: la pestaña elegida viaja en la sesión hasta la vuelta (GoogleLoginHandler). */
    @GetMapping("/auth/google")
    public String google(@RequestParam(defaultValue = "DONANTE") String role, HttpSession session) {
        String elegido = "ENTIDAD".equals(role) ? "ENTIDAD" : "DONANTE";
        if (!googleEnabled) return "redirect:/auth/login?role=" + elegido;
        session.setAttribute(GoogleLoginHandler.ROLE_KEY, elegido);
        return "redirect:/oauth2/authorization/" + ServiceTokenConfig.GOOGLE;
    }
    @GetMapping("/auth/registro")
    public String registration(@RequestParam(defaultValue = "DONANTE") String role, Model model) {
        var form = new RegistrationForm();
        form.setRole("ENTIDAD".equals(role) ? "ENTIDAD" : "DONANTE");
        model.addAttribute("registrationForm", form);
        model.addAttribute("selectedRole", form.getRole());
        return "auth/registro";
    }
    @PostMapping("/auth/registro")
    public String register(@Valid @ModelAttribute("registrationForm") RegistrationForm form,
            BindingResult errors, Model model, RedirectAttributes flash) {
        if (!errors.hasErrors()) {
            try {
                registration.register(form);
                form.erasePasswords();
                flash.addFlashAttribute("exito", "Cuenta creada. Ya podés iniciar sesión.");
                flash.addAttribute("role", form.getRole());
                return "redirect:/auth/login";
            } catch (RegistrationService.RegistrationException exception) {
                errors.reject("registration", exception.getMessage());
            }
        }
        form.erasePasswords();
        model.addAttribute("selectedRole", "ENTIDAD".equals(form.getRole()) ? "ENTIDAD" : "DONANTE");
        return "auth/registro";
    }
}
