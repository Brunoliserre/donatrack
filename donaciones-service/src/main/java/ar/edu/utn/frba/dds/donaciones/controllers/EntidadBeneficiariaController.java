package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.services.EntidadBeneficiariaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/entidades-beneficiarias")
public class EntidadBeneficiariaController {

    private final EntidadBeneficiariaService entidadService;

    public EntidadBeneficiariaController(EntidadBeneficiariaService entidadService) {
        this.entidadService = entidadService;
    }

    @GetMapping
    public List<EntidadBeneficiaria> listar() {
        return entidadService.listarTodas();
    }

    @GetMapping("/{id}")
    public EntidadBeneficiaria obtener(@PathVariable Long id) {
        return entidadService.buscarPorId(id);
    }

    @PostMapping
    public EntidadBeneficiaria registrar(@RequestBody EntidadBeneficiaria entidad) {
        return entidadService.registrar(entidad);
    }

    @PutMapping("/{id}")
    public EntidadBeneficiaria actualizar(@PathVariable Long id, @RequestBody EntidadBeneficiaria entidad) {
        return entidadService.actualizar(id, entidad);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        entidadService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
