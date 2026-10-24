package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.clients.IncentivosClient;
import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Donacion;
import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.MisionEstado;
import ar.edu.utn.frba.dds.web.security.CurrentIdentity;
import ar.edu.utn.frba.dds.web.services.DonacionesViewService;
import ar.edu.utn.frba.dds.web.services.SeguimientoService;
import ar.edu.utn.frba.dds.web.services.PageData;
import ar.edu.utn.frba.dds.web.services.PerfilIncentivosService;
import ar.edu.utn.frba.dds.web.viewmodels.EntregaView;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/donante")
public class DonanteController {
    private final DonacionesClient donaciones;
    private final IncentivosClient incentivos;
    private final CurrentIdentity identity;
    private final DonacionesViewService views;
    private final SeguimientoService seguimiento;
    private final PerfilIncentivosService perfilIncentivos;

    public DonanteController(DonacionesClient donaciones, IncentivosClient incentivos,
            CurrentIdentity identity, DonacionesViewService views, SeguimientoService seguimiento,
            PerfilIncentivosService perfilIncentivos) {
        this.donaciones = donaciones;
        this.incentivos = incentivos;
        this.identity = identity;
        this.views = views;
        this.seguimiento = seguimiento;
        this.perfilIncentivos = perfilIncentivos;
    }

    @GetMapping("/donaciones")
    public String donaciones(@RequestParam(defaultValue = "") String estado,
            @RequestParam(defaultValue = "") String subcategoria,
            @RequestParam(defaultValue = "") String categoria, Model model) {
        long id = identity.require().businessId();
        List<Donacion> datos = PageData.load(model, "donaciones", () -> donaciones.donaciones(id, estado, subcategoria).stream()
                .filter(d -> d.donante() != null && Long.valueOf(id).equals(d.donante().id())).toList(), List.of());
        PageData.load(model, "catalogo", donaciones::catalogo, List.of());
        var categorias = new java.util.TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        categorias.addAll(List.of("Alimentos", "Mobiliario", "Vestimenta"));
        datos.stream().filter(d -> d.subcategoria() != null && d.subcategoria().categoria() != null)
                .map(d -> d.subcategoria().categoria().nombre()).filter(java.util.Objects::nonNull)
                .forEach(categorias::add);
        model.addAttribute("categorias", categorias);
        model.addAttribute("categoria", categoria);
        model.addAttribute("donaciones", datos.stream().filter(d -> categoria.isBlank()
                || (d.subcategoria() != null && d.subcategoria().categoria() != null
                && categoria.equalsIgnoreCase(d.subcategoria().categoria().nombre()))).toList());
        model.addAttribute("estado", estado);
        model.addAttribute("subcategoria", subcategoria);
        return "donante/donaciones";
    }

    @GetMapping("/donaciones/{id}/historial")
    public String historial(@PathVariable long id, Model model) {
        model.addAttribute("donacionId", id);
        var propia = PageData.load(model, "donacion", () -> views.propia(id, identity.require().businessId()), null);
        if (propia != null) PageData.load(model, "historial", () -> donaciones.historial(id), List.of());
        else model.addAttribute("historial", List.of());
        return "donante/historial";
    }

    @GetMapping("/entidades")
    public String entidades(Model model) {
        PageData.load(model, "entidades", donaciones::entidades, List.of());
        return "donante/entidades";
    }

    @GetMapping("/incentivos")
    public String incentivos(Model model) {
        long id = identity.require().businessId();
        var metricas = PageData.load(model, "metricas", () -> incentivos.metricas(id), null);
        var misiones = PageData.load(model, "misiones", () -> incentivos.misiones(id), List.<MisionEstado>of());
        PageData.load(model, "insignias", () -> incentivos.insignias(id), List.of());
        model.addAttribute("vista", perfilIncentivos.vista(metricas, misiones, YearMonth.now()));
        return "donante/incentivos";
    }

    /** Mostrar u ocultar una insignia: las visibles aparecen junto al nombre en el podio público del mes. */
    @PostMapping("/incentivos/insignias/{insigniaId}")
    public String visibilidadInsignia(@PathVariable long insigniaId, @RequestParam boolean visible,
            RedirectAttributes flash) {
        try {
            incentivos.cambiarVisibilidad(identity.require().businessId(), insigniaId, visible);
            flash.addFlashAttribute("exito", visible ? "La insignia ahora es visible en tu perfil."
                    : "La insignia quedó oculta.");
        } catch (ApiException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/donante/incentivos";
    }

    @GetMapping("/seguimiento")
    public String seguimiento(Model model) {
        List<EntregaView> entregas = PageData.load(model, "entregas",
                () -> seguimiento.paraDonante(identity.require().businessId()), List.of());
        var camiones = seguimiento.camiones(entregas);
        model.addAttribute("camiones", camiones);
        model.addAttribute("camionesPorRuta", seguimiento.porRuta(entregas, camiones));
        model.addAttribute("entregasEnTraslado", seguimiento.enTraslado(entregas));
        model.addAttribute("entregasOtras", seguimiento.otras(entregas));
        model.addAttribute("ubicacionesUrl", "/donante/seguimiento/ubicaciones");
        return "donante/seguimiento";
    }

    /** Las posiciones de los camiones de mis entregas activas, para que el mapa se refresque sin recargar la página. */
    @GetMapping("/seguimiento/ubicaciones")
    @ResponseBody
    public ResponseEntity<?> ubicaciones() {
        try {
            return ResponseEntity.ok(seguimiento.camionesDeDonante(identity.require().businessId()));
        } catch (ApiException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", exception.getMessage()));
        }
    }
}
