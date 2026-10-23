package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.MetricasGlobales;

import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** La evolución general del sistema para administración: totales, donantes por categoría y la serie mensual. */
public record MetricasGlobalesResponse(
        int totalDonaciones,
        int totalDonantes,
        Map<CategoriaDonante, Long> donantesPorCategoria,
        List<Periodo> evolucionMensual
) {
    public record Periodo(String periodo, int donaciones, int misionesCumplidas) { }

    public static MetricasGlobalesResponse desde(MetricasGlobales globales) {
        Map<YearMonth, Integer> donaciones = globales.donacionesPorPeriodo();
        Map<YearMonth, Integer> misiones = globales.misionesPorPeriodo();
        TreeSet<YearMonth> meses = new TreeSet<>(donaciones.keySet());
        meses.addAll(misiones.keySet());

        Map<CategoriaDonante, Long> porCategoria = new EnumMap<>(CategoriaDonante.class);
        for (CategoriaDonante categoria : CategoriaDonante.values()) porCategoria.put(categoria, 0L);
        porCategoria.putAll(globales.donantesPorCategoria());

        return new MetricasGlobalesResponse(
                globales.totalDonacionesSistema(),
                globales.totalDonantes(),
                porCategoria,
                meses.stream().map(m -> new Periodo(m.toString(), donaciones.getOrDefault(m, 0),
                        misiones.getOrDefault(m, 0))).toList());
    }
}
