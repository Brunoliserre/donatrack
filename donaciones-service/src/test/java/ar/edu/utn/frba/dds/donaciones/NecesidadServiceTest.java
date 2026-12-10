package ar.edu.utn.frba.dds.donaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadRecurrente;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.dds.donaciones.services.CatalogoService;
import ar.edu.utn.frba.dds.donaciones.services.NecesidadService;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@DisplayName("Validaciones de NecesidadService")
class NecesidadServiceTest {

    private NecesidadRepository necesidadRepository;
    private EntidadBeneficiariaRepository entidadRepository;
    private CatalogoService catalogo;
    private NecesidadService service;
    private Subcategoria sillas;
    private EntidadBeneficiaria entidad;

    @BeforeEach
    void preparar() {
        necesidadRepository = mock(NecesidadRepository.class);
        entidadRepository = mock(EntidadBeneficiariaRepository.class);
        catalogo = mock(CatalogoService.class);
        service = new NecesidadService(necesidadRepository, entidadRepository, catalogo);

        sillas = new Subcategoria("Sillas", new Categoria("Mobiliario", true), false);
        entidad = new EntidadBeneficiaria();
        when(catalogo.resolverValidandoCategoria(any())).thenReturn(sillas);
        when(entidadRepository.buscarPorId(1L)).thenReturn(Optional.of(entidad));
        when(necesidadRepository.guardar(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    @DisplayName("rechaza con 400 Bad Request una necesidad recurrente con fecha de inicio pasada")
    void rechazaFechaInicioPasadaAlRegistrar() {
        NecesidadRecurrente necesidad = new NecesidadRecurrente(
                sillas, "Sillas", 5, 7, LocalDate.now().minusDays(1));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.registrar(1L, necesidad));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(necesidadRepository, never()).guardar(any());
    }

    @Test
    @DisplayName("acepta una necesidad recurrente con fecha de inicio igual a hoy")
    void aceptaFechaInicioHoyAlRegistrar() {
        NecesidadRecurrente necesidad = new NecesidadRecurrente(
                sillas, "Sillas", 5, 7, LocalDate.now());

        assertSame(necesidad, service.registrar(1L, necesidad));
        verify(necesidadRepository).guardar(necesidad);
    }

    @Test
    @DisplayName("rechaza con 400 Bad Request al actualizar una necesidad recurrente con fecha de inicio pasada")
    void rechazaFechaInicioPasadaAlActualizar() {
        NecesidadRecurrente necesidad = new NecesidadRecurrente(
                sillas, "Sillas", 5, 7, LocalDate.now().minusDays(1));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.actualizar(10L, necesidad));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(necesidadRepository, never()).guardar(any());
    }
}
