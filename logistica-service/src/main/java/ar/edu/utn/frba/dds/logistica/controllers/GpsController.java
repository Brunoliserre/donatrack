package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.dto.ReporteGpsRequestDTO;
import ar.edu.utn.frba.dds.logistica.dto.SeguimientoRutaResponseDTO;
import ar.edu.utn.frba.dds.logistica.services.GpsService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/gps")
public class GpsController {

    private final GpsService gpsService;

    public GpsController(GpsService gpsService) {
        this.gpsService = gpsService;
    }

    @PostMapping("/reportes")
    public SeguimientoRutaResponseDTO registrarReporte(@RequestBody ReporteGpsRequestDTO request) {
        return gpsService.registrarReporte(request);
    }
}
