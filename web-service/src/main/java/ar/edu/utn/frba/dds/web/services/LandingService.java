package ar.edu.utn.frba.dds.web.services;

import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.clients.LogisticaClient;
import ar.edu.utn.frba.dds.web.clients.IncentivosClient;
import ar.edu.utn.frba.dds.web.dto.IncentivosDtos;
import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Landing;
import ar.edu.utn.frba.dds.web.dto.LogisticaDtos;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

@Service
public class LandingService {
    private final DonacionesClient donaciones;
    private final LogisticaClient logistica;
    private final IncentivosClient incentivos;

    public LandingService(DonacionesClient donaciones, LogisticaClient logistica, IncentivosClient incentivos) {
        this.donaciones = donaciones;
        this.logistica = logistica;
        this.incentivos = incentivos;
    }

    public void populate(Model model) {
        Landing datos = PageData.load(model, "entregadas", donaciones::landingPublico, null);
        boolean disponible = datos != null && !model.containsAttribute("entregadasError");
        if (!disponible && !model.containsAttribute("entregadasError")) {
            model.addAttribute("entregadasError", "No se pudo consultar donaciones");
        }

        model.addAttribute("totalEntregadas",
                disponible ? Math.toIntExact(datos.donacionesEntregadas()) : null);
        model.addAttribute("totalBienes", disponible ? datos.bienesDistribuidos() : null);
        model.addAttribute("totalDonantes",
                disponible ? Math.toIntExact(datos.donantesRegistrados()) : null);
        model.addAttribute("recientes", disponible ? datos.recientes() : List.of());
        model.addAttribute("puntosMapa", disponible ? datos.mapa() : List.of());
        model.addAttribute("fechasIncompletas", disponible && Boolean.TRUE.equals(datos.fechasIncompletas()));

        Object errorDonaciones = model.getAttribute("entregadasError");
        if (errorDonaciones != null) {
            model.addAttribute("totalDonantesError", errorDonaciones);
        }

        LogisticaDtos.Landing entidades = PageData.load(model, "entidadesConEntrega",
                logistica::landingPublico, null);
        boolean entidadesDisponibles = entidades != null
                && !model.containsAttribute("entidadesConEntregaError");
        if (!entidadesDisponibles && !model.containsAttribute("entidadesConEntregaError")) {
            model.addAttribute("entidadesConEntregaError", "No se pudo consultar logística");
        }
        model.addAttribute("totalEntidades",
                entidadesDisponibles ? entidades.entidadesBeneficiadas() : null);

        PageData.load(model, "galeria", () -> logistica.galeria(12), List.of());

        // El podio del último mes cerrado. Si incentivos no responde o no hay cierre, la sección no se muestra.
        IncentivosDtos.Destacados podio = PageData.load(model, "podio", incentivos::destacados, null);
        model.addAttribute("destacados", podio == null ? List.of() : podio.destacados());
        model.addAttribute("periodoPodio", podio == null || podio.periodo() == null ? null
                : PerfilIncentivosService.etiqueta(java.time.YearMonth.parse(podio.periodo())));
    }
}
