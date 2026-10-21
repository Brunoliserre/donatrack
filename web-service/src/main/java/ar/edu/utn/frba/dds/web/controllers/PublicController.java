package ar.edu.utn.frba.dds.web.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.ui.Model;
import ar.edu.utn.frba.dds.web.services.LandingService;

@Controller
public class PublicController {
    private final LandingService landing;
    private final String issuer;

    public PublicController(LandingService landing, @org.springframework.beans.factory.annotation.Value("${web.auth.issuer}") String issuer) {
        this.landing = landing; this.issuer = issuer;
    }

    @GetMapping("/")
    public String home(Model model) {
        landing.populate(model);
        return "index";
    }

    @GetMapping("/auth/login")
    public String login(@RequestParam(defaultValue = "DONANTE") String role, Model model) {
        return "redirect:/oauth2/authorization/donatrack";
    }

    @GetMapping("/auth/registro")
    public String registro(@RequestParam(defaultValue = "DONANTE") String role, Model model) {
        return "redirect:" + issuer + "/auth/registro?role=" + (role.equals("ENTIDAD") ? "ENTIDAD" : "DONANTE");
    }

    @GetMapping("/auth/error")
    public String error(Model model) {
        model.addAttribute("mensaje", "No se pudo completar la autenticación. Volvé al inicio e intentá ingresar nuevamente.");
        return "error/integracion";
    }
}
