package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.LogisticaClient;
import ar.edu.utn.frba.dds.web.forms.CamionForm;
import jakarta.validation.Valid;
import ar.edu.utn.frba.dds.web.dto.LogisticaDtos;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
        rechazarRepetidos(form, null, errors);
        if (!errors.hasErrors()) {
            try {
                var creado = client.crearCamion(cuerpo(form));
                flash.addFlashAttribute("exito", "Camión guardado.");
                mostrarClave(flash, creado, form.getPatente());
                return "redirect:/admin/camiones";
            } catch (ApiException exception) {
                errors.reject("api", exception.getMessage());
            }
        }
        model.addAttribute("mostrarAlta", true);
        return page(model);
    }

    @GetMapping("/{id}/editar")
    public String edit(@PathVariable String id, Model model, RedirectAttributes flash) {
        try {
            var camion = client.camion(id);
            model.addAttribute("camionForm", CamionForm.desde(camion));
            model.addAttribute("camion", camion);
            model.addAttribute("camionId", id);
            return "admin/camion-editar";
        } catch (ApiException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
            return "redirect:/admin/camiones";
        }
    }

    /** Con el mismo GPS la clave sigue valiendo; con otro, logística genera una nueva y se muestra una sola vez. */
    @PostMapping("/{id}/editar")
    public String update(@PathVariable String id, @Valid @ModelAttribute("camionForm") CamionForm form,
            BindingResult errors, Model model, RedirectAttributes flash) {
        rechazarRepetidos(form, id, errors);
        if (!errors.hasErrors()) {
            try {
                var actualizado = client.actualizarCamion(id, cuerpo(form));
                flash.addFlashAttribute("exito", "Camión actualizado.");
                mostrarClave(flash, actualizado, form.getPatente());
                return "redirect:/admin/camiones";
            } catch (ApiException exception) {
                errors.reject("api", exception.getMessage());
            }
        }
        model.addAttribute("camionId", id);
        try {
            model.addAttribute("camion", client.camion(id));
        } catch (ApiException exception) {
            model.addAttribute("error", exception.getMessage());
        }
        return "admin/camion-editar";
    }

    /**
     * Logística también lo rechaza, pero acá el error queda en el campo y con un mensaje claro. Si el listado no
     * está disponible no se valida: la que decide es logística.
     */
    private void rechazarRepetidos(CamionForm form, String idPropio, BindingResult errors) {
        List<LogisticaDtos.Camion> otros;
        try {
            otros = client.camiones().stream().filter(c -> !c.id().equals(idPropio)).toList();
        } catch (ApiException exception) {
            return;
        }
        if (form.getPatente() != null && otros.stream().anyMatch(c -> form.getPatente().equalsIgnoreCase(c.patente()))) {
            errors.rejectValue("patente", "repetida", "Ya hay un camión con esa patente");
        }
        if (form.getIdentificadorGps() != null && !form.getIdentificadorGps().isBlank()) {
            otros.stream().filter(c -> form.getIdentificadorGps().equals(c.identificadorGps())).findFirst()
                    .ifPresent(c -> errors.rejectValue("identificadorGps", "repetido",
                            "Ese GPS ya está asignado al camión " + c.patente()));
        }
    }

    /** Genera una clave nueva para el GPS (la anterior deja de valer) y la muestra una sola vez. */
    @PostMapping("/{id}/clave-gps")
    public String regenerarClaveGps(@PathVariable String id, RedirectAttributes flash) {
        try {
            var camion = client.regenerarClaveGps(id);
            mostrarClave(flash, camion, camion == null ? null : camion.patente());
        } catch (ApiException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/camiones";
    }

    private static Map<String, Object> cuerpo(CamionForm form) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("patente", form.getPatente());
        cuerpo.put("capacidadVolumen", form.getCapacidadVolumen());
        cuerpo.put("altura", form.getAltura());
        cuerpo.put("capacidadCarga", form.getCapacidadCarga());
        if (form.getIdentificadorGps() != null && !form.getIdentificadorGps().isBlank()) {
            cuerpo.put("dispositivoGPS", Map.of("identificador", form.getIdentificadorGps(), "activo", true,
                    "frecuenciaReporteSegundos", 30));
        }
        return cuerpo;
    }

    /** La clave viaja como atributo flash: se ve en la página siguiente y nunca más (no queda en la URL). */
    private static void mostrarClave(RedirectAttributes flash, LogisticaDtos.Camion camion, String patente) {
        if (camion != null && camion.claveDispositivo() != null) {
            flash.addFlashAttribute("claveGps", Map.of("patente", patente == null ? "" : patente,
                    "identificador", camion.identificadorGps() == null ? "" : camion.identificadorGps(),
                    "clave", camion.claveDispositivo()));
        }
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
