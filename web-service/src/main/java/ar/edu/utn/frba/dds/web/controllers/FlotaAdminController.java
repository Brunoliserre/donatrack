package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.AuthClient;
import ar.edu.utn.frba.dds.web.clients.LogisticaClient;
import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.Camion;
import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.Chofer;
import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.Ruta;
import ar.edu.utn.frba.dds.web.forms.ChoferForm;
import jakarta.validation.Valid;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Choferes (alta con su cuenta y camión fijo) y el listado de rutas, para la administración. */
@Controller
@RequestMapping("/admin")
public class FlotaAdminController {
    private final LogisticaClient logistica;
    private final AuthClient cuentas;

    public FlotaAdminController(LogisticaClient logistica, AuthClient cuentas) {
        this.logistica = logistica;
        this.cuentas = cuentas;
    }

    @GetMapping("/choferes")
    public String choferes(Model model) {
        model.addAttribute("choferForm", ChoferForm.empty());
        return choferesPage(model);
    }

    @PostMapping("/choferes")
    public String crearChofer(@Valid @ModelAttribute("choferForm") ChoferForm form, BindingResult errors,
            Model model, RedirectAttributes flash) {
        if (!errors.hasErrors()) {
            try {
                var nuevo = cuentas.crearChofer(form.getNombre(), form.getEmail(), form.getCamionId());
                flash.addFlashAttribute("exito", "Chofer registrado.");
                // Como la clave del GPS: viaja como atributo flash, se ve una vez y no queda en la URL.
                flash.addFlashAttribute("cuentaChofer", Map.of("nombre", form.getNombre(), "email", nuevo.email(),
                        "password", nuevo.passwordTemporal()));
                return "redirect:/admin/choferes";
            } catch (ApiException exception) {
                errors.reject("api", exception.status() == 400
                        ? "No se pudo crear la cuenta: el correo ya está en uso o el camión no existe."
                        : exception.getMessage());
            }
        }
        model.addAttribute("mostrarAlta", true);
        return choferesPage(model);
    }

    @PostMapping("/choferes/{id}/camion")
    public String asignarCamion(@PathVariable long id, @RequestParam(required = false) String camionId,
            RedirectAttributes flash) {
        logistica.asignarCamionAChofer(id, camionId);
        flash.addFlashAttribute("exito", camionId == null || camionId.isBlank()
                ? "El chofer quedó sin camión." : "Camión asignado.");
        return "redirect:/admin/choferes";
    }

    @GetMapping("/rutas")
    public String rutas(Model model) {
        var camiones = patentes();
        var choferes = logistica.choferes().stream()
                .collect(Collectors.toMap(c -> String.valueOf(c.id()), Chofer::nombre, (a, b) -> a));
        List<Ruta> rutas = logistica.rutas().stream()
                .sorted(Comparator.comparing(Ruta::fechaOperativa, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        model.addAttribute("rutas", rutas);
        model.addAttribute("patentes", camiones);
        model.addAttribute("nombresChoferes", choferes);
        return "admin/rutas";
    }

    /**
     * Pide al planificador las rutas de las donaciones asignadas, sin esperar al proceso de las 3:00. Las rutas
     * aparecen cuando el planificador externo responde (por el webhook de logística), no en el momento.
     */
    @PostMapping("/rutas/planificar")
    public String planificarAhora(RedirectAttributes flash) {
        try {
            var pedido = logistica.planificarAhora();
            if (pedido.sinUbicacion() > 0) {
                // No es un error de la planificación: sin la ubicación de la entidad no se puede ordenar la ruta.
                flash.addFlashAttribute("error", pedido.sinUbicacion() + (pedido.sinUbicacion() == 1
                        ? " donación no se planificó porque su entidad no tiene ubicación."
                        : " donaciones no se planificaron porque su entidad no tiene ubicación.")
                        + " Revisá la dirección de la entidad.");
            }
            if (pedido.donaciones() == 0) {
                flash.addFlashAttribute("exito", "No hay donaciones asignadas pendientes de planificar.");
            } else if (pedido.camiones() == 0) {
                flash.addFlashAttribute("error", "No hay camiones registrados para planificar.");
            } else {
                flash.addFlashAttribute("exito", "Se pidieron las rutas de " + pedido.donaciones() + " donaciones con "
                        + pedido.camiones() + " camiones. Aparecen acá cuando responda el planificador.");
            }
        } catch (ApiException exception) {
            flash.addFlashAttribute("error", exception.status() == 409
                    ? "El planificador externo no respondió. No se pidió ninguna ruta; probá de nuevo más tarde."
                    : exception.getMessage());
        }
        return "redirect:/admin/rutas";
    }

    private String choferesPage(Model model) {
        try {
            model.addAttribute("choferes", logistica.choferes());
            model.addAttribute("camiones", logistica.camiones());
        } catch (ApiException exception) {
            model.addAttribute("choferes", List.of());
            model.addAttribute("camiones", List.of());
            model.addAttribute("error", exception.getMessage());
        }
        return "admin/choferes";
    }

    private Map<String, String> patentes() {
        return logistica.camiones().stream().collect(Collectors.toMap(Camion::id, Camion::patente, (a, b) -> a));
    }
}
