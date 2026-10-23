package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.dto.CargaDonacionRequest;
import ar.edu.utn.frba.dds.donaciones.dto.DonanteSelectorPage;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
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

    @GetMapping("/selector")
    public DonanteSelectorPage buscarParaSelector(@RequestParam(defaultValue = "") String texto,
                                                   @RequestParam(defaultValue = "0") int pagina,
                                                   @RequestParam(defaultValue = "20") int tamano) {
        return donanteService.buscarParaSelector(texto, pagina, tamano);
    }

    @GetMapping("/{id}")
    public Donante obtener(@PathVariable Long id) {
        return donanteService.buscarPorId(id);
    }

    @PostMapping
    public Donante registrar(@RequestBody Donante donante) {
        return donanteService.registrar(donante);
    }

    @PutMapping("/{id}")
    public Donante actualizar(@PathVariable Long id, @RequestBody Donante donante) {
        return donanteService.actualizar(id, donante);
    }

    @PostMapping("/{id}/carga")
    public List<Donacion> cargar(@PathVariable Long id, @RequestBody CargaDonacionRequest carga) {
        return donacionService.procesarCarga(id, carga.aCargaDonacion());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        donanteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/verificar-inactivos")
    public ResponseEntity<String> verificarInactivos() {
        donanteService.notificarDonantesInactivos();
        return ResponseEntity.ok("Proceso de notificacion de donantes inactivos ejecutado correctamente.");
    }
}
