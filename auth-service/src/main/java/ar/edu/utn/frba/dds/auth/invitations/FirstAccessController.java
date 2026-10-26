package ar.edu.utn.frba.dds.auth.invitations;

import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Link del correo de bienvenida: la persona que registró la administración elige su contraseña (o entra con Google). */
@Controller
@RequestMapping("/auth/primer-ingreso")
public class FirstAccessController {
    private final InvitationService invitations;

    public FirstAccessController(InvitationService invitations) { this.invitations = invitations; }

    @GetMapping
    public String page(@RequestParam(required = false) String token, Model model) {
        invitations.pending(token).ifPresentOrElse(account -> {
            model.addAttribute("token", token);
            model.addAttribute("nombre", account.displayName());
            model.addAttribute("email", account.email());
        }, () -> model.addAttribute("invalido", true));
        return "auth/primer-ingreso";
    }

    @PostMapping
    public String complete(@RequestParam String token, @RequestParam String password,
            @RequestParam String confirmPassword, Model model, RedirectAttributes flash) {
        String error = password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72
                ? "La contraseña debe tener entre 8 y 72 caracteres."
                : !password.equals(confirmPassword) ? "Las contraseñas no coinciden." : null;
        if (error == null) {
            try {
                invitations.complete(token, password);
                flash.addFlashAttribute("exito", "Listo, tu cuenta quedó habilitada. Ya podés iniciar sesión.");
                flash.addAttribute("role", "DONANTE");
                return "redirect:/auth/login";
            } catch (IllegalArgumentException exception) {
                error = exception.getMessage();
            }
        }
        model.addAttribute("error", error);
        return page(token, model);
    }
}
