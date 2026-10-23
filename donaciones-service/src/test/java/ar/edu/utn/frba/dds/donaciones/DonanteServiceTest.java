package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.dto.DonanteSelectorDto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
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
import org.springframework.data.domain.SliceImpl;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

    @Test
    @DisplayName("buscarParaSelector busca un documento numerico de forma exacta")
    void buscaDocumentoExactoParaElSelector() {
        var donante = new DonanteSelectorDto(1L, "Juan Perez", TipoDonante.HUMANO,
                TipoDocumento.DNI, 12345678L);
        when(donanteRepository.buscarParaSelectorPorDocumento(eq(12345678L), any()))
                .thenReturn(new SliceImpl<>(List.of(donante)));

        var resultado = donanteService.buscarParaSelector("12345678", 0, 20);

        assertTrue(resultado.donantes().contains(donante));
        verify(donanteRepository).buscarParaSelectorPorDocumento(eq(12345678L), any());
        verify(donanteRepository, never()).buscarParaSelectorPorNombreOEmail(any(), any(), any());
    }

    @Test
    @DisplayName("buscarParaSelector consulta nombre y correo sin duplicar por medios de contacto")
    void buscaNombreOCorreoParaElSelector() {
        var donante = new DonanteSelectorDto(2L, "Ana Lopez", TipoDonante.HUMANO,
                TipoDocumento.DNI, 23456789L);
        when(donanteRepository.buscarParaSelectorPorNombreOEmail(eq("ana@mail.com"), eq(TipoContacto.EMAIL), any()))
                .thenReturn(new SliceImpl<>(List.of(donante)));

        var resultado = donanteService.buscarParaSelector("ana@mail.com", 0, 20);

        assertTrue(resultado.donantes().contains(donante));
        verify(donanteRepository).buscarParaSelectorPorNombreOEmail(eq("ana@mail.com"), eq(TipoContacto.EMAIL), any());
    }
}
