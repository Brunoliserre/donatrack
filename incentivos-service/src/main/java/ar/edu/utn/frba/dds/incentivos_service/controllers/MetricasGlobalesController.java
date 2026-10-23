package ar.edu.utn.frba.dds.incentivos_service.controllers;

import ar.edu.utn.frba.dds.incentivos_service.dto.MetricasGlobalesResponse;
import ar.edu.utn.frba.dds.incentivos_service.services.MetricasGlobalesService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MetricasGlobalesController {

    private final MetricasGlobalesService metricasGlobales;

    public MetricasGlobalesController(MetricasGlobalesService metricasGlobales) {
        this.metricasGlobales = metricasGlobales;
    }

    /** La evolución general del sistema. Solo administración. */
    @GetMapping("/metricas/globales")
    public MetricasGlobalesResponse globales() {
        return metricasGlobales.obtener();
    }
}
