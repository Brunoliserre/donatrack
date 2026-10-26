package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.dto.LandingPublicResponse;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.services.DonanteService;
import ar.edu.utn.frba.dds.donaciones.services.LandingPublicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LandingPublicServiceTest {

    @Mock
    DonacionRepository donacionRepository;
    @Mock
    DonanteService donanteService;
    @InjectMocks
    LandingPublicService landingPublicService;

    private Subcategoria subcategoria;
    private Necesidad necesidad;

    @BeforeEach
    void setUp() {
        subcategoria = new Subcategoria("Sillas", new Categoria("Mobiliario", true), false);
        necesidad = new NecesidadExtraordinaria(subcategoria, "Sillas para el comedor", 10);
        EntidadBeneficiaria entidad = new EntidadBeneficiaria("Comedor Sol", "Calle 123");
        necesidad.setEntidadBeneficiaria(entidad);
    }

    @Test
    @DisplayName("landing - agrega entregadas, bienes y donantes, y arma las entregas recientes")
    void landing_agregaEntregadasYBienesYArmaRecientes() {
        Donacion entregada = donacionEntregada(1L, 3);
        when(donacionRepository.findByEstadoActualTipo(EstadosDonacion.ENTREGADA))
                .thenReturn(List.of(entregada));
        when(donanteService.contar()).thenReturn(5L);

        LandingPublicResponse response = landingPublicService.landing();

        assertEquals(1, response.donacionesEntregadas());
        assertEquals(3, response.bienesDistribuidos());
        assertEquals(5, response.donantesRegistrados());
        assertFalse(response.fechasIncompletas());
        assertEquals(1, response.recientes().size());
        assertEquals("Sillas de oficina", response.recientes().get(0).descripcion());
        assertEquals("Mobiliario", response.recientes().get(0).categoria());
        assertEquals("Comedor Sol", response.recientes().get(0).destino());
        assertEquals(LocalDate.now(), response.recientes().get(0).fecha());
    }

    @Test
    @DisplayName("landing - sin entregadas devuelve contadores en cero y lista vacia")
    void landing_sinEntregadasDevuelveCeros() {
        when(donacionRepository.findByEstadoActualTipo(EstadosDonacion.ENTREGADA)).thenReturn(List.of());
        when(donanteService.contar()).thenReturn(0L);

        LandingPublicResponse response = landingPublicService.landing();

        assertEquals(0, response.donacionesEntregadas());
        assertEquals(0, response.bienesDistribuidos());
        assertEquals(0, response.donantesRegistrados());
        assertFalse(response.fechasIncompletas());
        assertTrue(response.recientes().isEmpty());
        assertTrue(response.mapa().isEmpty());
    }

    @Test
    @DisplayName("landing - el mapa tiene un punto por entidad ubicada, con sus donaciones y bienes sumados")
    void landing_mapaAgrupaPorEntidadUbicada() {
        EntidadBeneficiaria comedor = necesidad.getEntidadBeneficiaria();
        comedor.setId(1L);
        comedor.setLatitud(-34.6);
        comedor.setLongitud(-58.4);
        when(donacionRepository.findByEstadoActualTipo(EstadosDonacion.ENTREGADA))
                .thenReturn(List.of(donacionEntregada(1L, 3), donacionEntregada(2L, 4)));

        LandingPublicResponse response = landingPublicService.landing();

        assertEquals(1, response.mapa().size());
        LandingPublicResponse.PuntoMapa punto = response.mapa().get(0);
        assertEquals("Comedor Sol", punto.entidad());
        assertEquals(-34.6, punto.latitud());
        assertEquals(-58.4, punto.longitud());
        assertEquals(2, punto.donaciones());
        assertEquals(7, punto.bienes());
        assertEquals(List.of("Mobiliario"), punto.categorias());
        assertEquals(LocalDate.now(), punto.ultimaEntrega());
    }

    @Test
    @DisplayName("landing - una entidad sin coordenadas no aparece en el mapa pero sí en los contadores")
    void landing_mapaExcluyeEntidadSinUbicacion() {
        necesidad.getEntidadBeneficiaria().setId(1L);
        when(donacionRepository.findByEstadoActualTipo(EstadosDonacion.ENTREGADA))
                .thenReturn(List.of(donacionEntregada(1L, 3)));

        LandingPublicResponse response = landingPublicService.landing();

        assertEquals(1, response.donacionesEntregadas());
        assertTrue(response.mapa().isEmpty());
    }

    private Donacion donacionEntregada(Long id, int cantidad) {
        Bien bien = new BienUsable("Sillas de oficina", null, subcategoria, cantidad,
                new UnidadMedida("Unidad"), false);
        Donacion donacion = new Donacion(List.of(bien));
        donacion.setId(id);
        AsignacionDonacion asignacion =
                new AsignacionDonacion(donacion, necesidad, 1.0, LocalDate.now());
        donacion.marcarAsignacionRealizada(asignacion);
        donacion.marcarListaParaEntregar();
        donacion.marcarEnTraslado();
        donacion.confirmarEntrega();
        return donacion;
    }
}
