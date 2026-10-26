package ar.edu.utn.frba.dds.donaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.repositories.CargaDonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.dds.donaciones.services.CatalogoService;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.NotificacionesClient;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Logística reintenta la confirmación si no supo si llegó: la segunda vez no es un error ni se notifica de nuevo. */
class ConfirmarEntregaReintentoTest {

    @Test
    @DisplayName("confirmar dos veces la misma entrega deja la donación entregada y notifica una sola vez")
    void confirmarDosVecesEsIdempotente() {
        Donacion donacion = new Donacion(List.of(new BienUsable("Campera", "foto",
                new Subcategoria("Ropa", new Categoria("Vestimenta", true), false), 5, new UnidadMedida("unidad"), false)));
        donacion.marcarAsignacionRealizada(new AsignacionDonacion(donacion, null, 1.0, LocalDate.now()));
        donacion.marcarListaParaEntregar();
        donacion.marcarEnTraslado();

        DonacionRepository repositorio = mock(DonacionRepository.class);
        when(repositorio.buscarPorId(10L)).thenReturn(Optional.of(donacion));
        when(repositorio.guardar(any())).thenAnswer(inv -> inv.getArgument(0));
        NotificacionesClient notificaciones = mock(NotificacionesClient.class);
        DonacionService service = new DonacionService(repositorio, mock(DonanteRepository.class),
                mock(CargaDonacionRepository.class), notificaciones, mock(CatalogoService.class));

        service.confirmarEntrega(10L);
        service.confirmarEntrega(10L);

        assertEquals(EstadosDonacion.ENTREGADA, donacion.getEstado().getTipo());
        verify(notificaciones, times(1)).notificarEntregaConfirmada(donacion);
        verify(repositorio, times(1)).guardar(donacion);
    }
}
