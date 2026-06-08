package ar.edu.utn.frba.dds.incentivos_service.controllers;

import ar.edu.utn.frba.dds.incentivos_service.dto.InsigniaObtenidaResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.MetricasActividadResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.MisionCompletadaResponse;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.services.IncentivosService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/donantes/{donanteId}")
public class IncentivosController {

    private final IncentivosService incentivosService;

    public IncentivosController(IncentivosService incentivosService) {
        this.incentivosService = incentivosService;
    }

    @GetMapping("/metricas")
    public MetricasActividadResponse metricas(@PathVariable Long donanteId) {
        return MetricasActividadResponse.desde(incentivosService.obtenerPerfil(donanteId));
    }

    @GetMapping("/misiones")
    public List<MisionCompletadaResponse> misionesCompletadas(@PathVariable Long donanteId) {
        PerfilIncentivosDonante perfil = incentivosService.obtenerPerfil(donanteId);
        return perfil.getProgresos().stream()
                .filter(progreso -> progreso.isCompletada())
                .map(MisionCompletadaResponse::desde)
                .toList();
    }

    @GetMapping("/insignias")
    public List<InsigniaObtenidaResponse> insignias(@PathVariable Long donanteId) {
        PerfilIncentivosDonante perfil = incentivosService.obtenerPerfil(donanteId);
        return perfil.getInsigniasObtenidas().stream()
                .map(InsigniaObtenidaResponse::desde)
                .toList();
    }
}
