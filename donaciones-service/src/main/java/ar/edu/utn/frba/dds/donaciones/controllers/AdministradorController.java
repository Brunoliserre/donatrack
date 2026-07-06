package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.dto.CargaDonacionRequest;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Administrador;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.services.AdministradorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/administradores")
public class AdministradorController {

    private final AdministradorService administradorService;

    public AdministradorController(AdministradorService administradorService) {
        this.administradorService = administradorService;
    }

    @GetMapping
    public List<Administrador> listar() {
        return administradorService.listarTodos();
    }

    @GetMapping("/{id}")
    public Administrador obtener(@PathVariable Long id) {
        return administradorService.buscarPorId(id);
    }

    @PostMapping
    public Administrador registrar(@RequestBody Administrador administrador) {
        return administradorService.registrar(administrador);
    }

    @PutMapping("/{id}")
    public Administrador actualizar(@PathVariable Long id, @RequestBody Administrador administrador) {
        return administradorService.actualizar(id, administrador);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        administradorService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/registrar-donante")
    public Donante registrarDonante(@PathVariable Long id, @RequestBody Donante donante) {
        administradorService.registrarDonante(donante);
        return donante;
    }

    @PostMapping("/{id}/carga-donacion/{donanteId}")
    public List<Donacion> registrarCargaDonacion(@PathVariable Long id,
                                                  @PathVariable Long donanteId,
                                                  @RequestBody CargaDonacionRequest carga) {
        return administradorService.registrarCargaDonacion(donanteId, carga.aCargaDonacion());
    }

    @PostMapping("/{id}/importar-donantes")
    public List<Donante> importarDonantes(@PathVariable Long id,
                                           @RequestBody Map<String, String> body) {
        return administradorService.importarDonantes(body.get("rutaArchivo"));
    }

    @PostMapping("/{id}/marcar-vencida/{donacionId}")
    public Donacion marcarDonacionVencida(@PathVariable Long id,
                                           @PathVariable Long donacionId,
                                           @RequestBody Map<String, String> body) {
        return administradorService.marcarDonacionVencida(donacionId, body.getOrDefault("justificacion", ""));
    }
}
