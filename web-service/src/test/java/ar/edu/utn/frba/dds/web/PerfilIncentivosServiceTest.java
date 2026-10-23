package ar.edu.utn.frba.dds.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.Actividad;
import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.Metricas;
import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.MisionEstado;
import ar.edu.utn.frba.dds.web.services.PerfilIncentivosService;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

class PerfilIncentivosServiceTest {
    private final PerfilIncentivosService servicio = new PerfilIncentivosService();
    private final YearMonth octubre = YearMonth.of(2026, 10);

    private static Metricas metricas(String categoria, List<Actividad> actividad) {
        return new Metricas("Ana", categoria, 0, 0, 0, 0, 0, actividad);
    }

    private static MisionEstado mision(int orden, String categoria, String estado) {
        return new MisionEstado(orden, "m" + orden, "RACHA", categoria, estado, 0, 3, 3, 3, null, null, null);
    }

    @Test void theChartHasTheLastSixMonthsWithEmptyMonthsInZero() {
        var vista = servicio.vista(metricas("COLABORADOR", List.of(new Actividad("2026-08", 2, 1),
                new Actividad("2026-10", 4, 0), new Actividad("2025-01", 9, 0))), List.of(), octubre);

        assertEquals(List.of("2026-05", "2026-06", "2026-07", "2026-08", "2026-09", "2026-10"),
                vista.grafico().stream().map(b -> b.periodo()).toList());
        assertEquals(List.of(0, 0, 0, 2, 0, 4), vista.grafico().stream().map(b -> b.donaciones()).toList());
        assertEquals(100, vista.grafico().get(5).altura(), "el mes con más donaciones llega arriba");
        assertEquals(50, vista.grafico().get(3).altura());
        assertEquals(0, vista.grafico().get(4).altura());
        assertEquals("oct 2026", vista.grafico().get(5).etiqueta());
    }

    @Test void theComparisonIsAgainstThePreviousMonth() {
        var vista = servicio.vista(metricas("COLABORADOR", List.of(new Actividad("2026-09", 5, 0),
                new Actividad("2026-10", 2, 0))), List.of(), octubre);

        assertEquals(2, vista.comparacion().actual());
        assertEquals(5, vista.comparacion().anterior());
        assertEquals(-3, vista.comparacion().diferencia());
        assertEquals("sept 2026", vista.comparacion().mesAnterior());
    }

    @Test void categoriesBeforeTheCurrentOneAreDoneAndTheLastOneToo() {
        var enSostenedor = servicio.vista(metricas("SOSTENEDOR", List.of()),
                List.of(mision(1, "COLABORADOR", "COMPLETADA"), mision(2, "SOSTENEDOR", "EN_CURSO")), octubre);
        assertEquals(List.of("done", "pending", "future"),
                enSostenedor.categorias().stream().map(c -> c.estado()).toList());
        assertEquals(List.of(false, true, false),
                enSostenedor.categorias().stream().map(c -> c.lineaPreviaCumplida()).toList());

        var todoCumplido = servicio.vista(metricas("TRANSFORMADOR", List.of()),
                List.of(mision(1, "COLABORADOR", "COMPLETADA"), mision(2, "TRANSFORMADOR", "COMPLETADA")), octubre);
        assertEquals(List.of("done", "done", "done"), todoCumplido.categorias().stream().map(c -> c.estado()).toList());
    }

    @Test void missionsAreGroupedByCategoryInOrderAndEmptyGroupsAreDropped() {
        var vista = servicio.vista(metricas("COLABORADOR", List.of()), List.of(mision(3, "TRANSFORMADOR", "BLOQUEADA"),
                mision(1, "COLABORADOR", "EN_CURSO")), octubre);

        assertEquals(List.of("COLABORADOR", "TRANSFORMADOR"), List.copyOf(vista.misionesPorCategoria().keySet()));
    }

    @Test void withoutMetricsThereIsNoChartButTheTrackerStillShows() {
        var vista = servicio.vista(null, List.of(), octubre);
        assertTrue(vista.grafico().isEmpty());
        assertNull(vista.comparacion());
        assertEquals(3, vista.categorias().size());
        assertTrue(vista.categorias().stream().allMatch(c -> c.estado().equals("future")));
    }

    @Test void progressPercentageIsCappedAndCompletedIsFull() {
        assertEquals(50, new MisionEstado(1, "m", "HABIL_DONADOR", "SOSTENEDOR", "EN_CURSO", 3, 5, 6, 3, null, null, null).porcentaje());
        assertEquals(100, new MisionEstado(1, "m", "RACHA", "SOSTENEDOR", "COMPLETADA", 0, 3, 3, 0, null, null, null).porcentaje());
        assertEquals(0, new MisionEstado(1, "m", "RACHA", "SOSTENEDOR", "EN_CURSO", 0, 3, 0, 0, null, null, null).porcentaje());
    }
}
