package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.forms.CargaForm;
import ar.edu.utn.frba.dds.web.forms.DonanteForm;
import ar.edu.utn.frba.dds.web.security.CurrentIdentity;
import ar.edu.utn.frba.dds.web.services.PageData;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final DonacionesClient client;
    private final CurrentIdentity identity;

    public AdminController(DonacionesClient client, CurrentIdentity identity) {
        this.client = client;
        this.identity = identity;
    }

    @GetMapping("/estado-donaciones")
    public String estados(@RequestParam(defaultValue = "") String estado,
            @RequestParam(defaultValue = "") String subcategoria, Model model) {
        PageData.load(model, "donaciones", () -> client.donaciones(null, estado, subcategoria), List.of());
        model.addAttribute("estado", estado);
        model.addAttribute("subcategoria", subcategoria);
        return "admin/estado-donaciones";
    }

    @PostMapping("/donaciones/{id}/estado")
    public String estado(@PathVariable long id, @RequestParam String accion,
            @RequestParam(defaultValue = "") String justificacion, RedirectAttributes flash) {
        if (!Set.of("lista-para-entregar", "iniciar-traslado", "confirmar-entrega",
                "reportar-entrega-fallida", "marcar-vencida").contains(accion)
                || justificacion.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (Set.of("reportar-entrega-fallida", "marcar-vencida").contains(accion)
                && justificacion.isBlank()) {
            flash.addFlashAttribute("error", "Ingresá una justificación para esta acción.");
        } else {
            client.cambiarEstado(id, accion, justificacion);
            flash.addFlashAttribute("exito", "Estado actualizado.");
        }
        return "redirect:/admin/estado-donaciones";
    }

    @GetMapping("/registrar-donante")
    public String registrar(Model model) {
        model.addAttribute("donanteForm", DonanteForm.empty());
        model.addAttribute("cargaForm", CargaForm.empty());
        return registroPage(model);
    }

    @PostMapping("/registrar-donante")
    public String registrar(@Valid @ModelAttribute("donanteForm") DonanteForm form,
            BindingResult errors, Model model, RedirectAttributes flash) {
        if ("HUMANO".equals(form.getTipoDonante()) && form.getFechaNacimiento() == null) {
            errors.rejectValue("fechaNacimiento", "required", "Ingresá la fecha de nacimiento.");
        }
        if ("JURIDICO".equals(form.getTipoDonante()) && (form.getTipoJuridico() == null || form.getTipoJuridico().isBlank())) {
            errors.rejectValue("tipoJuridico", "required", "Seleccioná el tipo jurídico.");
        }
        if (!errors.hasErrors()) {
            try {
                client.registrarDonante(identity.require().businessId(), form.request());
                flash.addFlashAttribute("exito", "Donante registrado. No se creó una cuenta de acceso.");
                return "redirect:/admin/registrar-donante";
            } catch (ApiException exception) {
                errors.reject("api", exception.getMessage());
            }
        }
        model.addAttribute("cargaForm", CargaForm.empty());
        return registroPage(model);
    }

    @PostMapping("/cargar-donacion")
    public String cargar(@Valid @ModelAttribute("cargaForm") CargaForm form,
            BindingResult errors, Model model, RedirectAttributes flash) {
        for (int i = 0; form.getBienes() != null && i < form.getBienes().size(); i++) {
            var bien = form.getBienes().get(i);
            if (bien != null && bien.isPerecedera() && bien.getFechaDeVencimiento() == null) {
                errors.rejectValue("bienes[" + i + "].fechaDeVencimiento", "required",
                        "Ingresá el vencimiento del bien perecedero.");
            }
        }
        if (!errors.hasErrors()) {
            try {
                client.cargar(identity.require().businessId(), form.getDonanteId(), form.request());
                flash.addFlashAttribute("exito", "Carga de donación registrada.");
                return "redirect:/admin/registrar-donante";
            } catch (ApiException exception) {
                errors.reject("api", exception.getMessage());
            }
        }
        model.addAttribute("donanteForm", DonanteForm.empty());
        return registroPage(model);
    }

    private String registroPage(Model model) {
        try {
            model.addAttribute("donantes", client.donantes());
        } catch (ApiException exception) {
            model.addAttribute("donantes", List.of());
            model.addAttribute("error", exception.getMessage());
        }
        return "admin/registrar-donante";
    }

    @GetMapping("/asignar-beneficiaria")
    public String asignacion(@RequestParam(required = false) Long donacionId, Model model) {
        PageData.load(model, "donaciones", () -> client.donaciones(null, "EN_DEPOSITO", null), List.of());
        model.addAttribute("donacionId", donacionId);
        if (donacionId != null) {
            PageData.load(model, "ranking", () -> client.ranking(donacionId), null);
        }
        return "admin/asignar-beneficiaria";
    }

    @PostMapping("/asignar-beneficiaria/matchmaking")
    public String matchmaking(@RequestParam long donacionId, RedirectAttributes flash) {
        client.ejecutarMatchmaking(donacionId);
        flash.addAttribute("donacionId", donacionId);
        return "redirect:/admin/asignar-beneficiaria";
    }

    @PostMapping("/asignar-beneficiaria/confirmar")
    public String confirmar(@RequestParam long donacionId, @RequestParam long necesidadId,
            RedirectAttributes flash) {
        client.asignar(donacionId, necesidadId);
        flash.addFlashAttribute("exito", "Asignación confirmada.");
        return "redirect:/admin/asignar-beneficiaria";
    }

    @GetMapping("/ranking")
    public String ranking() { return "admin/ranking"; }

    @GetMapping("/importar-csv")
    public String csv() { return "admin/importar-csv"; }
}
