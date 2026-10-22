package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.config.AccesoPropio;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CambioEstado;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.matchmaking.RankingNecesidades;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.MatchmakingService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/donaciones")
public class DonacionController {

    private final DonacionService donacionService;
    private final MatchmakingService matchmakingService;

    private final AccesoPropio acceso;

    public DonacionController(DonacionService donacionService, MatchmakingService matchmakingService,
                              AccesoPropio acceso) {
        this.donacionService = donacionService;
        this.matchmakingService = matchmakingService;
        this.acceso = acceso;
    }

    @GetMapping
    public List<Donacion> listar(@RequestParam(required = false) EstadosDonacion estado,
                                 @RequestParam(required = false) String subcategoria,
                                 @RequestParam(required = false) Long donanteId, Authentication auth) {
        // Cada persona ve solo lo suyo, sin importar qué filtros pida.
        return acceso.visibles(donacionService.listarFiltradas(estado, subcategoria, donanteId), auth);
    }

    @GetMapping("/{id}")
    public Donacion obtener(@PathVariable Long id, Authentication auth) {
        Donacion donacion = donacionService.buscarPorId(id);
        acceso.exigirDonacion(donacion, auth);
        return donacion;
    }

    @PutMapping("/{id}")
    public Donacion actualizar(@PathVariable Long id, @RequestBody Donacion donacion) {
        return donacionService.actualizar(id, donacion);
    }

    @GetMapping("/{id}/historial")
    public List<CambioEstado> historial(@PathVariable Long id, Authentication auth) {
        acceso.exigirDonacion(donacionService.buscarPorId(id), auth);
        return donacionService.obtenerHistorial(id);
    }

    @PostMapping("/{id}/lista-para-entregar")
    public Donacion marcarListaParaEntregar(@PathVariable Long id) {
        return donacionService.marcarListaParaEntregar(id);
    }

    @PostMapping("/{id}/iniciar-traslado")
    public Donacion iniciarTraslado(@PathVariable Long id) {
        return donacionService.iniciarTraslado(id);
    }

    @PostMapping("/{id}/confirmar-entrega")
    public Donacion confirmarEntrega(@PathVariable Long id) {
        return donacionService.confirmarEntrega(id);
    }

    @PostMapping("/{id}/reportar-entrega-fallida")
    public Donacion reportarEntregaFallida(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return donacionService.reportarEntregaFallida(id, body.getOrDefault("justificacion", ""));
    }

    @PostMapping("/{id}/marcar-vencida")
    public Donacion marcarVencida(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return donacionService.marcarVencida(id, body.getOrDefault("justificacion", ""));
    }

    @PostMapping("/{id}/ejecutar-matchmaking")
    public RankingNecesidades ejecutarMatchmaking(@PathVariable Long id) {
        return matchmakingService.ejecutarParaDonacion(id);
    }

    @GetMapping("/{id}/ranking")
    public RankingNecesidades obtenerRanking(@PathVariable Long id) {
        return matchmakingService.obtenerRanking(id);
    }

    @PostMapping("/{id}/confirmar-asignacion/{necesidadId}")
    public Donacion confirmarAsignacion(@PathVariable Long id, @PathVariable Long necesidadId) {
        return matchmakingService.confirmarAsignacion(id, necesidadId);
    }
}
