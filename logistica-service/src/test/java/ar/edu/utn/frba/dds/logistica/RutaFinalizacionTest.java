package ar.edu.utn.frba.dds.logistica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.integraciones.NotificacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.FotoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.DestinoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.RutaService;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** La ruta en curso se cierra sola cuando se resuelve su última entrega, y un camión hace un recorrido por vez. */
@DisplayName("Fin de las rutas y una ruta en curso por camión")
class RutaFinalizacionTest {

    private RutaRepository rutas;
    private DonacionesClient donaciones;
    private RutaService servicio;
    private final List<RutaReparto> guardadas = new ArrayList<>();

    private static Entrega entrega(String id, EstadoEntrega estado) {
        Entrega e = new Entrega();
        e.setId(id);
        e.setCodigoEntrega("don-" + id);
        e.setEstado(estado);
        return e;
    }

    private static void agregarEvidencia(Entrega entrega) {
        entrega.agregarFoto(new FotoEntrega("foto-" + entrega.getId(),
                "evidencias/" + entrega.getId() + "/foto.jpg", "image/jpeg", 100));
    }

    private static RutaReparto ruta(String id, String camionId, EstadoRuta estado, Entrega... entregas) {
        RutaReparto ruta = new RutaReparto();
        ruta.setId(id);
        ruta.setCamionId(camionId);
        ruta.setEstado(estado);
        for (Entrega e : entregas) {
            DestinoRuta destino = new DestinoRuta();
            destino.agregarEntrega(e);
            ruta.agregarDestino(destino);
        }
        return ruta;
    }

    @BeforeEach
    void preparar() {
        rutas = mock(RutaRepository.class);
        donaciones = mock(DonacionesClient.class);
        servicio = new RutaService(rutas, donaciones, mock(NotificacionesClient.class));
        when(rutas.findAll()).thenReturn(guardadas);
        when(rutas.save(any())).thenAnswer(llamada -> llamada.getArgument(0));
    }

    @Test
    @DisplayName("confirmar una entrega con otras pendientes no cierra la ruta; la última sí, con su hora de fin")
    void cierraConLaUltimaEntrega() {
        RutaReparto r = ruta("r1", "cam-1", EstadoRuta.INICIADA,
                entrega("e1", EstadoEntrega.EN_TRASLADO), entrega("e2", EstadoEntrega.EN_TRASLADO));
        r.obtenerEntregas().forEach(RutaFinalizacionTest::agregarEvidencia);
        guardadas.add(r);

        servicio.confirmarRecepcion("e1");
        assertEquals(EstadoRuta.INICIADA, r.getEstado());
        assertNull(r.getFechaHoraFin());

        servicio.confirmarRecepcion("e2");
        assertEquals(EstadoRuta.FINALIZADA, r.getEstado());
        assertNotNull(r.getFechaHoraFin());
    }

    @Test
    @DisplayName("una entrega informada como no recibida también cuenta como resuelta")
    void noRecibidaTambienCierra() {
        RutaReparto r = ruta("r1", "cam-1", EstadoRuta.INICIADA,
                entrega("e1", EstadoEntrega.ENTREGADA), entrega("e2", EstadoEntrega.EN_TRASLADO));
        guardadas.add(r);

        servicio.informarNoRecibida("e2", "No había nadie");

        assertEquals(EstadoRuta.FINALIZADA, r.getEstado());
    }

    @Test
    @DisplayName("una ruta que no está en curso no se finaliza aunque sus entregas estén resueltas")
    void soloLasRutasEnCurso() {
        RutaReparto planificada = ruta("r1", "cam-1", EstadoRuta.PLANIFICADA, entrega("e1", EstadoEntrega.ENTREGADA));
        RutaReparto vacia = ruta("r2", "cam-1", EstadoRuta.INICIADA);

        assertTrue(!planificada.finalizarSiCorresponde());
        assertTrue(!vacia.finalizarSiCorresponde());
        assertEquals(EstadoRuta.PLANIFICADA, planificada.getEstado());
        assertEquals(EstadoRuta.INICIADA, vacia.getEstado());
    }

    @Test
    @DisplayName("con una ruta en curso, el camión no puede iniciar otra; cuando la termina, sí")
    void unaRutaPorVez() {
        RutaReparto enCurso = ruta("r1", "cam-1", EstadoRuta.INICIADA, entrega("e1", EstadoEntrega.EN_TRASLADO));
        agregarEvidencia(enCurso.obtenerEntregas().get(0));
        RutaReparto siguiente = ruta("r2", "cam-1", EstadoRuta.PLANIFICADA, entrega("e2", EstadoEntrega.PENDIENTE));
        RutaReparto deOtroCamion = ruta("r3", "cam-2", EstadoRuta.PLANIFICADA, entrega("e3", EstadoEntrega.PENDIENTE));
        guardadas.addAll(List.of(enCurso, siguiente, deOtroCamion));
        when(rutas.findById("r2")).thenReturn(java.util.Optional.of(siguiente));
        when(rutas.findById("r3")).thenReturn(java.util.Optional.of(deOtroCamion));

        var error = assertThrows(IllegalStateException.class, () -> servicio.iniciarRuta("r2", "7"));
        assertTrue(error.getMessage().contains("ruta en curso"));
        assertEquals(EstadoRuta.PLANIFICADA, siguiente.getEstado());
        verify(donaciones, never()).marcarEnTraslado("don-e2");

        servicio.iniciarRuta("r3", "8");   // otro camión, libre
        assertEquals(EstadoRuta.INICIADA, deOtroCamion.getEstado());

        servicio.confirmarRecepcion("e1");   // termina la primera
        servicio.iniciarRuta("r2", "7");
        assertEquals(EstadoRuta.INICIADA, siguiente.getEstado());
        verify(donaciones).marcarEnTraslado("don-e2");
    }

    @Test
    @DisplayName("al finalizar, la ruta sigue informando quién la hizo (no se pierde el chofer ni el inicio)")
    void conservaLosDatosDelRecorrido() {
        RutaReparto r = ruta("r1", "cam-1", EstadoRuta.PLANIFICADA, entrega("e1", EstadoEntrega.PENDIENTE));
        guardadas.add(r);
        when(rutas.findById("r1")).thenReturn(java.util.Optional.of(r));

        servicio.iniciarRuta("r1", "7");
        agregarEvidencia(r.obtenerEntregas().get(0));
        servicio.confirmarRecepcion("e1");

        assertEquals(EstadoRuta.FINALIZADA, r.getEstado());
        assertEquals("7", r.getIdentificadorChofer());
        assertNotNull(r.getFechaHoraInicio());
        verify(donaciones, never()).reportarEntregaFallida(anyString(), anyString());
    }
}
