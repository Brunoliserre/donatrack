package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.forms.NecesidadForm;
import ar.edu.utn.frba.dds.web.security.CurrentIdentity;
import ar.edu.utn.frba.dds.web.services.SeguimientoService;
import ar.edu.utn.frba.dds.web.services.PageData;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/entidad")
public class EntidadController {
    private final DonacionesClient client;
    private final CurrentIdentity identity;
    private final SeguimientoService seguimiento;

    public EntidadController(DonacionesClient client, CurrentIdentity identity, SeguimientoService seguimiento) {
        this.client = client;
        this.identity = identity;
        this.seguimiento = seguimiento;
    }

    @GetMapping("/necesidades")
    public String necesidades(Model model) {
        model.addAttribute("necesidadForm", NecesidadForm.empty());
        return page(model);
    }

    @PostMapping("/necesidades")
    public String crear(@Valid @ModelAttribute("necesidadForm") NecesidadForm form,
            BindingResult errors, Model model, RedirectAttributes flash) {
        if ("recurrente".equals(form.getTipo())) {
            if (form.getDuracionDiasPeriodo() == null) {
                errors.rejectValue("duracionDiasPeriodo", "required", "Ingresá la duración en días.");
            }
            if (form.getFechaInicioPeriodo() == null) {
                errors.rejectValue("fechaInicioPeriodo", "required", "Ingresá el inicio del período.");
            }
        }
        if (!errors.hasErrors()) {
            try {
                client.crearNecesidad(identity.require().businessId(), form.getTipo(), form.request());
                flash.addFlashAttribute("exito", "Necesidad registrada.");
                return "redirect:/entidad/necesidades";
            } catch (ApiException exception) {
                errors.reject("api", exception.getMessage());
            }
        }
        return page(model);
    }

    @PostMapping("/necesidades/{id}/eliminar")
    public String eliminar(@PathVariable long id, RedirectAttributes flash) {
        var entidad = client.entidad(identity.require().businessId());
        if (entidad == null || entidad.necesidades().stream().noneMatch(n -> Long.valueOf(id).equals(n.id()))) {
            throw new AccessDeniedException("La necesidad no pertenece a esta entidad.");
        }
        client.eliminarNecesidad(id);
        flash.addFlashAttribute("exito", "Necesidad eliminada.");
        return "redirect:/entidad/necesidades";
    }

    @GetMapping("/donaciones")
    public String donaciones(Model model) {
        PageData.load(model, "asignadas", () -> seguimiento.donacionesEntidad(identity.require().businessId()), List.of());
        return "entidad/donaciones";
    }

    @GetMapping("/seguimiento")
    public String seguimiento(Model model) {
        PageData.load(model, "entregas", () -> seguimiento.paraEntidad(identity.require().businessId()), List.of());
        return "entidad/seguimiento";
    }

    @PostMapping("/recepcion")
    public String recepcion(@RequestParam String rutaId, @RequestParam String entregaId,
            @RequestParam boolean recibida, @RequestParam(defaultValue = "") String motivo,
            RedirectAttributes flash) {
        if ((!recibida && motivo.isBlank()) || motivo.length() > 500) {
            flash.addFlashAttribute("error", "Ingresá un motivo de hasta 500 caracteres para informar una entrega no recibida.");
        } else {
            seguimiento.recepcion(identity.require().businessId(), rutaId, entregaId, recibida, motivo);
            flash.addFlashAttribute("exito", "Recepción actualizada.");
        }
        return "redirect:/entidad/seguimiento";
    }

    private String page(Model model) {
        try {
            var entidad = client.entidad(identity.require().businessId());
            model.addAttribute("necesidades", entidad == null ? List.of() : entidad.necesidades());
        } catch (ApiException exception) {
            model.addAttribute("necesidades", List.of());
            model.addAttribute("error", exception.getMessage());
        }
        return "entidad/necesidades";
    }
}
