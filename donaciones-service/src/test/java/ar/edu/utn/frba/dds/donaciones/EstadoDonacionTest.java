package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class EstadoDonacionTest {

    private Subcategoria subcategoria;

    @BeforeEach
    void setUp() {
        Categoria cat = new Categoria("Vestimenta", true);
        subcategoria = new Subcategoria("Ropa", cat, false);
    }

    private Donacion donacionRopa() {
        return new Donacion(List.of(
            new BienUsable("Campera", "foto", subcategoria, 5, new UnidadMedida("unidad"), false)
        ));
    }

    private AsignacionDonacion asignacion(Donacion donacion) {
        return new AsignacionDonacion(donacion, null, 1.0, java.time.LocalDate.now());
    }

    // --- Estado inicial ---

    @Test
    void donacionNuevaEstaEnDeposito() {
        Donacion d = donacionRopa();
        assertEquals(EstadosDonacion.EN_DEPOSITO, d.getEstado().getTipo());
    }

    // --- EN_DEPOSITO ---

    @Test
    void desdeDepositoPuedeMarcarAsignacionRealizada() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        assertEquals(EstadosDonacion.ASIGNACION_REALIZADA, d.getEstado().getTipo());
    }

    @Test
    void desdeDepositoPuedeMarcarVencida() {
        Donacion d = donacionRopa();
        d.marcarVencida("vencida");
        assertEquals(EstadosDonacion.VENCIDA, d.getEstado().getTipo());
    }

    @Test
    void desdeDepositoNoPuedeMarcarListaParaEntregar() {
        Donacion d = donacionRopa();
        assertThrows(IllegalStateException.class, d::marcarListaParaEntregar);
    }

    @Test
    void desdeDepositoNoPuedeIniciarTraslado() {
        Donacion d = donacionRopa();
        assertThrows(IllegalStateException.class, d::marcarEnTraslado);
    }

    @Test
    void desdeDepositoNoPuedeConfirmarEntrega() {
        Donacion d = donacionRopa();
        assertThrows(IllegalStateException.class, d::confirmarEntrega);
    }

    @Test
    void desdeDepositoNoPuedeRegistrarEntregaFallida() {
        Donacion d = donacionRopa();
        assertThrows(IllegalStateException.class, () -> d.registrarEntregaFallida("fallo"));
    }

    // --- ASIGNACION_REALIZADA ---

    @Test
    void desdeAsignacionRealizadaPuedeMarcarListaParaEntregar() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        assertEquals(EstadosDonacion.LISTO_PARA_ENTREGAR, d.getEstado().getTipo());
    }

    @Test
    void desdeAsignacionRealizadaPuedeMarcarVencida() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarVencida("vencida");
        assertEquals(EstadosDonacion.VENCIDA, d.getEstado().getTipo());
    }

    @Test
    void desdeAsignacionRealizadaPuedeRegistrarEntregaFallida() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.registrarEntregaFallida("fallo");
        assertEquals(EstadosDonacion.EN_DEPOSITO, d.getEstado().getTipo());
    }

    @Test
    void desdeAsignacionRealizadaNoPuedeIniciarTraslado() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        assertThrows(IllegalStateException.class, d::marcarEnTraslado);
    }

    @Test
    void desdeAsignacionRealizadaNoPuedeConfirmarEntrega() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        assertThrows(IllegalStateException.class, d::confirmarEntrega);
    }

    @Test
    void desdeAsignacionRealizadaNoPuedeDobleAsignacion() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        assertThrows(IllegalStateException.class, () -> d.marcarAsignacionRealizada(asignacion(d)));
    }

    // --- LISTO_PARA_ENTREGAR ---

    @Test
    void desdeListaParaEntregarPuedeMarcarEnTraslado() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.marcarEnTraslado();
        assertEquals(EstadosDonacion.EN_TRASLADO, d.getEstado().getTipo());
    }

    @Test
    void desdeListaParaEntregarPuedeMarcarVencida() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.marcarVencida("vencida");
        assertEquals(EstadosDonacion.VENCIDA, d.getEstado().getTipo());
    }

    @Test
    void desdeListaParaEntregarPuedeRegistrarEntregaFallida() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.registrarEntregaFallida("fallo");
        assertEquals(EstadosDonacion.EN_DEPOSITO, d.getEstado().getTipo());
    }

    @Test
    void desdeListaParaEntregarNoPuedeConfirmarEntrega() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        assertThrows(IllegalStateException.class, d::confirmarEntrega);
    }

    // --- EN_TRASLADO ---

    @Test
    void desdeEnTrasladoPuedeConfirmarEntrega() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.marcarEnTraslado();
        d.confirmarEntrega();
        assertEquals(EstadosDonacion.ENTREGADA, d.getEstado().getTipo());
    }

    @Test
    void desdeEnTrasladoPuedeRegistrarEntregaFallida() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.marcarEnTraslado();
        d.registrarEntregaFallida("fallo");
        assertEquals(EstadosDonacion.EN_DEPOSITO, d.getEstado().getTipo());
    }

    @Test
    void desdeEnTrasladoNoPuedeMarcarVencida() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.marcarEnTraslado();
        assertThrows(IllegalStateException.class, () -> d.marcarVencida("vencida"));
    }

    @Test
    void desdeEnTrasladoNoPuedeMarcarListaParaEntregar() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.marcarEnTraslado();
        assertThrows(IllegalStateException.class, d::marcarListaParaEntregar);
    }

    // --- Estados finales ---

    @Test
    void estadoEntregadoNoPermiteTransiciones() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.marcarEnTraslado();
        d.confirmarEntrega();

        assertThrows(IllegalStateException.class, d::marcarListaParaEntregar);
        assertThrows(IllegalStateException.class, d::marcarEnTraslado);
        assertThrows(IllegalStateException.class, d::confirmarEntrega);
        assertThrows(IllegalStateException.class, () -> d.registrarEntregaFallida("fallo"));
        assertThrows(IllegalStateException.class, () -> d.marcarVencida("vencida"));
        assertThrows(IllegalStateException.class, () -> d.registrarEnDeposito());
    }

    @Test
    void estadoVencidoNoPermiteTransiciones() {
        Donacion d = donacionRopa();
        d.marcarVencida("vencida");

        assertThrows(IllegalStateException.class, d::marcarListaParaEntregar);
        assertThrows(IllegalStateException.class, d::marcarEnTraslado);
        assertThrows(IllegalStateException.class, d::confirmarEntrega);
        assertThrows(IllegalStateException.class, () -> d.registrarEntregaFallida("fallo"));
        assertThrows(IllegalStateException.class, () -> d.marcarVencida("otra"));
        assertThrows(IllegalStateException.class, () -> d.registrarEnDeposito());
        assertThrows(IllegalStateException.class, () -> d.marcarAsignacionRealizada(asignacion(d)));
    }

    // --- Historial ---

    @Test
    void flujoExitosoRegistraHistorialCompleto() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.marcarEnTraslado();
        d.confirmarEntrega();

        List<CambioEstado> historial = d.getHistorialEstados();
        assertEquals(4, historial.size());
        assertEquals(EstadosDonacion.EN_DEPOSITO, historial.get(0).getEstadoAnterior());
        assertEquals(EstadosDonacion.ASIGNACION_REALIZADA, historial.get(0).getEstadoNuevo());
        assertEquals(EstadosDonacion.ASIGNACION_REALIZADA, historial.get(1).getEstadoAnterior());
        assertEquals(EstadosDonacion.LISTO_PARA_ENTREGAR, historial.get(1).getEstadoNuevo());
        assertEquals(EstadosDonacion.LISTO_PARA_ENTREGAR, historial.get(2).getEstadoAnterior());
        assertEquals(EstadosDonacion.EN_TRASLADO, historial.get(2).getEstadoNuevo());
        assertEquals(EstadosDonacion.EN_TRASLADO, historial.get(3).getEstadoAnterior());
        assertEquals(EstadosDonacion.ENTREGADA, historial.get(3).getEstadoNuevo());
    }

    @Test
    void entregaFallidaRegistraDosCambiosEnHistorial() {
        Donacion d = donacionRopa();
        d.marcarAsignacionRealizada(asignacion(d));
        d.marcarListaParaEntregar();
        d.marcarEnTraslado();
        d.registrarEntregaFallida("no encontraron la direccion");

        List<CambioEstado> historial = d.getHistorialEstados();
        assertEquals(5, historial.size());
        // EN_TRASLADO -> ENTREGA_FALLIDA
        assertEquals(EstadosDonacion.EN_TRASLADO, historial.get(3).getEstadoAnterior());
        assertEquals(EstadosDonacion.ENTREGA_FALLIDA, historial.get(3).getEstadoNuevo());
        assertEquals("no encontraron la direccion", historial.get(3).getJustificacion());
        // ENTREGA_FALLIDA -> EN_DEPOSITO
        assertEquals(EstadosDonacion.ENTREGA_FALLIDA, historial.get(4).getEstadoAnterior());
        assertEquals(EstadosDonacion.EN_DEPOSITO, historial.get(4).getEstadoNuevo());
    }

    @Test
    void vencidaDesdeDepositoRegistraHistorial() {
        Donacion d = donacionRopa();
        d.marcarVencida("productos vencidos");

        List<CambioEstado> historial = d.getHistorialEstados();
        assertEquals(1, historial.size());
        assertEquals(EstadosDonacion.EN_DEPOSITO, historial.get(0).getEstadoAnterior());
        assertEquals(EstadosDonacion.VENCIDA, historial.get(0).getEstadoNuevo());
        assertEquals("productos vencidos", historial.get(0).getJustificacion());
    }

    // --- Donacion delega correctamente ---

    @Test
    void donacionSetAsignacionDesdeEstado() {
        Donacion d = donacionRopa();
        AsignacionDonacion a = asignacion(d);
        d.marcarAsignacionRealizada(a);
        assertSame(a, d.getAsignacion());
    }

    @Test
    void getTipoReturnsCorrectEnum() {
        assertEquals(EstadosDonacion.EN_DEPOSITO, new EstadoEnDeposito().getTipo());
        assertEquals(EstadosDonacion.ASIGNACION_REALIZADA, new EstadoAsignacionRealizada().getTipo());
        assertEquals(EstadosDonacion.LISTO_PARA_ENTREGAR, new EstadoListaParaEntregar().getTipo());
        assertEquals(EstadosDonacion.EN_TRASLADO, new EstadoEnTraslado().getTipo());
        assertEquals(EstadosDonacion.ENTREGADA, new EstadoEntregado().getTipo());
        assertEquals(EstadosDonacion.ENTREGA_FALLIDA, new EstadoFallido().getTipo());
        assertEquals(EstadosDonacion.VENCIDA, new EstadoVencida().getTipo());
    }
}
