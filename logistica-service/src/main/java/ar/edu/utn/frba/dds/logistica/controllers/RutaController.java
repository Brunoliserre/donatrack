package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.config.AccesoPropio;
import org.springframework.security.core.Authentication;
import ar.edu.utn.frba.dds.logistica.dto.EntregaResponseDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.services.RutaService;
import ar.edu.utn.frba.dds.logistica.services.EvidenciaFotosService;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.FotoEntrega;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rutas")
public class RutaController {

    private final RutaService rutaService;
    private final EvidenciaFotosService evidenciaFotos;

    private final AccesoPropio acceso;

    public RutaController(RutaService rutaService, EvidenciaFotosService evidenciaFotos, AccesoPropio acceso) {
        this.rutaService = rutaService;
        this.evidenciaFotos = evidenciaFotos;
        this.acceso = acceso;
    }

    @GetMapping
    public List<RutaReparto> listar(Authentication auth) {
        // Cada persona ve las rutas recortadas a sus entregas; un administrador, todo.
        return acceso.visibles(rutaService.listarTodas(), auth);
    }

    @GetMapping("/{id}")
    public RutaReparto obtener(@PathVariable String id, Authentication auth) {
        return acceso.visible(rutaService.buscarPorId(id), auth);
    }

    @PostMapping
    public RutaReparto crear(@RequestBody RutaReparto ruta) {
        return rutaService.crear(ruta);
    }

    @PutMapping("/{id}")
    public RutaReparto actualizar(@PathVariable String id, @RequestBody RutaReparto ruta) {
        return rutaService.actualizar(id, ruta);
    }

    /**
     * La inicia el chofer del camión de la ruta: queda registrado su id (el del token, no uno que mande el cliente).
     * Un administrador también puede, como respaldo, indicando el chofer en el cuerpo.
     */
    @PostMapping("/{id}/iniciar")
    public RutaReparto iniciar(@PathVariable String id, @RequestBody(required = false) Map<String, String> body,
                               Authentication auth) {
        if (AccesoPropio.tieneRol(auth, "CHOFER")) {
            acceso.exigirRutaDelChofer(rutaService.buscarPorId(id), auth);
            return rutaService.iniciarRuta(id, String.valueOf(acceso.choferDe(auth).getId()));
        }
        return rutaService.iniciarRuta(id, body == null ? null : body.get("identificadorChofer"));
    }

    @PostMapping("/{rutaId}/entregas/{entregaId}/confirmar-recepcion")
    public EntregaResponseDTO confirmarRecepcion(@PathVariable String rutaId, @PathVariable String entregaId,
                                                 Authentication auth) {
        acceso.exigirEntrega(rutaService.buscarEntrega(entregaId), auth);
        return EntregaResponseDTO.desde(rutaService.confirmarRecepcion(entregaId));
    }

    @PostMapping(path = "/{rutaId}/entregas/{entregaId}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<FotoEntrega> cargarFotos(@PathVariable String rutaId, @PathVariable String entregaId,
                                          @RequestParam("fotos") List<MultipartFile> fotos, Authentication auth) {
        acceso.exigirEntrega(rutaService.buscarEntrega(entregaId), auth);
        return evidenciaFotos.cargar(entregaId, fotos);
    }

    @PatchMapping("/{rutaId}/entregas/{entregaId}/fotos/{fotoId}/publicacion")
    public void cambiarPublicacion(@PathVariable String rutaId, @PathVariable String entregaId,
                                    @PathVariable String fotoId, @RequestBody Map<String, Boolean> body, Authentication auth) {
        acceso.exigirEntrega(rutaService.buscarEntrega(entregaId), auth);
        evidenciaFotos.publicar(entregaId, fotoId, Boolean.TRUE.equals(body.get("publicada")));
    }

    @PostMapping("/{rutaId}/entregas/{entregaId}/no-recibida")
    public EntregaResponseDTO informarNoRecibida(@PathVariable String rutaId, @PathVariable String entregaId,
                                                 @RequestBody Map<String, String> body, Authentication auth) {
        acceso.exigirEntrega(rutaService.buscarEntrega(entregaId),
                () -> rutaService.buscarRutaPorEntrega(entregaId), auth);
        return EntregaResponseDTO.desde(rutaService.informarNoRecibida(entregaId, body.get("motivo")));
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable String id) {
        rutaService.eliminar(id);
    }
}
