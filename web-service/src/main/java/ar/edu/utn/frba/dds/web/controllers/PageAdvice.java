package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.security.CurrentIdentity;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class PageAdvice {
    private final CurrentIdentity identity;
    private final Environment environment;

    public PageAdvice(CurrentIdentity identity, Environment environment) {
        this.identity = identity;
        this.environment = environment;
    }

    @ModelAttribute
    public void common(Model model, HttpServletRequest request) {
        model.addAttribute("usuario", identity.find().orElse(null));
        model.addAttribute("devMode", environment.acceptsProfiles(Profiles.of("dev")));
        model.addAttribute("currentPath", request.getRequestURI());
        model.addAttribute("estados", new String[] {"EN_DEPOSITO", "ASIGNACION_REALIZADA",
                "LISTO_PARA_ENTREGAR", "EN_TRASLADO", "ENTREGADA", "ENTREGA_FALLIDA", "VENCIDA"});
    }

    @ExceptionHandler(org.springframework.security.authentication.CredentialsExpiredException.class)
    public String expired(jakarta.servlet.http.HttpServletRequest request) {
        if (request.getSession(false) != null) request.getSession(false).invalidate();
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        return "redirect:/auth/login";
    }

    @ExceptionHandler(ApiException.class)
    public String apiFailure(ApiException exception, Model model, HttpServletRequest request,
            HttpServletResponse response, RedirectAttributes flash) {
        // Fallos de acciones: volver a la pantalla de origen sin repetir la escritura.
        if (request.getMethod().equals("POST")) {
            String path = request.getRequestURI().substring(request.getContextPath().length());
            String target = path.startsWith("/admin/asignar-beneficiaria") ? "/admin/asignar-beneficiaria"
                    : path.startsWith("/admin/importar-csv") ? "/admin/importar-csv"
                    : path.startsWith("/admin/camiones") ? "/admin/camiones"
                    : path.startsWith("/admin/choferes") ? "/admin/choferes"
                    : path.startsWith("/chofer/") ? "/chofer/rutas"
                    : path.startsWith("/entidad/necesidades") ? "/entidad/necesidades"
                    : path.startsWith("/entidad/recepcion") || path.startsWith("/entidad/entregas") ? "/entidad/donaciones"
                    : path.startsWith("/entidad/") ? "/entidad/seguimiento" : "/admin/estado-donaciones";
            flash.addFlashAttribute("error", exception.getMessage());
            return "redirect:" + target;
        }
        response.setStatus(HttpStatus.BAD_GATEWAY.value());
        model.addAttribute("mensaje", exception.getMessage());
        return "error/integracion";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String uploadTooLarge(HttpServletRequest request, RedirectAttributes flash) {
        if (request.getRequestURI().substring(request.getContextPath().length()).startsWith("/entidad/")) {
            flash.addFlashAttribute("error", "Podés cargar hasta 5 fotos por entrega, de hasta 5 MB cada una.");
            return "redirect:/entidad/donaciones";
        }
        flash.addFlashAttribute("error", "El archivo supera el límite de 10 MB.");
        return "redirect:/admin/importar-csv";
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden(Model model) {
        model.addAttribute("mensaje", "No tenés permiso para acceder a este recurso.");
        return "error/integracion";
    }
}
