package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.forms.NecesidadForm;
import ar.edu.utn.frba.dds.web.security.CurrentIdentity;
import ar.edu.utn.frba.dds.web.services.SeguimientoService;
import ar.edu.utn.frba.dds.web.services.PageData;
import ar.edu.utn.frba.dds.web.viewmodels.EntregaView;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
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
        List<EntregaView> entregas = PageData.load(model, "entregas",
                () -> seguimiento.paraEntidad(identity.require().businessId()), List.of());
        var camiones = seguimiento.camiones(entregas);
        model.addAttribute("camiones", camiones);
        model.addAttribute("camionesPorRuta", seguimiento.porRuta(entregas, camiones));
        model.addAttribute("entregasEnTraslado", seguimiento.enTraslado(entregas));
        model.addAttribute("entregasOtras", seguimiento.otras(entregas));
        model.addAttribute("ubicacionesUrl", "/entidad/seguimiento/ubicaciones");
        return "entidad/seguimiento";
    }

    /** Las posiciones de los camiones que traen mis entregas, para que el mapa se refresque sin recargar la página. */
    @GetMapping("/seguimiento/ubicaciones")
    @ResponseBody
    public ResponseEntity<?> ubicaciones() {
        try {
            return ResponseEntity.ok(seguimiento.camionesDeEntidad(identity.require().businessId()));
        } catch (ApiException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", exception.getMessage()));
        }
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
        return "redirect:/entidad/donaciones";
    }

    /** Los mismos límites que logística (EvidenciaFotosService), para avisar antes de mandar las fotos. */
    private static final int MAX_FOTOS = 5;
    private static final long MAX_BYTES_FOTO = 5L * 1024 * 1024;

    @PostMapping(value = "/entregas/{rutaId}/{entregaId}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String cargarFotos(@PathVariable String rutaId, @PathVariable String entregaId,
            @RequestParam("fotos") List<MultipartFile> fotos, RedirectAttributes flash) {
        if (fotos.isEmpty() || fotos.stream().anyMatch(MultipartFile::isEmpty)) {
            flash.addFlashAttribute("error", "Seleccioná al menos una foto.");
        } else if (fotos.stream().anyMatch(foto -> !List.of("image/jpeg", "image/png", "image/webp").contains(foto.getContentType()))) {
            flash.addFlashAttribute("error", "Solo se permiten imágenes JPEG, PNG o WebP.");
        } else if (fotos.size() > MAX_FOTOS || fotos.stream().anyMatch(foto -> foto.getSize() > MAX_BYTES_FOTO)) {
            flash.addFlashAttribute("error", "Podés cargar hasta " + MAX_FOTOS + " fotos por entrega, de hasta 5 MB cada una.");
        } else {
            seguimiento.cargarFotos(identity.require().businessId(), rutaId, entregaId, fotos);
            flash.addFlashAttribute("exito", "Fotos cargadas. Podés elegir cuáles publicar.");
        }
        return "redirect:/entidad/donaciones";
    }

    @PostMapping("/entregas/{rutaId}/{entregaId}/fotos/{fotoId}/publicacion")
    public String publicarFoto(@PathVariable String rutaId, @PathVariable String entregaId,
            @PathVariable String fotoId, @RequestParam boolean publicada, RedirectAttributes flash) {
        seguimiento.publicarFoto(identity.require().businessId(), rutaId, entregaId, fotoId, publicada);
        flash.addFlashAttribute("exito", publicada ? "Foto publicada en la galería." : "Foto retirada de la galería.");
        return "redirect:/entidad/donaciones";
    }

    private String page(Model model) {
        PageData.load(model, "catalogo", client::catalogo, List.of());
        try {
            var entidad = client.entidad(identity.require().businessId());
            // Primero las que todavía necesitan donaciones; las satisfechas quedan al final, marcadas.
            model.addAttribute("necesidades", entidad == null ? List.of() : entidad.necesidades().stream()
                    .sorted(java.util.Comparator.comparing((ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Necesidad n) -> !n.abierta())).toList());
        } catch (ApiException exception) {
            model.addAttribute("necesidades", List.of());
            model.addAttribute("error", exception.getMessage());
        }
        return "entidad/necesidades";
    }
}
