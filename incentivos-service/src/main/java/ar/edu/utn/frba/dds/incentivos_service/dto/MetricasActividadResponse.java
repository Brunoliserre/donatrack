package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ActividadMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;

import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

/**
 * El impacto de un donante: totales históricos y su actividad mes a mes (para el gráfico de evolución y la
 * comparación con el mes anterior), ordenada del mes más viejo al más nuevo.
 */
public record MetricasActividadResponse(
        String nombreUsuario,
        CategoriaDonante categoriaActual,
        int totalDonacionesHistorico,
        int donacionesExitosas,
        int totalBienesDonados,
        int totalOrganizacionesAyudadas,
        int posicionRankingActivos,
        List<Actividad> actividadesMensuales
) {
    /** Un mes de actividad; {@code periodo} en formato yyyy-MM. */
    public record Actividad(String periodo, int cantidadDonaciones, int misionesCumplidas) {
        static Actividad desde(ActividadMensual actividad) {
            return new Actividad(YearMonth.from(actividad.getPeriodo()).toString(), actividad.getCantidadDonaciones(),
                    actividad.getMisionesCumplidas());
        }
    }

    public static MetricasActividadResponse desde(PerfilIncentivosDonante perfil) {
        List<ResumenDonacion> historial = perfil.getHistorial();
        return new MetricasActividadResponse(
                perfil.getNombreUsuario(),
                perfil.getCategoriaActual(),
                perfil.getMetricas().getTotalHistoricoDonaciones(),
                (int) historial.stream().filter(ResumenDonacion::fueExitosa).count(),
                historial.stream().mapToInt(ResumenDonacion::getCantidadBienes).sum(),
                perfil.getMetricas().getTotalOrganizacionesAyudadas(),
                perfil.getMetricas().getPosicionRankingActivos(),
                perfil.getActividadesMensuales().stream()
                        .sorted(Comparator.comparing(ActividadMensual::getPeriodo))
                        .map(Actividad::desde)
                        .toList()
        );
    }
}
