package ar.edu.utn.frba.dds.donaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.dds.donaciones.services.MatchmakingService;
import ar.edu.utn.frba.dds.donaciones.services.NotificacionesClient;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * El ranking se genera en un pedido y la asignación se confirma en otro. En el segundo, la necesidad se vuelve a
 * cargar de la base y es OTRO objeto con el mismo id: por eso estos tests devuelven instancias distintas en cada
 * consulta, como hace la persistencia de verdad (con los mismos objetos la falla no se ve).
 */
class MatchmakingServiceTest {
    DonacionRepository donaciones = mock(DonacionRepository.class);
    NecesidadRepository necesidades = mock(NecesidadRepository.class);
    NotificacionesClient notificaciones = mock(NotificacionesClient.class);
    MatchmakingService service;

    Donacion donacion;
    Necesidad necesidadEnElRanking;     // la que usó el pedido que generó el ranking
    Necesidad necesidadRecargada;       // la misma necesidad (id 1), cargada de nuevo al confirmar

    @BeforeEach
    void datos() {
        Subcategoria abrigo = new Subcategoria("abrigo", new Categoria("ropa", true), false);
        donacion = new Donacion(List.of(new BienUsable("Campera", "foto", abrigo, 2, new UnidadMedida("unidad"), true)));
        donacion.setId(10L);
        necesidadEnElRanking = necesidad(1L, abrigo);
        necesidadRecargada = necesidad(1L, abrigo);

        when(donaciones.buscarPorId(10L)).thenReturn(Optional.of(donacion));
        when(donaciones.guardar(any())).thenAnswer(i -> i.getArgument(0));
        when(necesidades.listarTodas()).thenReturn(List.of(necesidadEnElRanking));
        when(necesidades.buscarPorId(1L)).thenReturn(Optional.of(necesidadRecargada));
        service = new MatchmakingService(donaciones, necesidades, notificaciones);
    }

    @Test
    void confirmsTheAssignmentEvenThoughTheNeedWasReloadedAsAnotherInstance() {
        service.ejecutarParaDonacion(10L);

        Donacion asignada = service.confirmarAsignacion(10L, 1L);

        assertEquals(EstadosDonacion.ASIGNACION_REALIZADA, asignada.getEstado().getTipo());
        assertSame(necesidadRecargada, asignada.getAsignacion().getNecesidad(),
                "la asignación queda sobre la necesidad recién cargada, la que está en la sesión");
        verify(donaciones).guardar(donacion);
        verify(notificaciones).notificarAsignacionAEntidad(necesidadRecargada);
    }

    @Test
    void rejectsANeedThatWasNotInTheRanking() {
        Necesidad otra = necesidad(2L, new Subcategoria("abrigo", new Categoria("ropa", true), false));
        when(necesidades.buscarPorId(2L)).thenReturn(Optional.of(otra));
        service.ejecutarParaDonacion(10L);

        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> service.confirmarAsignacion(10L, 2L));

        assertTrue(error.getMessage().contains("no figura en el ranking"));
        verify(donaciones, never()).guardar(donacion);
    }

    @Test
    void doesNotMatchTwoUnsavedNeedsJustBecauseBothHaveNoId() {
        Subcategoria abrigo = new Subcategoria("abrigo", new Categoria("ropa", true), false);
        Necesidad sinGuardar = necesidad(null, abrigo);
        Necesidad otraSinGuardar = necesidad(null, abrigo);
        when(necesidades.listarTodas()).thenReturn(List.of(sinGuardar));
        when(necesidades.buscarPorId(3L)).thenReturn(Optional.of(otraSinGuardar));
        service.ejecutarParaDonacion(10L);

        assertThrows(IllegalArgumentException.class, () -> service.confirmarAsignacion(10L, 3L));
    }

    @Test
    void cannotConfirmWithoutHavingRunTheMatchmakingFirst() {
        assertThrows(IllegalStateException.class, () -> service.confirmarAsignacion(10L, 1L));
    }

    @Test
    void theRankingIsDiscardedOnceTheAssignmentIsConfirmed() {
        service.ejecutarParaDonacion(10L);
        service.confirmarAsignacion(10L, 1L);

        assertThrows(IllegalStateException.class, () -> service.confirmarAsignacion(10L, 1L));
    }

    @Test
    void matchesSubcategoriesWrittenWithDifferentCaseAccentsOrSpaces() {
        Necesidad escritaDistinto = necesidad(3L, new Subcategoria("  ABRIGÓ ", new Categoria("Ropa", true), false));
        Necesidad otraCosa = necesidad(4L, new Subcategoria("Abrigos de verano", new Categoria("Ropa", true), false));
        when(necesidades.listarTodas()).thenReturn(List.of(escritaDistinto, otraCosa));

        var ranking = service.ejecutarParaDonacion(10L);

        assertEquals(List.of(3L), ranking.getResultados().stream().map(r -> r.getNecesidad().getId()).toList());
    }

    @Test
    void theRankingTellsWhichEntityEachNeedBelongsTo() throws Exception {
        var json = new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules()
                .valueToTree(service.ejecutarParaDonacion(10L));
        var necesidad = json.get("resultados").get(0).get("necesidad");
        assertEquals(7L, necesidad.get("entidadBeneficiariaId").asLong());
        assertEquals("Entidad", necesidad.get("entidadBeneficiariaNombre").asText());
    }

    private static Necesidad necesidad(Long id, Subcategoria subcategoria) {
        EntidadBeneficiaria entidad = new EntidadBeneficiaria("Entidad", "Calle 1");
        entidad.setId(7L);
        NecesidadExtraordinaria n = new NecesidadExtraordinaria(subcategoria, "abrigo", 5);
        n.setId(id);
        n.setEntidadBeneficiaria(entidad);
        return n;
    }
}
