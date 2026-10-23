package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.DestinoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.integraciones.NotificacionesClient;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.RutaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntregaServiceTest {

    @Mock
    RutaRepository rutaRepository;
    @Mock
    DonacionesClient donacionesClient;
    @Mock
    NotificacionesClient notificacionesClient;
    @InjectMocks
    RutaService rutaService;

    private RutaReparto ruta;
    private Entrega entregaFallida;
    private Entrega entregaEntregada;

    @BeforeEach
    void setUp() {
        entregaFallida = new Entrega();
        entregaFallida.setId("e-1");
        // Como en la realidad: sale en el camión y la entidad informa que no la recibió.
        entregaFallida.marcarEnTraslado("camion-1");
        entregaFallida.informarNoRecibida("nadie en domicilio");

        entregaEntregada = new Entrega();
        entregaEntregada.setId("e-2");
        entregaEntregada.setEstado(EstadoEntrega.ENTREGADA);

        DestinoRuta destino = new DestinoRuta();
        destino.agregarEntrega(entregaFallida);
        destino.agregarEntrega(entregaEntregada);

        ruta = new RutaReparto();
        ruta.setId("r-1");
        ruta.agregarDestino(destino);
    }

    @Test
    @DisplayName("listarEntregasParaRevisionAdmin - retorna entregas en estado fallido")
    void listarParaRevisionAdmin_retornaEntregasEnEstadoFallido() {
        when(rutaRepository.findAll()).thenReturn(List.of(ruta));

        List<Entrega> pendientes = rutaService.listarEntregasParaRevisionAdmin();

        assertEquals(1, pendientes.size());
        assertEquals(EstadoEntrega.NO_RECIBIDA, pendientes.get(0).getEstado());
    }

    @Test
    @DisplayName("revisarYReplanificar - cambia estado a PENDIENTE y agrega dictamen")
    void revisarYReplanificar_cambiaEstadoAPendienteYAgregaDictamen() {
        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(any(RutaReparto.class))).thenAnswer(i -> i.getArgument(0));

        Entrega actualizada = rutaService.revisarYReplanificar("e-1", "Reprogramar para turno mañana");

        assertEquals(EstadoEntrega.PENDIENTE, actualizada.getEstado());
        assertTrue(actualizada.getMotivoDeIncidencia().contains("Reprogramar para turno mañana"));
    }

    @Test
    @DisplayName("revisarYReplanificar - lanza excepcion si la entrega no esta en estado fallido")
    void revisarYReplanificar_lanzaExcepcionSiEntregaNoEstaEnEstadoFallido() {
        when(rutaRepository.findAll()).thenReturn(List.of(ruta));

        assertThrows(IllegalStateException.class, () ->
            rutaService.revisarYReplanificar("e-2", "Dictamen irrelevante")
        );
    }
}