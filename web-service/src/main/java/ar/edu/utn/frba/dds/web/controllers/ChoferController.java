package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.LogisticaClient;
import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.Ruta;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** La aplicación del chofer: las rutas de su camión y el aviso de que arranca el recorrido. */
@Controller
@RequestMapping("/chofer")
public class ChoferController {
    /** Las que todavía le sirven: por iniciar o en curso. Las finalizadas o canceladas no se muestran. */
    private static final Set<String> VIGENTES = Set.of("PLANIFICADA", "INICIADA");

    private final LogisticaClient client;

    public ChoferController(LogisticaClient client) { this.client = client; }

    @GetMapping("/rutas")
    public String rutas(Model model) {
        var chofer = client.miChofer();
        // Logística ya devuelve solo las rutas del camión del chofer.
        List<Ruta> rutas = client.rutas().stream().filter(r -> VIGENTES.contains(r.estado()))
                .sorted(Comparator.comparing((Ruta r) -> !"INICIADA".equals(r.estado()))
                        .thenComparing(Ruta::fechaOperativa, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        model.addAttribute("chofer", chofer);
        model.addAttribute("rutas", rutas);
        // Un recorrido por vez: con una ruta en curso, las planificadas esperan (logística también lo exige).
        model.addAttribute("hayRutaEnCurso", rutas.stream().anyMatch(Ruta::enCurso));
        return "chofer/rutas";
    }

    /** Las entregas pasan a "En traslado" y se avisa a las entidades y donantes. */
    @PostMapping("/rutas/{id}/iniciar")
    public String iniciar(@PathVariable String id, RedirectAttributes flash) {
        try {
            client.iniciarRuta(id);
            flash.addFlashAttribute("exito", "Ruta iniciada. Las entregas pasaron a \"En traslado\". ¡Buen viaje!");
        } catch (ApiException exception) {
            flash.addFlashAttribute("error", exception.status() == 409
                    ? "No se pudo iniciar: la ruta ya fue iniciada o el camión tiene otra ruta en curso."
                    : exception.getMessage());
        }
        return "redirect:/chofer/rutas";
    }

    /** El chofer reporta que una entrega en traslado no pudo concretarse, con motivo. */
    @PostMapping("/rutas/{rutaId}/entregas/{entregaId}/no-recibida")
    public String informarNoRecibida(@PathVariable String rutaId, @PathVariable String entregaId,
            @RequestParam(defaultValue = "") String motivo, RedirectAttributes flash) {
        String limpio = motivo.trim();
        if (limpio.isEmpty() || limpio.length() > 500) {
            flash.addFlashAttribute("error", "Ingresá un motivo de hasta 500 caracteres para reportar la entrega fallida.");
        } else {
            try {
                client.recepcion(rutaId, entregaId, false, limpio);
                flash.addFlashAttribute("exito", "Entrega reportada como fallida.");
            } catch (ApiException exception) {
                flash.addFlashAttribute("error", exception.getMessage());
            }
        }
        return "redirect:/chofer/rutas";
    }
}
