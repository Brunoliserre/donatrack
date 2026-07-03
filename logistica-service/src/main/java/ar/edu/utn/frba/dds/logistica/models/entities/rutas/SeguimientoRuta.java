package ar.edu.utn.frba.dds.logistica.models.entities.rutas;

import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.ReporteUbicacion;
import java.util.ArrayList;
import java.util.List;

public class SeguimientoRuta {

    private List<ReporteUbicacion> reportes = new ArrayList<>();
    private ReporteUbicacion ultimaUbicacion;

    public void registrarReporte(ReporteUbicacion reporte) {
        reportes.add(reporte);
        ultimaUbicacion = reporte;
    }

    public ReporteUbicacion obtenerUbicacionActual() {
        return ultimaUbicacion;
    }

    public Double calcularAvance(RutaReparto ruta) {
        // TODO implementar
        return 0.0;
    }
}
