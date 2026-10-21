package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.LogisticaClient;
import ar.edu.utn.frba.dds.web.forms.CamionForm;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/camiones")
public class CamionController {
    private final LogisticaClient client;

    public CamionController(LogisticaClient client) { this.client = client; }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("camionForm", CamionForm.empty());
        return page(model);
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("camionForm") CamionForm form,
            BindingResult errors, Model model, RedirectAttributes flash) {
        if (!errors.hasErrors()) {
            try {
                client.crearCamion(java.util.Map.of("patente", form.getPatente(),
                        "capacidadVolumen", form.getCapacidadVolumen(), "altura", form.getAltura(),
                        "capacidadCarga", form.getCapacidadCarga()));
                flash.addFlashAttribute("exito", "Camión guardado.");
                return "redirect:/admin/camiones";
            } catch (ApiException exception) {
                errors.reject("api", exception.getMessage());
            }
        }
        model.addAttribute("mostrarAlta", true);
        return page(model);
    }

    @PostMapping("/{id}/eliminar")
    public String delete(@PathVariable String id, RedirectAttributes flash) {
        client.eliminarCamion(id);
        flash.addFlashAttribute("exito", "Camión eliminado.");
        return "redirect:/admin/camiones";
    }

    private String page(Model model) {
        try {
            model.addAttribute("camiones", client.camiones());
        } catch (ApiException exception) {
            model.addAttribute("camiones", List.of());
            model.addAttribute("error", exception.getMessage());
        }
        return "admin/camiones";
    }
}
