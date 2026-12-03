package ar.edu.utn.frba.dds.logistica.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.logistica.dto.LandingPublicResponse;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.LandingPublicService;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DemoRutasSeederTest {
    private final RutaRepository rutas = mock(RutaRepository.class);
    private final CamionRepository camiones = mock(CamionRepository.class);
    private final DemoRutasSeeder seeder = new DemoRutasSeeder(rutas, camiones);

    @Test
    @DisplayName("siembra una ruta con 4 entregas confirmadas hacia las entidades 1 y 2")
    void siembraLaRutaDeDemostracion() {
        seeder.run();

        ArgumentCaptor<RutaReparto> captor = ArgumentCaptor.forClass(RutaReparto.class);
        verify(rutas, times(1)).save(captor.capture());
        assertEquals(EstadoRuta.FINALIZADA, captor.getValue().getEstado());
        List<Entrega> entregas = captor.getValue().obtenerEntregas();
        assertEquals(4, entregas.size());
        assertTrue(entregas.stream().allMatch(e -> e.getEstado() == EstadoEntrega.ENTREGADA));
        assertEquals(Set.of("1", "2"), entregas.stream().map(Entrega::getEntidadBeneficiariaId).collect(Collectors.toSet()));
        assertEquals(Set.of("1", "2", "3", "4"), entregas.stream().map(Entrega::getDonacionId).collect(Collectors.toSet()));
    }

    @Test
    @DisplayName("la landing cuenta las 2 entidades de la ruta sembrada")
    void laLandingCuentaLasEntidadesSembradas() {
        RutaReparto ruta = seeder.rutaEntregada(); // antes del when: consulta otro mock y confundiría al stub
        when(rutas.findAll()).thenReturn(List.of(ruta));

        LandingPublicResponse response = new LandingPublicService(rutas).landing();

        assertEquals(2, response.entidadesBeneficiadas());
    }

    @Test
    @DisplayName("si ya hay rutas no carga nada")
    void noCargaSiYaHayRutas() {
        when(rutas.count()).thenReturn(1L);

        seeder.run();

        verify(rutas, never()).save(any());
    }

    @Test
    @DisplayName("un fallo al sembrar no impide que el servicio arranque")
    void unFalloNoTumbaElArranque() {
        when(rutas.save(any())).thenThrow(new IllegalStateException("mongo caído"));

        assertDoesNotThrow(() -> seeder.run());
    }

    @Test
    @DisplayName("si ya existe una ruta INICIADA con todas sus entregas resueltas, la pasa a FINALIZADA")
    void finalizaRutaIniciadaYaResueltaAlArrancar() {
        RutaReparto trabada = seeder.rutaEntregada();
        trabada.setEstado(EstadoRuta.INICIADA);
        when(rutas.count()).thenReturn(1L);
        when(rutas.findAll()).thenReturn(List.of(trabada));

        seeder.run();

        assertEquals(EstadoRuta.FINALIZADA, trabada.getEstado());
        verify(rutas, times(1)).save(trabada);
    }
}
