package ar.edu.utn.frba.dds.incentivos_service.controllers;

import ar.edu.utn.frba.dds.incentivos_service.dto.InsigniaObtenidaResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.MetricasActividadResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.MisionEstadoResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.VisibilidadInsigniaRequest;
import ar.edu.utn.frba.dds.incentivos_service.dto.MisionCompletadaResponse;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.services.IncentivosService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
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

    /** Todas las misiones en orden: cumplidas, la que está en curso (con su progreso) y las bloqueadas. */
    @GetMapping("/misiones/estado")
    public List<MisionEstadoResponse> estadoDeMisiones(@PathVariable Long donanteId) {
        PerfilIncentivosDonante perfil = incentivosService.obtenerPerfil(donanteId);
        return perfil.getProgresos().stream()
                .sorted(Comparator.comparingInt(progreso -> progreso.getMision().getOrdenSecuencial()))
                .map(MisionEstadoResponse::desde)
                .toList();
    }

    @GetMapping("/insignias")
    public List<InsigniaObtenidaResponse> insignias(@PathVariable Long donanteId) {
        PerfilIncentivosDonante perfil = incentivosService.obtenerPerfil(donanteId);
        return perfil.getInsigniasObtenidas().stream()
                .map(i -> InsigniaObtenidaResponse.desde(i, perfil.getNombreUsuario()))
                .toList();
    }

    /** Mostrar u ocultar en el perfil una insignia obtenida. 404 si el donante no la obtuvo. */
    @PatchMapping("/insignias/{insigniaId}")
    public InsigniaObtenidaResponse cambiarVisibilidad(@PathVariable Long donanteId, @PathVariable Long insigniaId,
                                                       @RequestBody VisibilidadInsigniaRequest pedido) {
        if (pedido == null || pedido.visible() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta indicar \"visible\": true o false.");
        }
        return incentivosService.cambiarVisibilidad(donanteId, insigniaId, pedido.visible())
                .map(InsigniaObtenidaResponse::desde)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El donante no obtuvo esa insignia."));
    }
}
