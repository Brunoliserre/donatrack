package ar.edu.utn.frba.dds.logistica.models.entities.rutas;

import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.ReporteUbicacion;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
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
        List<Entrega> entregas = ruta.obtenerEntregas();
        if (entregas.isEmpty()) {
            return 0.0;
        }

        long completadas = entregas.stream()
            .filter(SeguimientoRuta::esEstadoFinal)
            .count();

        return (completadas * 100.0) / entregas.size();
    }

    private static boolean esEstadoFinal(Entrega entrega) {
        return entrega.getEstado() == EstadoEntrega.ENTREGADA
            || entrega.getEstado() == EstadoEntrega.NO_RECIBIDA
            || entrega.getEstado() == EstadoEntrega.NO_SATISFACTORIA;
    }
}
