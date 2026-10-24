package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.clients.IncentivosClient;
import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Donacion;
import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Donante;
import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.ImportJob;
import ar.edu.utn.frba.dds.web.forms.CargaForm;
import ar.edu.utn.frba.dds.web.forms.DonanteForm;
import ar.edu.utn.frba.dds.web.security.CurrentIdentity;
import ar.edu.utn.frba.dds.web.services.PageData;
import ar.edu.utn.frba.dds.web.services.PerfilIncentivosService;
import ar.edu.utn.frba.dds.web.services.RankingService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final DonacionesClient client;
    private final IncentivosClient incentivos;
    private final RankingService rankings;
    private final PerfilIncentivosService perfilIncentivos;
    private final CurrentIdentity identity;

    public AdminController(DonacionesClient client, IncentivosClient incentivos, RankingService rankings,
            PerfilIncentivosService perfilIncentivos, CurrentIdentity identity) {
        this.client = client;
        this.incentivos = incentivos;
        this.rankings = rankings;
        this.perfilIncentivos = perfilIncentivos;
        this.identity = identity;
    }

    @GetMapping("/estado-donaciones")
    public String estados(@RequestParam(defaultValue = "") String estado,
            @RequestParam(defaultValue = "") String subcategoria, Model model) {
        PageData.load(model, "donaciones", () -> client.donaciones(null, estado, subcategoria), List.of());
        PageData.load(model, "catalogo", client::catalogo, List.of());
        model.addAttribute("estado", estado);
        model.addAttribute("subcategoria", subcategoria);
        return "admin/estado-donaciones";
    }

    @PostMapping("/donaciones/{id}/estado")
    public String estado(@PathVariable long id, @RequestParam String accion,
            @RequestParam(defaultValue = "") String justificacion, RedirectAttributes flash) {
        if (!Set.of("iniciar-traslado", "confirmar-entrega",
                "reportar-entrega-fallida", "marcar-vencida").contains(accion)
                || justificacion.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (Set.of("reportar-entrega-fallida", "marcar-vencida").contains(accion)
                && justificacion.isBlank()) {
            flash.addFlashAttribute("error", "Ingresá una justificación para esta acción.");
        } else {
            try {
                client.cambiarEstado(id, accion, justificacion);
                flash.addFlashAttribute("exito", "Estado actualizado.");
            } catch (ApiException exception) {
                if (exception.status() != 409) throw exception;
                // El estado cambió desde que se cargó la página (o la acción no corresponde): el dominio la rechazó.
                flash.addFlashAttribute("error",
                        "La donación no puede pasar a ese estado desde el actual. Actualizá la página.");
            }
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
        // Si el catálogo no está disponible, los campos siguen siendo de texto libre (sin sugerencias).
        PageData.load(model, "catalogo", client::catalogo, List.of());
        return "admin/registrar-donante";
    }

    @GetMapping("/donantes/selector")
    @ResponseBody
    public ResponseEntity<ar.edu.utn.frba.dds.web.dto.DonacionesDtos.DonanteSelectorPage> buscarDonantesParaSelector(
            @RequestParam(defaultValue = "") String texto,
            @RequestParam(defaultValue = "0") int pagina) {
        try {
            return ResponseEntity.ok(client.buscarDonantesParaSelector(texto, Math.max(0, pagina), 20));
        } catch (ApiException exception) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        }
    }

    @GetMapping("/asignar-beneficiaria")
    public String asignacion(@RequestParam(required = false) Long donacionId, Model model) {
        PageData.load(model, "donaciones", () -> client.donaciones(null, "EN_DEPOSITO", null), List.of());
        model.addAttribute("donacionId", donacionId);
        if (donacionId != null) {
            var ranking = PageData.load(model, "ranking", () -> client.ranking(donacionId), null);
            @SuppressWarnings("unchecked")
            var enDeposito = (List<Donacion>) model.getAttribute("donaciones");
            enDeposito.stream().filter(d -> donacionId.equals(d.id())).findFirst()
                    .ifPresent(d -> model.addAttribute("donacionSeleccionada", d));
            if (ranking != null && ranking.resultados().isEmpty()) {
                // Para explicar el vacío: qué subcategorías sí tienen necesidades abiertas.
                try {
                    model.addAttribute("subcategoriasConDemanda", subcategoriasConDemanda(client.entidades()));
                } catch (ApiException exception) {
                    model.addAttribute("subcategoriasConDemanda", List.of());
                }
            }
        }
        return "admin/asignar-beneficiaria";
    }

    @PostMapping("/asignar-beneficiaria/matchmaking")
    public String matchmaking(@RequestParam long donacionId, RedirectAttributes flash) {
        client.ejecutarMatchmaking(donacionId);
        flash.addAttribute("donacionId", donacionId);
        return "redirect:/admin/asignar-beneficiaria";
    }

    /** {@code entidad} solo se usa para el mensaje (viene de la propuesta elegida); la asignación es por necesidad. */
    @PostMapping("/asignar-beneficiaria/confirmar")
    public String confirmar(@RequestParam long donacionId, @RequestParam long necesidadId,
            @RequestParam(required = false) String entidad, RedirectAttributes flash) {
        client.asignar(donacionId, necesidadId);
        flash.addFlashAttribute("exito", "Donación #" + donacionId + " asignada"
                + (entidad == null || entidad.isBlank() ? "" : " a " + entidad)
                + ". Pasó a \"Asignación realizada\" y entra en la próxima planificación de rutas.");
        return "redirect:/admin/asignar-beneficiaria";
    }

    /** Nombres de subcategoría con alguna necesidad abierta, sin repetir los que solo difieren en mayúsculas. */
    private static List<String> subcategoriasConDemanda(List<ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Entidad> entidades) {
        var porClave = new java.util.TreeMap<String, String>();
        entidades.stream().flatMap(e -> e.necesidadesAbiertas().stream())
                .filter(n -> n.subcategoria() != null && n.subcategoria().nombre() != null)
                .map(n -> n.subcategoria().nombre().trim())
                .forEach(nombre -> porClave.putIfAbsent(nombre.toLowerCase(java.util.Locale.ROOT), nombre));
        return List.copyOf(porClave.values());
    }

    @GetMapping("/ranking")
    public String ranking(@RequestParam(required = false) String periodo, Model model) {
        String mes = rankings.periodo(periodo).toString();
        model.addAttribute("periodo", mes);
        var ranking = PageData.load(model, "ranking", () -> incentivos.ranking(mes), null);
        // Sin el padrón el ranking igual se muestra, con "Donante #id" en lugar del nombre.
        List<Donante> donantes = ranking == null ? List.of()
                : PageData.load(model, "padron", client::donantes, List.<Donante>of());
        model.addAttribute("filas", ranking == null ? List.of() : rankings.filas(ranking, donantes));
        var globales = PageData.load(model, "globales", incentivos::metricasGlobales, null);
        model.addAttribute("graficoGlobal", globales == null ? List.of()
                : perfilIncentivos.barras(globales.evolucionMensual(), p -> p.periodo(), p -> p.donaciones(),
                        p -> p.misionesCumplidas(), java.time.YearMonth.now()));
        return "admin/ranking";
    }

    /** Cierra el ranking del mes elegido: el podio pasa a mostrarse en la página principal. */
    @PostMapping("/ranking/cerrar")
    public String cerrarMes(@RequestParam(required = false) String periodo, RedirectAttributes flash) {
        String mes = rankings.periodo(periodo).toString();
        try {
            incentivos.cerrarMes(mes);
            flash.addFlashAttribute("exito", "Se cerró el ranking de " + mes
                    + ". Los tres primeros ya se muestran en la página principal.");
        } catch (ApiException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
        }
        flash.addAttribute("periodo", mes);
        return "redirect:/admin/ranking";
    }

    @GetMapping("/importar-csv")
    public String csv(@RequestParam(required = false) String jobId, Model model) {
        if (jobId != null && !jobId.isBlank()) {
            try {
                model.addAttribute("job", client.estadoImportacion(identity.require().businessId(),
                        UUID.fromString(jobId)));
            } catch (IllegalArgumentException exception) {
                model.addAttribute("error", "La importación solicitada no es válida.");
            } catch (ApiException exception) {
                model.addAttribute("error", exception.getMessage());
            }
        }
        return "admin/importar-csv";
    }

    @PostMapping("/importar-csv")
    public String importarCsv(@RequestParam(value = "archivo", required = false) MultipartFile archivo,
            RedirectAttributes flash) throws IOException {
        if (archivo == null || archivo.isEmpty()) {
            flash.addFlashAttribute("error", "Seleccioná un archivo CSV.");
            return "redirect:/admin/importar-csv";
        }
        String original = archivo.getOriginalFilename();
        String nombre = StringUtils.hasText(original) ? StringUtils.cleanPath(original) : "donantes.csv";
        if (!nombre.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            flash.addFlashAttribute("error", "El archivo debe tener extensión .csv.");
            return "redirect:/admin/importar-csv";
        }
        ImportJob job = client.iniciarImportacion(identity.require().businessId(), archivo.getBytes(), nombre);
        if (job == null || job.id() == null) {
            flash.addFlashAttribute("error", "No se pudo iniciar la importación.");
            return "redirect:/admin/importar-csv";
        }
        return "redirect:/admin/importar-csv?jobId=" + job.id();
    }

    @GetMapping("/importar-csv/{jobId}")
    @ResponseBody
    public ResponseEntity<ImportJob> estadoCsv(@PathVariable String jobId) {
        UUID id;
        try {
            id = UUID.fromString(jobId);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().build();
        }
        try {
            ImportJob job = client.estadoImportacion(identity.require().businessId(), id);
            return job == null ? ResponseEntity.status(HttpStatus.BAD_GATEWAY).build()
                    : ResponseEntity.ok(job);
        } catch (ApiException exception) {
            return ResponseEntity.status(exception.status() == 404
                    ? HttpStatus.NOT_FOUND : HttpStatus.BAD_GATEWAY).build();
        }
    }
}
