package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.config.AccesoPropio;
import org.springframework.security.core.Authentication;
import ar.edu.utn.frba.dds.logistica.dto.EntregaResponseDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.services.RutaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rutas")
public class RutaController {

    private final RutaService rutaService;

    private final AccesoPropio acceso;

    public RutaController(RutaService rutaService, AccesoPropio acceso) {
        this.rutaService = rutaService;
        this.acceso = acceso;
    }

    @GetMapping
    public List<RutaReparto> listar(Authentication auth) {
        // Cada persona ve las rutas recortadas a sus entregas; un administrador, todo.
        return acceso.visibles(rutaService.listarTodas(), auth);
    }

    @GetMapping("/{id}")
    public RutaReparto obtener(@PathVariable String id, Authentication auth) {
        return acceso.visible(rutaService.buscarPorId(id), auth);
    }

    @PostMapping
    public RutaReparto crear(@RequestBody RutaReparto ruta) {
        return rutaService.crear(ruta);
    }

    @PutMapping("/{id}")
    public RutaReparto actualizar(@PathVariable String id, @RequestBody RutaReparto ruta) {
        return rutaService.actualizar(id, ruta);
    }

    @PostMapping("/{id}/iniciar")
    public RutaReparto iniciar(@PathVariable String id, @RequestBody Map<String, String> body) {
        return rutaService.iniciarRuta(id, body.get("identificadorChofer"));
    }

    @PostMapping("/{rutaId}/entregas/{entregaId}/confirmar-recepcion")
    public EntregaResponseDTO confirmarRecepcion(@PathVariable String rutaId, @PathVariable String entregaId,
                                                 Authentication auth) {
        acceso.exigirEntrega(rutaService.buscarEntrega(entregaId), auth);
        return EntregaResponseDTO.desde(rutaService.confirmarRecepcion(entregaId));
    }

    @PostMapping("/{rutaId}/entregas/{entregaId}/no-recibida")
    public EntregaResponseDTO informarNoRecibida(@PathVariable String rutaId, @PathVariable String entregaId,
                                                 @RequestBody Map<String, String> body, Authentication auth) {
        acceso.exigirEntrega(rutaService.buscarEntrega(entregaId), auth);
        return EntregaResponseDTO.desde(rutaService.informarNoRecibida(entregaId, body.get("motivo")));
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable String id) {
        rutaService.eliminar(id);
    }
}