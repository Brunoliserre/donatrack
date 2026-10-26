package ar.edu.utn.frba.dds.auth.passwords;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** "¿Olvidaste tu contraseña?": pedir el link por correo y, desde el link, elegir una nueva. */
@Controller
public class PasswordResetController {
    private final PasswordResetService resets;

    public PasswordResetController(PasswordResetService resets) { this.resets = resets; }

    @GetMapping("/auth/recuperar")
    public String requestPage(@RequestParam(defaultValue = "DONANTE") String role, Model model) {
        model.addAttribute("selectedRole", rol(role));
        return "auth/recuperar";
    }

    @PostMapping("/auth/recuperar")
    public String request(@RequestParam String email, @RequestParam(defaultValue = "DONANTE") String role,
            Model model) {
        resets.request(email);
        model.addAttribute("selectedRole", rol(role));
        model.addAttribute("enviado", true);
        return "auth/recuperar";
    }

    /** La pestaña a la que vuelve el link "Volver a iniciar sesión". */
    private static String rol(String role) {
        return java.util.Set.of("DONANTE", "ENTIDAD", "CHOFER", "ADMIN").contains(role) ? role : "DONANTE";
    }

    @GetMapping("/auth/restablecer")
    public String resetPage(@RequestParam(required = false) String token, Model model) {
        resets.pending(token).ifPresentOrElse(account -> {
            model.addAttribute("token", token);
            model.addAttribute("email", account.email());
        }, () -> model.addAttribute("invalido", true));
        return "auth/restablecer";
    }

    @PostMapping("/auth/restablecer")
    public String reset(@RequestParam String token, @RequestParam String password,
            @RequestParam String confirmPassword, Model model, RedirectAttributes flash) {
        String error = PasswordRules.error(password, confirmPassword);
        if (error == null) {
            try {
                String role = resets.pending(token).map(a -> a.role()).orElse("DONANTE");
                resets.reset(token, password);
                flash.addFlashAttribute("exito", "Listo, ya podés iniciar sesión con tu nueva contraseña.");
                flash.addAttribute("role", role);
                return "redirect:/auth/login";
            } catch (IllegalArgumentException exception) {
                error = exception.getMessage();
            }
        }
        model.addAttribute("error", error);
        return resetPage(token, model);
    }
}
