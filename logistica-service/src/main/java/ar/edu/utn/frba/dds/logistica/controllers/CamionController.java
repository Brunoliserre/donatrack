package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.dto.CamionRequestDTO;
import ar.edu.utn.frba.dds.logistica.dto.CamionResponseDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.services.CamionService;
import ar.edu.utn.frba.dds.logistica.services.ChoferService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/camiones")
public class CamionController {

    private final CamionService camionService;
    private final ChoferService choferService;

    public CamionController(CamionService camionService, ChoferService choferService) {
        this.camionService = camionService;
        this.choferService = choferService;
    }

    @GetMapping
    public List<CamionResponseDTO> listar() {
        return camionService.listarTodos().stream()
                .map(CamionResponseDTO::desde)
                .toList();
    }

    @GetMapping("/{id}")
    public CamionResponseDTO obtener(@PathVariable String id) {
        return CamionResponseDTO.desde(camionService.buscarPorId(id));
    }

    /** Si el camión trae GPS, se le genera la clave y viene en la respuesta: es la única vez que se muestra. */
    @PostMapping
    public CamionResponseDTO crear(@RequestBody CamionRequestDTO request) {
        return conClaveSiFalta(camionService.crear(request.aCamion()));
    }

    /** Genera una clave nueva para el GPS del camión (la anterior deja de valer) y la muestra una única vez. */
    @PostMapping("/{id}/dispositivo-gps/clave")
    public CamionResponseDTO regenerarClaveGps(@PathVariable String id) {
        String clave = camionService.generarClaveGps(id);
        return CamionResponseDTO.desde(camionService.buscarPorId(id), clave);
    }

    /**
     * El mismo GPS conserva su clave. Uno nuevo (o el reemplazo de uno perdido) recibe una clave que viene en la
     * respuesta; la del dispositivo anterior deja de valer.
     */
    @PutMapping("/{id}")
    public CamionResponseDTO actualizar(@PathVariable String id, @RequestBody CamionRequestDTO request) {
        return conClaveSiFalta(camionService.actualizar(id, request.aCamion()));
    }

    private CamionResponseDTO conClaveSiFalta(Camion camion) {
        if (camion.getDispositivoGPS() == null || camion.getDispositivoGPS().tieneClave()) {
            return CamionResponseDTO.desde(camion);
        }
        String clave = camionService.generarClaveGps(camion.getId());
        return CamionResponseDTO.desde(camionService.buscarPorId(camion.getId()), clave);
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable String id) {
        camionService.eliminar(id);
        choferService.liberarCamion(id);
    }
}
