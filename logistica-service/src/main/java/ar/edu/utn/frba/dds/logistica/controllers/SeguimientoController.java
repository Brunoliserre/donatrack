package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.config.AccesoPropio;
import ar.edu.utn.frba.dds.logistica.dto.UbicacionCamionResponseDTO;
import ar.edu.utn.frba.dds.logistica.services.GpsService;
import ar.edu.utn.frba.dds.logistica.services.RutaService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seguimiento de una ruta para quien espera una entrega en ella: dónde está el camión y cuánto avanzó. */
@RestController
@RequestMapping("/rutas")
public class SeguimientoController {
    private final RutaService rutaService;
    private final GpsService gpsService;
    private final AccesoPropio acceso;

    public SeguimientoController(RutaService rutaService, GpsService gpsService, AccesoPropio acceso) {
        this.rutaService = rutaService;
        this.gpsService = gpsService;
        this.acceso = acceso;
    }

    @GetMapping("/{id}/seguimiento")
    public UbicacionCamionResponseDTO seguimiento(@PathVariable String id, Authentication auth) {
        // Se niega si la ruta no lleva ninguna entrega del solicitante; un administrador ve cualquiera.
        acceso.visible(rutaService.buscarPorId(id), auth);
        return UbicacionCamionResponseDTO.desde(gpsService.obtenerSeguimiento(id));
    }
}
