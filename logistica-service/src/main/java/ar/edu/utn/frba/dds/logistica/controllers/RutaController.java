package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.services.RutaService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    public RutaReparto obtener(@PathVariable Long id) {
        return rutaService.buscarPorId(id);
    }

    @PostMapping
    public RutaReparto crear(@RequestBody RutaReparto ruta) {
        return rutaService.crear(ruta);
    }

    @PutMapping("/{id}")
    public RutaReparto actualizar(@PathVariable Long id, @RequestBody RutaReparto ruta) {
        return rutaService.actualizar(id, ruta);
    }

    @PostMapping("/{id}/iniciar")
    public RutaReparto iniciar(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return rutaService.iniciarRuta(id, body.get("identificadorChofer"));
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        rutaService.eliminar(id);
    }
}
