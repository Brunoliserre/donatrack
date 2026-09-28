package ar.edu.utn.frba.dds.logistica.controllers;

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

    public RutaController(RutaService rutaService) {
        this.rutaService = rutaService;
    }

    @GetMapping
    public List<RutaReparto> listar() {
        return rutaService.listarTodas();
    }

    @GetMapping("/{id}")
    public RutaReparto obtener(@PathVariable String id) {
        return rutaService.buscarPorId(id);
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
    public EntregaResponseDTO confirmarRecepcion(@PathVariable String rutaId, @PathVariable String entregaId) {
        return EntregaResponseDTO.desde(rutaService.confirmarRecepcion(entregaId));
    }

    @PostMapping("/{rutaId}/entregas/{entregaId}/no-recibida")
    public EntregaResponseDTO informarNoRecibida(@PathVariable String rutaId, @PathVariable String entregaId, @RequestBody Map<String, String> body) {
        return EntregaResponseDTO.desde(rutaService.informarNoRecibida(entregaId, body.get("motivo")));
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable String id) {
        rutaService.eliminar(id);
    }
}