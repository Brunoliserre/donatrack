package ar.edu.utn.frba.dds.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.clients.LogisticaClient;
import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.Entrega;
import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.Ubicacion;
import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.UbicacionCamion;
import ar.edu.utn.frba.dds.web.services.SeguimientoService;
import ar.edu.utn.frba.dds.web.viewmodels.CamionView;
import ar.edu.utn.frba.dds.web.viewmodels.EntregaView;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Qué rutas se consultan para el mapa y qué pasa cuando una falla. */
class SeguimientoServiceCamionesTest {
    private final LogisticaClient logistica = mock(LogisticaClient.class);
    private final SeguimientoService servicio = new SeguimientoService(mock(DonacionesClient.class), logistica);

    @BeforeEach
    void camionesDeLasRutas() {
        when(logistica.seguimiento(anyString())).thenAnswer(i -> new UbicacionCamion(i.getArgument(0),
                "PAT-" + i.getArgument(0),
                new Ubicacion(-34.6, -58.4, 40.0, LocalDateTime.of(2026, 10, 23, 15, 30)), 25.0));
    }

    private static EntregaView entrega(String ruta, String estadoRuta, String estadoEntrega) {
        return entregaDe("cam-" + ruta, ruta, estadoRuta, estadoEntrega);
    }

    private static EntregaView entregaDe(String camionId, String ruta, String estadoRuta, String estadoEntrega) {
        Entrega entrega = mock(Entrega.class);
        when(entrega.estado()).thenReturn(estadoEntrega);
        return new EntregaView(ruta, camionId, estadoRuta, entrega);
    }

    @Test
    void aRouteWithSeveralDeliveriesIsQueriedOnce() {
        var camiones = servicio.camiones(List.of(entrega("R1", "INICIADA", "EN_TRASLADO"),
                entrega("R1", "INICIADA", "PENDIENTE"), entrega("R1", "INICIADA", "EN_TRASLADO")));

        assertEquals(1, camiones.size());
        verify(logistica, times(1)).seguimiento("R1");
    }

    @Test
    void onlyStartedRoutesAreQueried() {
        var camiones = servicio.camiones(List.of(entrega("R1", "PLANIFICADA", "PENDIENTE"),
                entrega("R2", null, "PENDIENTE")));

        assertTrue(camiones.isEmpty());
        verify(logistica, never()).seguimiento(anyString());
    }

    @Test
    void aRouteWhoseDeliveriesAreAllFinishedIsNotQueriedButOneWithAPendingDeliveryIs() {
        var camiones = servicio.camiones(List.of(
                entrega("TERMINADA", "INICIADA", "ENTREGADA"), entrega("TERMINADA", "INICIADA", "NO_RECIBIDA"),
                entrega("TERMINADA", "INICIADA", "NO_SATISFACTORIA"),
                entrega("EN_CURSO", "INICIADA", "ENTREGADA"), entrega("EN_CURSO", "INICIADA", "EN_TRASLADO")));

        assertEquals(List.of("EN_CURSO"), camiones.stream().map(c -> c.rutaIds().get(0)).toList());
        verify(logistica, never()).seguimiento("TERMINADA");
    }

    @Test
    void aFailingRouteKeepsItsMessageAndDoesNotAffectTheOthers() {
        when(logistica.seguimiento("R1")).thenThrow(new ApiException("Logística no responde", new RuntimeException("x")));

        var camiones = servicio.camiones(List.of(entrega("R1", "INICIADA", "EN_TRASLADO"),
                entrega("R2", "INICIADA", "EN_TRASLADO")));

        assertEquals(List.of("R1", "R2"), camiones.stream().map(c -> c.rutaIds().get(0)).toList());
        assertEquals("Logística no responde", camiones.get(0).error());
        assertNull(camiones.get(0).latitud());
        assertNull(camiones.get(1).error());
        assertEquals("PAT-R2", camiones.get(1).patente());
        assertEquals(-34.6, camiones.get(1).latitud());
    }

    @Test
    void eachTruckCountsOnlyTheDeliveriesOfThePersonAndHowManyAreDone() {
        var camiones = servicio.camiones(List.of(
                entrega("R1", "INICIADA", "ENTREGADA"), entrega("R1", "INICIADA", "EN_TRASLADO"),
                entrega("R1", "INICIADA", "NO_RECIBIDA"), entrega("R2", "INICIADA", "PENDIENTE")));   // un camión por ruta

        assertEquals(3, camiones.get(0).entregasPropias());
        assertEquals(2, camiones.get(0).entregasCompletadas());
        assertEquals(1, camiones.get(1).entregasPropias());
        assertEquals(0, camiones.get(1).entregasCompletadas());
    }

    @Test
    void aFailingRouteStillReportsTheOwnDeliveryCounts() {
        when(logistica.seguimiento("R1")).thenThrow(new ApiException("Logística no responde", new RuntimeException("x")));

        CamionView camion = servicio.camiones(List.of(entrega("R1", "INICIADA", "ENTREGADA"),
                entrega("R1", "INICIADA", "EN_TRASLADO"))).get(0);

        assertEquals(2, camion.entregasPropias());
        assertEquals(1, camion.entregasCompletadas());
    }

    @Test
    void aTruckThatNeverReportedHasNoPositionButIsNotAnError() {
        when(logistica.seguimiento("R1")).thenReturn(new UbicacionCamion("R1", "PAT-R1", null, 0.0));

        CamionView camion = servicio.camiones(List.of(entrega("R1", "INICIADA", "EN_TRASLADO"))).get(0);

        assertNull(camion.error());
        assertEquals("PAT-R1", camion.patente());
        assertTrue(!camion.ubicado());
    }

    // ---- un camión físico está en un solo lugar aunque lleve varias rutas de la persona
    private void mismoCamionEnVariasRutas() {
        when(logistica.seguimiento("R1")).thenReturn(new UbicacionCamion("R1", "SIM001",
                new Ubicacion(-34.60, -58.40, 30.0, LocalDateTime.of(2026, 10, 23, 9, 30, 0)), 0.0));
        when(logistica.seguimiento("R2")).thenReturn(new UbicacionCamion("R2", "SIM001",
                new Ubicacion(-34.62, -58.44, 45.0, LocalDateTime.of(2026, 10, 23, 9, 32, 12)), 0.0));
    }

    @Test
    void twoRoutesOfTheSameTruckBecomeOneTruckWithTheDeliveriesAdded() {
        mismoCamionEnVariasRutas();

        var camiones = servicio.camiones(List.of(entregaDe("CAM1", "R1", "INICIADA", "EN_TRASLADO"),
                entregaDe("CAM1", "R2", "INICIADA", "EN_TRASLADO")));

        assertEquals(1, camiones.size());
        CamionView camion = camiones.get(0);
        assertEquals("SIM001", camion.patente());
        assertEquals(List.of("R1", "R2"), camion.rutaIds());
        assertEquals(2, camion.entregasPropias());
        assertEquals(0, camion.entregasCompletadas());
    }

    @Test
    void theMergedTruckTakesTheMostRecentPositionOfAnyOfItsRoutes() {
        mismoCamionEnVariasRutas();

        // Da lo mismo en qué orden vengan las entregas: gana el reporte más reciente.
        for (var entregas : List.of(
                List.of(entregaDe("CAM1", "R1", "INICIADA", "EN_TRASLADO"), entregaDe("CAM1", "R2", "INICIADA", "EN_TRASLADO")),
                List.of(entregaDe("CAM1", "R2", "INICIADA", "EN_TRASLADO"), entregaDe("CAM1", "R1", "INICIADA", "EN_TRASLADO")))) {
            CamionView camion = servicio.camiones(entregas).get(0);
            assertEquals(-34.62, camion.latitud());
            assertEquals(-58.44, camion.longitud());
            assertEquals(45.0, camion.velocidadKmH());
            assertEquals(LocalDateTime.of(2026, 10, 23, 9, 32, 12), camion.fechaHora());
        }
    }

    @Test
    void aRouteWithoutPositionDoesNotHideTheOtherRoutesPositionOfTheSameTruck() {
        when(logistica.seguimiento("R1")).thenReturn(new UbicacionCamion("R1", "SIM001", null, 0.0));
        when(logistica.seguimiento("R2")).thenReturn(new UbicacionCamion("R2", "SIM001",
                new Ubicacion(-34.62, -58.44, 45.0, LocalDateTime.of(2026, 10, 23, 9, 32, 12)), 0.0));

        CamionView camion = servicio.camiones(List.of(entregaDe("CAM1", "R1", "INICIADA", "EN_TRASLADO"),
                entregaDe("CAM1", "R2", "INICIADA", "EN_TRASLADO"))).get(0);

        assertTrue(camion.ubicado());
        assertEquals(-34.62, camion.latitud());
    }

    @Test
    void differentTrucksStaySeparate() {
        var camiones = servicio.camiones(List.of(entrega("R1", "INICIADA", "EN_TRASLADO"),
                entrega("R2", "INICIADA", "EN_TRASLADO")));   // el mock devuelve PAT-R1 y PAT-R2

        assertEquals(List.of("PAT-R1", "PAT-R2"), camiones.stream().map(CamionView::patente).toList());
    }

    @Test
    void theTemplateFindsTheMergedTruckFromEachOfItsRoutes() {
        mismoCamionEnVariasRutas();

        var entregas = List.of(entregaDe("CAM1", "R1", "INICIADA", "EN_TRASLADO"),
                entregaDe("CAM1", "R2", "INICIADA", "EN_TRASLADO"));
        var porRuta = servicio.porRuta(entregas, servicio.camiones(entregas));

        assertEquals(2, porRuta.size());
        assertEquals(porRuta.get("R1"), porRuta.get("R2"));
        assertEquals(2, porRuta.get("R1").entregasPropias());
    }

    @Test
    void aDeliveredDeliveryInAFinishedRouteOfTheSameTruckCountsAndKeepsTheTruckPlate() {
        // El caso reportado: 3 entregas en camino y 1 ya entregada (su ruta terminó), todas con el mismo camión.
        mismoCamionEnVariasRutas();
        when(logistica.seguimiento("R3")).thenReturn(new UbicacionCamion("R3", "SIM001",
                new Ubicacion(-34.61, -58.42, 20.0, LocalDateTime.of(2026, 10, 23, 9, 31, 0)), 0.0));
        var entregas = List.of(
                entregaDe("CAM1", "R1", "INICIADA", "EN_TRASLADO"),
                entregaDe("CAM1", "RTERMINADA", "INICIADA", "ENTREGADA"),
                entregaDe("CAM1", "R2", "INICIADA", "EN_TRASLADO"),
                entregaDe("CAM1", "R3", "INICIADA", "EN_TRASLADO"));

        var camiones = servicio.camiones(entregas);

        assertEquals(1, camiones.size());
        assertEquals(4, camiones.get(0).entregasPropias(), "debe contar las 4 que la página lista");
        assertEquals(1, camiones.get(0).entregasCompletadas());
        assertEquals(List.of("R1", "R2", "R3"), camiones.get(0).rutaIds());
        verify(logistica, never()).seguimiento("RTERMINADA");
        // La entrega ya entregada se identifica con la patente del mismo camión, no con el id interno.
        assertEquals("SIM001", servicio.porRuta(entregas, camiones).get("RTERMINADA").patente());
    }

    @Test
    void deliveriesOfOtherTrucksAreNotCountedForThisOne() {
        mismoCamionEnVariasRutas();
        var camiones = servicio.camiones(List.of(
                entregaDe("CAM1", "R1", "INICIADA", "EN_TRASLADO"),
                entregaDe("OTRO", "ROTRA", "INICIADA", "ENTREGADA"),
                entregaDe("OTRO", "ROTRA2", "PLANIFICADA", "PENDIENTE")));

        assertEquals(1, camiones.get(0).entregasPropias());
        assertEquals(0, camiones.get(0).entregasCompletadas());
    }

    @Test
    void ifEveryRouteOfATruckFailsTheErrorIsKeptButIfOnlyOneFailsTheOtherWins() {
        when(logistica.seguimiento("R1")).thenThrow(new ApiException("falló R1", new RuntimeException("x")));
        when(logistica.seguimiento("R2")).thenThrow(new ApiException("falló R2", new RuntimeException("x")));
        var ambasFallan = servicio.camiones(List.of(entregaDe("CAM1", "R1", "INICIADA", "EN_TRASLADO"),
                entregaDe("CAM1", "R2", "INICIADA", "EN_TRASLADO"))).get(0);
        assertEquals("falló R1", ambasFallan.error());
        assertEquals(2, ambasFallan.entregasPropias());

        // R2 estaba programada para fallar: se redefine sin ejecutarla (when(...) la llamaría y lanzaría).
        org.mockito.Mockito.doReturn(new UbicacionCamion("R2", "SIM001",
                new Ubicacion(-34.6, -58.4, 10.0, LocalDateTime.of(2026, 10, 23, 9, 0)), 0.0))
                .when(logistica).seguimiento("R2");
        var unaFalla = servicio.camiones(List.of(entregaDe("CAM1", "R1", "INICIADA", "EN_TRASLADO"),
                entregaDe("CAM1", "R2", "INICIADA", "EN_TRASLADO"))).get(0);
        assertNull(unaFalla.error());
        assertEquals("SIM001", unaFalla.patente());
    }

    @Test
    void deliveriesAreSplitBetweenInTransitAndEverythingElse() {
        var enCamino = entrega("R1", "INICIADA", "EN_TRASLADO");
        var entregada = entrega("R2", "INICIADA", "ENTREGADA");
        var pendiente = entrega("R3", "PLANIFICADA", "PENDIENTE");
        var todas = List.of(enCamino, entregada, pendiente);

        assertEquals(List.of(enCamino), servicio.enTraslado(todas));
        assertEquals(List.of(entregada, pendiente), servicio.otras(todas));
    }

    @Test
    void routesAreIndexedByIdForTheTemplate() {
        var entregas = List.of(entrega("R1", "INICIADA", "EN_TRASLADO"), entrega("R2", "INICIADA", "PENDIENTE"));
        var porRuta = servicio.porRuta(entregas, servicio.camiones(entregas));

        assertEquals(2, porRuta.size());
        assertNotNull(porRuta.get("R2"));
        assertEquals("PAT-R1", porRuta.get("R1").patente());
    }
}
