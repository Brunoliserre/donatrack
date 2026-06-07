package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Humano;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Juridico;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.DonanteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/donantes")
public class DonanteController {

    private final DonanteService donanteService;
    private final DonacionService donacionService;

    public DonanteController(DonanteService donanteService, DonacionService donacionService) {
        this.donanteService = donanteService;
        this.donacionService = donacionService;
    }

    @GetMapping
    public List<Donante> listar() {
        return donanteService.listarTodos();
    }

    @GetMapping("/{id}")
    public Donante obtener(@PathVariable Long id) {
        return donanteService.buscarPorId(id);
    }

    @PostMapping("/humanos")
    public Donante registrarHumano(@RequestBody Humano humano) {
        return donanteService.registrar(humano);
    }

    @PostMapping("/juridicos")
    public Donante registrarJuridico(@RequestBody Juridico juridico) {
        return donanteService.registrar(juridico);
    }

    @PutMapping("/humanos/{id}")
    public Donante actualizarHumano(@PathVariable Long id, @RequestBody Humano humano) {
        return donanteService.actualizar(id, humano);
    }

    @PutMapping("/juridicos/{id}")
    public Donante actualizarJuridico(@PathVariable Long id, @RequestBody Juridico juridico) {
        return donanteService.actualizar(id, juridico);
    }

    @PostMapping("/{id}/carga")
    public List<Donacion> cargar(@PathVariable Long id, @RequestBody CargaDonacion carga) {
        return donacionService.procesarCarga(id, carga);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        donanteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
