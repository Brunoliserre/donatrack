package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.dto.EntregaRequestDTO;
import ar.edu.utn.frba.dds.logistica.dto.EntregaResponseDTO;
import ar.edu.utn.frba.dds.logistica.services.EntregaService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;

@RestController
@RequestMapping("/entregas")
public class EntregaController {

    private final EntregaService entregaService;

    public EntregaController(EntregaService entregaService) {
        this.entregaService = entregaService;
    }

    @GetMapping
    public List<EntregaResponseDTO> listar() {
        return entregaService.listarTodas().stream()
                .map(EntregaResponseDTO::desde)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public EntregaResponseDTO obtener(@PathVariable Long id) {
        return EntregaResponseDTO.desde(entregaService.buscarPorId(id));
    }

    @PostMapping
    public EntregaResponseDTO crear(@RequestBody EntregaRequestDTO request) {
        return EntregaResponseDTO.desde(entregaService.crear(request.aEntrega()));
    }

    @PutMapping("/{id}")
    public EntregaResponseDTO actualizar(@PathVariable Long id, @RequestBody EntregaRequestDTO request) {
        return EntregaResponseDTO.desde(entregaService.actualizar(id, request.aEntrega()));
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        entregaService.eliminar(id);
    }

    @PostMapping("/{id}/confirmar-recepcion")
    public EntregaResponseDTO confirmarRecepcion(@PathVariable Long id) {
        return EntregaResponseDTO.desde(entregaService.confirmarRecepcion(id));
    }

    @PostMapping("/{id}/no-recibida")
    public EntregaResponseDTO informarNoRecibida(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return EntregaResponseDTO.desde(entregaService.informarNoRecibida(id, body.get("motivo")));
    }

    @PostMapping("/{id}/no-satisfactoria")
    public EntregaResponseDTO registrarNoSatisfactoria(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return EntregaResponseDTO.desde(entregaService.registrarNoSatisfactoria(id, body.get("motivo")));
    }

    @PostMapping("/{id}/volver-pendiente")
    public EntregaResponseDTO volverAPendiente(@PathVariable Long id) {
        return EntregaResponseDTO.desde(entregaService.volverAPendiente(id));
    }

    @GetMapping("/pendientes-revision")
    public List<EntregaResponseDTO> listarPendientesRevision() {
        return entregaService.listarParaRevisionAdmin().stream()
                .map(EntregaResponseDTO::desde)
                .collect(Collectors.toList());
    }

    @PostMapping("/{id}/revisar-y-replanificar")
    public EntregaResponseDTO revisarYReplanificar(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String dictamen = (body != null && body.containsKey("dictamen")) ? body.get("dictamen") : "Aprobada para replanificación por administración";
        return EntregaResponseDTO.desde(entregaService.revisarYReplanificar(id, dictamen));
    }
}
