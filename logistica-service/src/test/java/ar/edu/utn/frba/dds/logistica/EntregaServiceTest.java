package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.repositories.EntregaRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.EntregaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntregaServiceTest {

    @Mock
    EntregaRepository entregaRepository;
    @Mock
    RutaRepository rutaRepository;
    @InjectMocks
    EntregaService entregaService;

    @Test
    @DisplayName("listarParaRevisionAdmin - retorna entregas filtradas por el repositorio")
    void listarParaRevisionAdmin_retornaEntregasEnEstadoFallido() {
        Entrega fallida = new Entrega();
        fallida.setId(1L);
        fallida.informarNoRecibida("nadie en domicilio");

        when(entregaRepository.listarParaRevisionAdmin()).thenReturn(List.of(fallida));

        List<Entrega> pendientes = entregaService.listarParaRevisionAdmin();

        assertEquals(1, pendientes.size());
        assertEquals(EstadoEntrega.NO_RECIBIDA, pendientes.get(0).getEstado());
    }

    @Test
    @DisplayName("revisarYReplanificar - cambia estado a PENDIENTE y agrega dictamen del administrador")
    void revisarYReplanificar_cambiaEstadoAPendienteYAgregaDictamen() {
        Entrega entrega = new Entrega();
        entrega.setId(10L);
        entrega.informarNoRecibida("domicilio cerrado");

        when(entregaRepository.buscarPorId(10L)).thenReturn(Optional.of(entrega));
        when(entregaRepository.guardar(any(Entrega.class))).thenAnswer(i -> i.getArgument(0));

        Entrega actualizada = entregaService.revisarYReplanificar(10L, "Reprogramar para turno mañana");

        assertEquals(EstadoEntrega.PENDIENTE, actualizada.getEstado());
        assertTrue(actualizada.getMotivoDeIncidencia().contains("Reprogramar para turno mañana"));
        verify(entregaRepository).guardar(entrega);
    }

    @Test
    @DisplayName("revisarYReplanificar - lanza excepcion si la entrega no estaba en estado fallido")
    void revisarYReplanificar_lanzaExcepcionSiEntregaNoEstaEnEstadoFallido() {
        Entrega entrega = new Entrega();
        entrega.setId(20L);
        entrega.setEstado(EstadoEntrega.ENTREGADA);

        when(entregaRepository.buscarPorId(20L)).thenReturn(Optional.of(entrega));

        assertThrows(IllegalStateException.class, () ->
                entregaService.revisarYReplanificar(20L, "Dictamen irrelevante")
        );
    }
}
