package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDonante;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.dds.donaciones.services.DonanteService;
import ar.edu.utn.frba.dds.donaciones.services.NotificacionesClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DonanteServiceTest {

    @Mock
    DonanteRepository donanteRepository;
    @Mock
    NotificacionesClient notificacionesClient;
    @InjectMocks
    DonanteService donanteService;

    @Test
    @DisplayName("notificarDonantesInactivos - notifica solo a donantes con mas de 20 dias de inactividad")
    void notificarDonantesInactivos_notificaSoloAInactivos() {
        Donante inactivo = new Donante("Juan Perez", 12345678, TipoDocumento.DNI, TipoDonante.HUMANO);
        inactivo.setId(1L);
        inactivo.setUltimaActividad(LocalDate.now().minusDays(25));

        Donante activo = new Donante("Maria Lopez", 87654321, TipoDocumento.DNI, TipoDonante.HUMANO);
        activo.setId(2L);
        activo.setUltimaActividad(LocalDate.now().minusDays(5));

        when(donanteRepository.listarTodos()).thenReturn(List.of(inactivo, activo));

        donanteService.notificarDonantesInactivos();

        verify(notificacionesClient).notificarInactividad(inactivo);
        verify(notificacionesClient, never()).notificarInactividad(activo);
        verify(donanteRepository).guardar(inactivo);
    }

    @Test
    @DisplayName("notificarDonantesInactivos - no renotifica al mismo donante inactivo si no tuvo nueva actividad")
    void notificarDonantesInactivos_noSpammeaDonanteYaNotificado() {
        Donante inactivoYaNotificado = new Donante("Juan Perez", 12345678, TipoDocumento.DNI, TipoDonante.HUMANO);
        inactivoYaNotificado.setId(1L);
        inactivoYaNotificado.setUltimaActividad(LocalDate.now().minusDays(25));
        inactivoYaNotificado.setFechaUltimaNotificacionInactividad(LocalDate.now().minusDays(1));

        when(donanteRepository.listarTodos()).thenReturn(List.of(inactivoYaNotificado));

        donanteService.notificarDonantesInactivos();

        verify(notificacionesClient, never()).notificarInactividad(any());
    }

    @Test
    @DisplayName("necesitaNotificacionInactividad distingue correctamente el umbral de 20 dias")
    void evaluaUmbralDe20DiasCorrectamente() {
        Donante d = new Donante("Test", 111, TipoDocumento.DNI, TipoDonante.HUMANO);

        d.setUltimaActividad(LocalDate.now().minusDays(19));
        assertFalse(d.necesitaNotificacionInactividad(), "con 19 dias no necesita notificacion");

        d.setUltimaActividad(LocalDate.now().minusDays(21));
        assertTrue(d.necesitaNotificacionInactividad(), "con 21 dias necesita notificacion");
    }
}
