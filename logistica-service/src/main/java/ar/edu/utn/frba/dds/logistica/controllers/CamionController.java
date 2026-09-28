package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.dto.CamionRequestDTO;
import ar.edu.utn.frba.dds.logistica.dto.CamionResponseDTO;
import ar.edu.utn.frba.dds.logistica.services.CamionService;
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

    public CamionController(CamionService camionService) {
        this.camionService = camionService;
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

    @PostMapping
    public CamionResponseDTO crear(@RequestBody CamionRequestDTO request) {
        return CamionResponseDTO.desde(camionService.crear(request.aCamion()));
    }

    @PutMapping("/{id}")
    public CamionResponseDTO actualizar(@PathVariable String id, @RequestBody CamionRequestDTO request) {
        return CamionResponseDTO.desde(camionService.actualizar(id, request.aCamion()));
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable String id) {
        camionService.eliminar(id);
    }
}
