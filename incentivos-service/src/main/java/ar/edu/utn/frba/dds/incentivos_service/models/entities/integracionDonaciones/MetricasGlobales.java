package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MetricasGlobales {

    private List<PerfilIncentivosDonante> perfiles;

    public MetricasGlobales(List<PerfilIncentivosDonante> perfiles) {
        this.perfiles = perfiles;
    }

    public int totalDonacionesSistema() {
        return perfiles.stream()
                .mapToInt(p -> p.getMetricas().getTotalHistoricoDonaciones())
                .sum();
    }

    public Map<YearMonth, Integer> misionesPorPeriodo() {
        return perfiles.stream()
                .flatMap(p -> p.getActividadesMensuales().stream())
                .collect(Collectors.groupingBy(
                        a -> YearMonth.from(a.getPeriodo()),
                        Collectors.summingInt(ActividadMensual::getMisionesCumplidas)));
    }

    public Map<CategoriaDonante, Long> donantesPorCategoria() {
        return perfiles.stream().collect(Collectors.groupingBy(PerfilIncentivosDonante::getCategoriaActual,
                () -> new java.util.EnumMap<>(CategoriaDonante.class), Collectors.counting()));
    }

    public int totalDonantes() {
        return perfiles.size();
    }

    public Map<YearMonth, Integer> donacionesPorPeriodo() {
        return perfiles.stream()
                .flatMap(p -> p.getActividadesMensuales().stream())
                .collect(Collectors.groupingBy(
                        a -> YearMonth.from(a.getPeriodo()),
                        Collectors.summingInt(ActividadMensual::getCantidadDonaciones)));
    }
}