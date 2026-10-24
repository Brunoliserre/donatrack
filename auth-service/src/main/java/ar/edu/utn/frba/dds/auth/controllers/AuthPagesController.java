package ar.edu.utn.frba.dds.auth.controllers;

import ar.edu.utn.frba.dds.auth.registration.RegistrationForm;
import ar.edu.utn.frba.dds.auth.registration.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthPagesController {
    private final RegistrationService registration;
    private final String web;
    public AuthPagesController(RegistrationService registration, @Value("${auth.web-base-url}") String web) {
        this.registration = registration; this.web = web;
    }
    @ModelAttribute public void common(Model model) { model.addAttribute("webBaseUrl", web); }
    @GetMapping("/") public String home() { return "redirect:" + web + "/"; }
    @GetMapping("/auth/login")
    public String login(@RequestParam(defaultValue = "DONANTE") String role, Model model) {
        model.addAttribute("selectedRole", java.util.Set.of("DONANTE", "ENTIDAD", "CHOFER", "ADMIN").contains(role) ? role : "DONANTE");
        return "auth/login";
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
