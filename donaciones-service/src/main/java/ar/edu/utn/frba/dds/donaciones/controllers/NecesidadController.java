package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadRecurrente;
import ar.edu.utn.frba.dds.donaciones.services.NecesidadService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/necesidades")
public class NecesidadController {

    private final NecesidadService necesidadService;

    public NecesidadController(NecesidadService necesidadService) {
        this.necesidadService = necesidadService;
    }

    @GetMapping
    public List<Necesidad> listar() {
        return necesidadService.listarTodas();
    }

    @GetMapping("/{id}")
    public Necesidad obtener(@PathVariable Long id) {
        return necesidadService.buscarPorId(id);
    }

    @PostMapping("/entidad/{entidadId}/extraordinaria")
    public Necesidad registrarExtraordinaria(@PathVariable Long entidadId,
                                             @RequestBody NecesidadExtraordinaria necesidad) {
        return necesidadService.registrar(entidadId, necesidad);
    }

    @PostMapping("/entidad/{entidadId}/recurrente")
    public Necesidad registrarRecurrente(@PathVariable Long entidadId,
                                         @RequestBody NecesidadRecurrente necesidad) {
        return necesidadService.registrar(entidadId, necesidad);
    }

    @PutMapping("/{id}/extraordinaria")
    public Necesidad actualizarExtraordinaria(@PathVariable Long id, @RequestBody NecesidadExtraordinaria necesidad) {
        return necesidadService.actualizar(id, necesidad);
    }

    @PutMapping("/{id}/recurrente")
    public Necesidad actualizarRecurrente(@PathVariable Long id, @RequestBody NecesidadRecurrente necesidad) {
        return necesidadService.actualizar(id, necesidad);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        necesidadService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
