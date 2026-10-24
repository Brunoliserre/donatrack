package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.config.AccesoPropio;
import ar.edu.utn.frba.dds.logistica.dto.ChoferDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.choferes.Chofer;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.services.ChoferService;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/choferes")
public class ChoferController {

    private final ChoferService choferService;
    private final CamionRepository camiones;
    private final AccesoPropio acceso;

    public ChoferController(ChoferService choferService, CamionRepository camiones, AccesoPropio acceso) {
        this.choferService = choferService;
        this.camiones = camiones;
        this.acceso = acceso;
    }

    @GetMapping
    public List<ChoferDTO> listar() {
        return choferService.listarTodos().stream().map(this::dto).toList();
    }

    /** El chofer que llama, con su camión: es lo primero que consulta su pantalla de rutas. */
    @GetMapping("/yo")
    public ChoferDTO yo(Authentication auth) {
        return dto(acceso.choferDe(auth));
    }

    /** Solo el auth-service (token de servicio), al crear la cuenta del chofer. */
    @PostMapping
    public ChoferDTO crear(@RequestBody Map<String, String> body) {
        return dto(choferService.crear(body.get("nombre"), body.get("email"), body.get("camionId")));
    }

    @PutMapping("/{id}/camion")
    public ChoferDTO asignarCamion(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return dto(choferService.asignarCamion(id, body.get("camionId")));
    }

    private ChoferDTO dto(Chofer chofer) {
        String patente = chofer.getCamionId() == null ? null
                : camiones.findById(chofer.getCamionId()).map(Camion::getPatente).orElse(null);
        return ChoferDTO.desde(chofer, patente);
    }
}
