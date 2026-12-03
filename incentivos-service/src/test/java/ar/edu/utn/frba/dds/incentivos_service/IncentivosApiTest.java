package ar.edu.utn.frba.dds.incentivos_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.incentivos_service.dto.InsigniaObtenidaResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.MetricasActividadResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.MetricasGlobalesResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.MisionEstadoResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.RankingDestacadosResponse;
import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Publicador;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.DonacionExternaDTO;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.EstadoDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.MetricasGlobales;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.Mision;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionCompletitud;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionDonacionesExitosas;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionHabilDonador;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.ProgresoMision;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.EntradaRankingMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import ar.edu.utn.frba.dds.incentivos_service.services.CatalogoMisiones;
import ar.edu.utn.frba.dds.incentivos_service.services.IncentivosService;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Las respuestas nuevas de la API y el servicio que las arma, con donaciones y la base simuladas. */
@DisplayName("API de incentivos: misiones, métricas, insignias, podio y métricas globales")
class IncentivosApiTest {

    private final AtomicInteger publicaciones = new AtomicInteger();
    private final Publicador publicador = (texto, imagen, usuario) -> publicaciones.incrementAndGet();
    private Insignia primerAporte;
    private Insignia multiple;
    private Insignia diversidad;
    private Mision primera;
    private Mision generosa;
    private Mision diversa;

    private DonacionesClient donaciones;
    private PerfilIncentivosDonanteRepository perfiles;
    private IncentivosService servicio;
    private ar.edu.utn.frba.dds.incentivos_service.integracion.notificaciones.NotificacionesClient notificaciones;

    private static void setId(Object entidad, long id) {
        try {
            Field campo = entidad.getClass().getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(entidad, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private Insignia insignia(long id, String nombre) {
        Insignia insignia = new Insignia(nombre, "texto de " + nombre, "base.png", (t, base) -> base, publicador);
        setId(insignia, id);
        return insignia;
    }

    private static DonacionExternaDTO donacion(LocalDate fecha, EstadoDonacion estado, int cantidad, String categoria,
                                               String entidad) {
        DonacionExternaDTO dto = new DonacionExternaDTO(fecha, estado, cantidad, "sub-" + categoria, entidad);
        dto.setCategoria(categoria);
        return dto;
    }

    @BeforeEach
    void preparar() {
        primerAporte = insignia(1, "Primer aporte");
        multiple = insignia(2, "Multiple");
        diversidad = insignia(3, "Diversidad");
        diversa = new MisionCompletitud("Donante diverso", 3, 3, CategoriaDonante.SOSTENEDOR, diversidad, null);
        generosa = new MisionHabilDonador("Donacion generosa", 5, 2, CategoriaDonante.SOSTENEDOR, multiple, diversa);
        primera = new MisionDonacionesExitosas("Primera donacion exitosa", 1, 1, CategoriaDonante.COLABORADOR,
                primerAporte, generosa);

        CatalogoMisiones catalogo = mock(CatalogoMisiones.class);
        when(catalogo.crearProgresoInicial()).thenAnswer(llamada -> List.of(
                new ProgresoMision(primera, 0, true, false, null),
                new ProgresoMision(generosa, 0, false, false, null),
                new ProgresoMision(diversa, 0, false, false, null)));
        donaciones = mock(DonacionesClient.class);
        perfiles = mock(PerfilIncentivosDonanteRepository.class);
        when(perfiles.save(any())).thenAnswer(llamada -> llamada.getArgument(0));
        when(perfiles.findByDonanteId(8L)).thenReturn(Optional.empty());
        when(donaciones.obtenerNombreDonante(8L)).thenReturn("Ana Pérez");
        notificaciones = mock(ar.edu.utn.frba.dds.incentivos_service.integracion.notificaciones.NotificacionesClient.class);
        servicio = new IncentivosService(donaciones, catalogo, perfiles, notificaciones);
    }

    // ---- avisos al donante
    @Test
    @DisplayName("el primer cálculo del perfil no avisa nada: es el punto de partida")
    void elPrimerCalculoNoAvisa() {
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of(
                donacion(LocalDate.of(2026, 9, 1), EstadoDonacion.ENTREGADA, 1, "Ropa", "Comedor")));

        servicio.obtenerPerfil(8L);

        org.mockito.Mockito.verifyNoInteractions(notificaciones);
    }

    @Test
    @DisplayName("al cumplir una misión se avisa la insignia nueva y la nueva categoría, una sola vez")
    void avisaMisionCumplidaYNuevaCategoria() {
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of());
        PerfilIncentivosDonante sinLogros = servicio.obtenerPerfil(8L);
        when(perfiles.findByDonanteId(8L)).thenReturn(Optional.of(sinLogros));
        var contacto = new DonacionesClient.Contacto("EMAIL", "ana@mail.com");
        when(donaciones.obtenerContacto(8L)).thenReturn(contacto);
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of(
                donacion(LocalDate.of(2026, 9, 1), EstadoDonacion.ENTREGADA, 1, "Ropa", "Comedor")));

        PerfilIncentivosDonante conLogros = servicio.obtenerPerfil(8L);

        org.mockito.Mockito.verify(notificaciones).notificar(org.mockito.ArgumentMatchers.eq("MISION_CUMPLIDA"),
                org.mockito.ArgumentMatchers.eq(8L), org.mockito.ArgumentMatchers.eq(contacto),
                org.mockito.ArgumentMatchers.contains("Primer aporte"));
        org.mockito.Mockito.verify(notificaciones).notificar(org.mockito.ArgumentMatchers.eq("CAMBIO_CATEGORIA"),
                org.mockito.ArgumentMatchers.eq(8L), org.mockito.ArgumentMatchers.eq(contacto),
                org.mockito.ArgumentMatchers.contains("Sostenedor"));

        // Recalcular de nuevo con lo mismo no repite los avisos.
        when(perfiles.findByDonanteId(8L)).thenReturn(Optional.of(conLogros));
        servicio.obtenerPerfil(8L);
        org.mockito.Mockito.verify(notificaciones, org.mockito.Mockito.times(2))
                .notificar(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyString());
    }

    // ---- misiones con estado
    @Test
    @DisplayName("el estado de misiones muestra la cumplida, la en curso con lo que falta y la bloqueada")
    void estadoDeMisiones() {
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of(
                donacion(LocalDate.of(2026, 9, 1), EstadoDonacion.ENTREGADA, 3, "Ropa", "Comedor")));

        var estados = servicio.obtenerPerfil(8L).getProgresos().stream().map(MisionEstadoResponse::desde).toList();

        assertEquals(MisionEstadoResponse.COMPLETADA, estados.get(0).estado());
        assertEquals(LocalDate.of(2026, 9, 1), estados.get(0).fechaCumplimiento());
        assertEquals(0, estados.get(0).distanciaRestante());

        MisionEstadoResponse enCurso = estados.get(1);
        assertEquals(MisionEstadoResponse.EN_CURSO, enCurso.estado());
        assertEquals("HABIL_DONADOR", enCurso.tipo());
        assertEquals(3, enCurso.progreso());
        assertEquals(5, enCurso.objetivo());
        assertEquals(6, enCurso.meta(), "hay que superar 5");
        assertEquals(3, enCurso.distanciaRestante());
        assertEquals("Multiple", enCurso.insignia());

        assertEquals(MisionEstadoResponse.BLOQUEADA, estados.get(2).estado());
        assertEquals(0, estados.get(2).progreso());
    }

    // ---- métricas del donante
    @Test
    @DisplayName("las métricas traen el nombre real, totales de impacto y la actividad de cada mes en orden")
    void metricasDelDonante() {
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of(
                donacion(LocalDate.of(2026, 10, 2), EstadoDonacion.ASIGNACION_REALIZADA, 4, "Ropa", "Caritas"),
                donacion(LocalDate.of(2026, 8, 15), EstadoDonacion.ENTREGADA, 3, "Ropa", "Comedor"),
                donacion(null, EstadoDonacion.EN_DEPOSITO, 2, "Muebles", null)));

        var metricas = MetricasActividadResponse.desde(servicio.obtenerPerfil(8L));

        assertEquals("Ana Pérez", metricas.nombreUsuario());
        assertEquals(3, metricas.totalDonacionesHistorico());
        assertEquals(1, metricas.donacionesExitosas());
        assertEquals(9, metricas.totalBienesDonados());
        assertEquals(1, metricas.totalOrganizacionesAyudadas(), "Caritas todavía no la recibió");
        assertEquals(List.of("2026-08", "2026-10"),
                metricas.actividadesMensuales().stream().map(MetricasActividadResponse.Actividad::periodo).toList());
        assertEquals(1, metricas.actividadesMensuales().get(0).misionesCumplidas());
    }

    // ---- recálculo contra lo guardado y visibilidad
    @Test
    @DisplayName("al recalcular conserva la posición del ranking y no vuelve a difundir lo ya difundido")
    void recalculoConservaLoGuardado() {
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of(
                donacion(LocalDate.of(2026, 9, 1), EstadoDonacion.ENTREGADA, 1, "Ropa", "Comedor")));
        PerfilIncentivosDonante primeraVez = servicio.obtenerPerfil(8L);
        assertEquals(1, publicaciones.get(), "la insignia nueva se difunde");
        primeraVez.getMetricas().actualizarPosicionRanking(2);
        primeraVez.getInsigniasObtenidas().get(0).hacerVisible();
        when(perfiles.findByDonanteId(8L)).thenReturn(Optional.of(primeraVez));

        PerfilIncentivosDonante segundaVez = servicio.obtenerPerfil(8L);

        assertEquals(2, segundaVez.getMetricas().getPosicionRankingActivos());
        assertTrue(segundaVez.getInsigniasObtenidas().get(0).isVisibleEnPerfil());
        assertEquals(1, publicaciones.get(), "no se difunde de nuevo");
    }

    @Test
    @DisplayName("si donaciones no da el nombre se usa el guardado")
    void nombreGuardadoSiDonacionesNoResponde() {
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of());
        PerfilIncentivosDonante guardado = servicio.obtenerPerfil(8L);
        when(perfiles.findByDonanteId(8L)).thenReturn(Optional.of(guardado));
        when(donaciones.obtenerNombreDonante(8L)).thenThrow(new IllegalStateException("caído"));

        assertEquals("Ana Pérez", servicio.obtenerPerfil(8L).getNombreUsuario());
    }

    @Test
    @DisplayName("mostrar u ocultar una insignia obtenida; una que no obtuvo no se encuentra")
    void cambiarVisibilidad() {
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of(
                donacion(LocalDate.of(2026, 9, 1), EstadoDonacion.ENTREGADA, 1, "Ropa", "Comedor")));

        var visible = servicio.cambiarVisibilidad(8L, 1L, true);
        assertTrue(visible.orElseThrow().isVisibleEnPerfil());

        assertFalse(servicio.cambiarVisibilidad(8L, 2L, true).isPresent(), "la insignia 2 no la obtuvo");
    }

    // ---- podio y métricas globales
    @Test
    @DisplayName("el podio trae los tres primeros en orden, con nombre y categoría; sin cierres, vacío")
    void podio() {
        YearMonth septiembre = YearMonth.of(2026, 9);
        RankingMensualDonantes ranking = new RankingMensualDonantes(septiembre.atDay(1));
        for (int i = 1; i <= 4; i++) {
            ranking.agregarEntrada(new EntradaRankingMensual(new PerfilIncentivosDonante((long) i, "donante " + i,
                    new ArrayList<>()), septiembre));
        }
        // el primero tiene dos insignias y eligió mostrar solo una
        var primero = ranking.getEntradas().get(0).getPerfil();
        primero.getInsigniasObtenidas().add(new ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida(primerAporte));
        primero.getInsigniasObtenidas().add(new ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida(multiple));
        primero.getInsigniasObtenidas().get(0).hacerVisible();
        ranking.posicionar();

        var podio = RankingDestacadosResponse.de(ranking);

        assertEquals("2026-09", podio.periodo());
        assertEquals(List.of(1, 2, 3), podio.destacados().stream().map(RankingDestacadosResponse.Destacado::posicion).toList());
        assertEquals("donante 1", podio.destacados().get(0).nombreUsuario());
        assertEquals(CategoriaDonante.COLABORADOR, podio.destacados().get(0).categoria());
        assertEquals(List.of("Primer aporte"), podio.destacados().get(0).insigniasVisibles(), "solo las visibles");
        assertEquals(List.of(), podio.destacados().get(1).insigniasVisibles());
        assertNull(RankingDestacadosResponse.vacio().periodo());
    }

    @Test
    @DisplayName("las métricas globales cuentan todas las categorías (aunque estén en 0) y la serie mensual ordenada")
    void metricasGlobales() {
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of(
                donacion(LocalDate.of(2026, 10, 1), EstadoDonacion.ENTREGADA, 1, "Ropa", "Comedor"),
                donacion(LocalDate.of(2026, 9, 1), EstadoDonacion.EN_TRASLADO, 1, "Ropa", "Comedor")));
        PerfilIncentivosDonante ana = servicio.obtenerPerfil(8L);

        var globales = MetricasGlobalesResponse.desde(new MetricasGlobales(List.of(ana)));

        assertEquals(2, globales.totalDonaciones());
        assertEquals(1, globales.totalDonantes());
        assertEquals(3, globales.donantesPorCategoria().size());
        assertEquals(1L, globales.donantesPorCategoria().get(CategoriaDonante.SOSTENEDOR));
        assertEquals(0L, globales.donantesPorCategoria().get(CategoriaDonante.TRANSFORMADOR));
        assertEquals(List.of(new MetricasGlobalesResponse.Periodo("2026-09", 1, 0),
                new MetricasGlobalesResponse.Periodo("2026-10", 1, 1)), globales.evolucionMensual());
    }

    @Test
    @DisplayName("la insignia obtenida expone evidencia de difusión: fechaPublicacion, textoPublicacion e imagenUrl")
    void evidenciaDifusionEnInsigniaResponse() {
        when(donaciones.obtenerDonacionesDeDonante(8L)).thenReturn(List.of(
                donacion(LocalDate.of(2026, 9, 1), EstadoDonacion.ENTREGADA, 1, "Ropa", "Comedor")));
        PerfilIncentivosDonante ana = servicio.obtenerPerfil(8L);

        var obtenida = ana.getInsigniasObtenidas().get(0);
        var dto = InsigniaObtenidaResponse.desde(obtenida, ana.getNombreUsuario());

        assertEquals(LocalDate.now(), dto.fechaPublicacion());
        assertTrue(dto.textoPublicacion().contains("Ana Pérez"));
        assertTrue(dto.textoPublicacion().contains("Primer aporte"));
        assertEquals("/images/base.png", dto.imagenUrl());
    }
}
