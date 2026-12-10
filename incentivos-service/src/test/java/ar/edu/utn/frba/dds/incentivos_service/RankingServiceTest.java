package ar.edu.utn.frba.dds.incentivos_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.incentivos_service.dto.RankingMensualResponse;
import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient.DonacionesPorDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ActividadMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.DonacionExternaDTO;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.EstadoDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.EntradaRankingMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import ar.edu.utn.frba.dds.incentivos_service.repositories.RankingMensualDonantesRepository;
import ar.edu.utn.frba.dds.incentivos_service.services.IncentivosService;
import ar.edu.utn.frba.dds.incentivos_service.services.RankingService;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("RankingService y el orden del ranking mensual")
class RankingServiceTest {

    private final YearMonth mes = YearMonth.now();
    private RankingMensualDonantesRepository rankings;
    private PerfilIncentivosDonanteRepository perfiles;
    private IncentivosService incentivos;
    private DonacionesClient donaciones;
    private RankingService servicio;

    @BeforeEach
    void preparar() {
        rankings = mock(RankingMensualDonantesRepository.class);
        perfiles = mock(PerfilIncentivosDonanteRepository.class);
        incentivos = mock(IncentivosService.class);
        donaciones = mock(DonacionesClient.class);
        servicio = new RankingService(rankings, perfiles, incentivos, donaciones);
        when(rankings.findByPeriodo(any())).thenReturn(Optional.empty());
    }

    private PerfilIncentivosDonante perfil(long donanteId, YearMonth periodo, int misiones, int donacionesDelMes) {
        PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(donanteId, "donante-" + donanteId, List.of());
        ActividadMensual actividad = new ActividadMensual(periodo.atDay(1));
        for (int i = 0; i < misiones; i++) actividad.registrarMisionCumplida();
        for (int i = 0; i < donacionesDelMes; i++) actividad.registrarDonacion();
        perfil.getActividadesMensuales().add(actividad);
        return perfil;
    }

    private List<Long> ordenDeDonantes(RankingMensualResponse respuesta) {
        return respuesta.entradas().stream().map(RankingMensualResponse.Entrada::donanteId).toList();
    }

    @Test
    @DisplayName("ordena por misiones, desempata por donaciones y luego por id de donante")
    void ordenaYDesempata() {
        var ranking = new RankingMensualDonantes(mes.atDay(1));
        ranking.agregarEntrada(new EntradaRankingMensual(perfil(5, mes, 1, 9), mes));
        ranking.agregarEntrada(new EntradaRankingMensual(perfil(3, mes, 2, 1), mes));
        ranking.agregarEntrada(new EntradaRankingMensual(perfil(4, mes, 2, 4), mes));
        ranking.agregarEntrada(new EntradaRankingMensual(perfil(2, mes, 2, 4), mes));

        ranking.posicionar();

        assertEquals(List.of(2L, 4L, 3L, 5L),
                ranking.getEntradas().stream().map(e -> e.getPerfil().getDonanteId()).toList());
        assertEquals(List.of(1, 2, 3, 4),
                ranking.getEntradas().stream().map(EntradaRankingMensual::getPosicion).toList());
    }

    @Test
    @DisplayName("el mes en curso se calcula en el momento, sin guardar ranking ni tocar las métricas")
    void mesEnCursoAlVuelo() {
        var ana = perfil(1, mes, 3, 5);
        var beto = perfil(2, mes, 1, 9);
        when(donaciones.obtenerIdsDeDonantes()).thenReturn(List.of(2L, 1L));
        when(donaciones.obtenerDonacionesDeDonante(1L)).thenReturn(List.of());
        when(donaciones.obtenerDonacionesDeDonante(2L)).thenReturn(List.of());
        when(incentivos.calcularPerfil(org.mockito.ArgumentMatchers.eq(1L), any(), any(), any())).thenReturn(ana);
        when(incentivos.calcularPerfil(org.mockito.ArgumentMatchers.eq(2L), any(), any(), any())).thenReturn(beto);

        var respuesta = servicio.obtener(mes);

        assertFalse(respuesta.cerrado());
        assertEquals(mes.toString(), respuesta.periodo());
        assertEquals(List.of(1L, 2L), ordenDeDonantes(respuesta));
        assertEquals(new RankingMensualResponse.Entrada(1, 1L, 3, 5), respuesta.entradas().get(0));
        verify(rankings, never()).save(any());
        assertEquals(0, ana.getMetricas().getPosicionRankingActivos(), "mostrar el mes en curso no cierra el ranking");
    }

    @Test
    @DisplayName("un mes cerrado sale de lo persistido, sin consultar donaciones")
    void mesCerradoSalePersistido() {
        YearMonth cerradoEn = mes.minusMonths(1);
        var cerrado = new RankingMensualDonantes(cerradoEn.atDay(1));
        cerrado.agregarEntrada(new EntradaRankingMensual(perfil(7, cerradoEn, 4, 6), cerradoEn));
        cerrado.cerrarPeriodo();
        when(rankings.findByPeriodo(cerradoEn.atDay(1))).thenReturn(Optional.of(cerrado));

        var respuesta = servicio.obtener(cerradoEn);

        assertTrue(respuesta.cerrado());
        assertEquals(List.of(new RankingMensualResponse.Entrada(1, 7L, 4, 6)), respuesta.entradas());
        verify(donaciones, never()).obtenerIdsDeDonantes();
    }

    @Test
    @DisplayName("un mes futuro o sin cierre no tiene ranking")
    void mesSinRankingVacio() {
        for (YearMonth otro : List.of(mes.plusMonths(1), mes.minusMonths(5))) {
            var respuesta = servicio.obtener(otro);
            assertFalse(respuesta.cerrado());
            assertTrue(respuesta.entradas().isEmpty());
        }
    }

    @Test
    @DisplayName("si donaciones no responde, el ranking usa los perfiles guardados en vez de fallar")
    void donacionesCaidoUsaLosGuardados() {
        var ana = perfil(1, mes, 2, 2);
        when(perfiles.findAll()).thenReturn(List.of(ana));
        when(donaciones.obtenerIdsDeDonantes()).thenThrow(new IllegalStateException("caído"));
        when(donaciones.obtenerDonacionesDeDonante(anyLong())).thenThrow(new IllegalStateException("caído"));

        assertEquals(List.of(1L), ordenDeDonantes(servicio.obtener(mes)));
    }

    @Test
    @DisplayName("usa una única llamada en lote de donaciones y no recalcula donantes sin donaciones aunque tengan perfil guardado")
    void usaLoteDeDonacionesSinNMasUno() {
        var donacionAna = new DonacionExternaDTO(mes.atDay(5), EstadoDonacion.ENTREGADA, 2, "Ropa", "Comedor");
        when(perfiles.findAll()).thenReturn(List.of(perfil(2L, mes, 0, 0)));
        when(donaciones.obtenerTodasLasDonacionesPorDonante())
                .thenReturn(new DonacionesPorDonante(Map.of(1L, List.of(donacionAna)), Map.of(1L, "Ana")));
        when(donaciones.obtenerIdsDeDonantes()).thenReturn(List.of(1L, 2L, 3L));
        when(incentivos.calcularPerfil(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq("Ana"),
                org.mockito.ArgumentMatchers.eq(List.of(donacionAna)), any()))
                .thenReturn(perfil(1L, mes, 1, 1));

        var respuesta = servicio.obtener(mes);

        assertEquals(List.of(1L), ordenDeDonantes(respuesta));
        verify(donaciones).obtenerTodasLasDonacionesPorDonante();
        verify(incentivos, never()).obtenerPerfil(anyLong());
        verify(incentivos, never()).obtenerPerfilConDonaciones(anyLong(), any(), any());
        verify(incentivos, never()).calcularPerfil(org.mockito.ArgumentMatchers.eq(2L), any(), any(), any());
        verify(incentivos, never()).calcularPerfil(org.mockito.ArgumentMatchers.eq(3L), any(), any(), any());
    }

    @Test
    @DisplayName("si ningún donante tuvo actividad en el período, el ranking queda vacío")
    void sinActividadEnPeriodoQuedaVacio() {
        when(donaciones.obtenerTodasLasDonacionesPorDonante())
                .thenReturn(new DonacionesPorDonante(Map.of(), Map.of()));
        when(donaciones.obtenerIdsDeDonantes()).thenReturn(List.of(1L, 2L));

        var respuesta = servicio.obtener(mes);

        assertTrue(respuesta.entradas().isEmpty());
    }
}
