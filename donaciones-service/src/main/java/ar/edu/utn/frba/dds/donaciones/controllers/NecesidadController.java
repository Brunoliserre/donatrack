package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.config.AccesoPropio;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadRecurrente;
import ar.edu.utn.frba.dds.donaciones.services.NecesidadService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/necesidades")
public class NecesidadController {

    private final NecesidadService necesidadService;

    private final AccesoPropio acceso;

    public NecesidadController(NecesidadService necesidadService, AccesoPropio acceso) {
        this.necesidadService = necesidadService;
        this.acceso = acceso;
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
    public Necesidad actualizarExtraordinaria(@PathVariable Long id, @RequestBody NecesidadExtraordinaria necesidad,
                                              Authentication auth) {
        acceso.exigirNecesidad(necesidadService.buscarPorId(id), auth);
        return necesidadService.actualizar(id, necesidad);
    }

    @PutMapping("/{id}/recurrente")
    public Necesidad actualizarRecurrente(@PathVariable Long id, @RequestBody NecesidadRecurrente necesidad,
                                          Authentication auth) {
        acceso.exigirNecesidad(necesidadService.buscarPorId(id), auth);
        return necesidadService.actualizar(id, necesidad);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, Authentication auth) {
        acceso.exigirNecesidad(necesidadService.buscarPorId(id), auth);
        necesidadService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
