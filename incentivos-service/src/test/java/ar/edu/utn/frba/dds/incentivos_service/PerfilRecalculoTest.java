package ar.edu.utn.frba.dds.incentivos_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.GeneradorImagen;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Publicador;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.EstadoDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.Mision;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionCompletitud;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionDonacionesExitosas;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionHabilDonador;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionRacha;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.ProgresoMision;
import java.lang.reflect.Constructor;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** El perfil se recalcula desde las donaciones en cada consulta: lo que tiene que salir igual cada vez. */
@DisplayName("Recálculo del perfil de incentivos")
class PerfilRecalculoTest {

    static class PublicadorContador implements Publicador {
        int publicaciones;
        boolean falla;
        @Override public void publicar(String texto, String imagen, String nombreUsuario) {
            if (falla) throw new IllegalStateException("red social caída");
            publicaciones++;
        }
    }

    private final PublicadorContador publicador = new PublicadorContador();
    private final GeneradorImagen generador = (texto, base) -> base;

    private Insignia insignia(String nombre) {
        return new Insignia(nombre, "texto", "base.png", generador, publicador);
    }

    private static ResumenDonacion resumen(LocalDate fecha, EstadoDonacion estado, int bienes, String categoria,
                                           String entidad) {
        try {
            for (Constructor<?> ctor : ResumenDonacion.class.getDeclaredConstructors()) {
                if (ctor.getParameterCount() == 5) {
                    ctor.setAccessible(true);
                    return (ResumenDonacion) ctor.newInstance(fecha, estado, bienes, categoria, entidad);
                }
            }
            throw new IllegalStateException("sin constructor de 5 parámetros");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ResumenDonacion entregada(LocalDate fecha) {
        return resumen(fecha, EstadoDonacion.ENTREGADA, 1, "Ropa", "Comedor");
    }

    private PerfilIncentivosDonante perfilCon(Mision... misiones) {
        List<ProgresoMision> progresos = new ArrayList<>();
        for (Mision m : misiones) progresos.add(new ProgresoMision(m, 0, m.getOrdenSecuencial() == 1, false, null));
        return new PerfilIncentivosDonante(1L, "Ana", progresos);
    }

    @Test
    @DisplayName("una misión queda cumplida en la fecha de la donación que la completó, no hoy")
    void fechaDeCumplimientoEsLaDeLaDonacion() {
        var perfil = perfilCon(new MisionDonacionesExitosas("primera", 1, 1, CategoriaDonante.COLABORADOR,
                insignia("Primer aporte"), null));
        LocalDate haceUnAnio = LocalDate.of(2025, 3, 10);

        perfil.actualizarConDonacion(entregada(haceUnAnio));

        assertEquals(haceUnAnio, perfil.getProgresos().get(0).getFechaCumplimiento());
        assertEquals(haceUnAnio, perfil.getInsigniasObtenidas().get(0).getFechaObtencion());
        assertEquals(1, perfil.getActividadesMensuales().stream()
                .filter(a -> YearMonth.from(a.getPeriodo()).equals(YearMonth.from(haceUnAnio)))
                .findFirst().orElseThrow().getMisionesCumplidas(), "la misión cuenta en el mes en que se cumplió");
    }

    @Test
    @DisplayName("una racha de hace un año se completa al reproducir el historial, aunque hoy esté cortada")
    void rachaHistoricaSeCompleta() {
        var perfil = perfilCon(new MisionRacha("racha", 3, 1, CategoriaDonante.COLABORADOR, insignia("Constancia"), null));

        perfil.actualizarConDonacion(entregada(LocalDate.of(2025, 1, 5)));
        perfil.actualizarConDonacion(entregada(LocalDate.of(2025, 2, 5)));
        perfil.actualizarConDonacion(entregada(LocalDate.of(2025, 3, 5)));

        assertTrue(perfil.getProgresos().get(0).isCompletada());
        assertEquals(LocalDate.of(2025, 3, 5), perfil.getProgresos().get(0).getFechaCumplimiento());
    }

    @Test
    @DisplayName("una racha en curso pierde el progreso si pasó un mes completo sin donar")
    void rachaEnCursoSeCorta() {
        var perfil = perfilCon(new MisionRacha("racha", 6, 1, CategoriaDonante.COLABORADOR, insignia("Constancia"), null));
        YearMonth hoy = YearMonth.now();
        perfil.actualizarConDonacion(entregada(hoy.minusMonths(4).atDay(1)));
        perfil.actualizarConDonacion(entregada(hoy.minusMonths(3).atDay(1)));
        assertEquals(2, perfil.getProgresos().get(0).getProgresoActual(), "al reproducir llevaba 2 meses seguidos");

        perfil.refrescarProgreso(hoy);

        assertEquals(0, perfil.getProgresos().get(0).getProgresoActual(), "hoy la racha está cortada");
        assertFalse(perfil.getProgresos().get(0).isCompletada());
    }

    @Test
    @DisplayName("si la donación también cumple la siguiente misión, se completan las dos en orden")
    void cadenaSeCompletaEnOrden() {
        Mision segunda = new MisionCompletitud("diversa", 1, 2, CategoriaDonante.COLABORADOR, insignia("Diversidad"), null);
        Mision primera = new MisionDonacionesExitosas("primera", 1, 1, CategoriaDonante.COLABORADOR,
                insignia("Primer aporte"), segunda);
        var perfil = perfilCon(primera, segunda);

        perfil.actualizarConDonacion(entregada(LocalDate.of(2026, 5, 1)));

        assertTrue(perfil.getProgresos().stream().allMatch(ProgresoMision::isCompletada));
        assertEquals(List.of("Primer aporte", "Diversidad"),
                perfil.getInsigniasObtenidas().stream().map(i -> i.getInsignia().getNombre()).toList());
        assertEquals(CategoriaDonante.SOSTENEDOR, perfil.getCategoriaActual());
    }

    @Test
    @DisplayName("Hábil donador pide superar el objetivo: con exactamente 5 bienes falta 1, con 6 se cumple")
    void habilDonadorPideSuperarElObjetivo() {
        var perfil = perfilCon(new MisionHabilDonador("generosa", 5, 1, CategoriaDonante.COLABORADOR,
                insignia("Multiple"), null));

        perfil.actualizarConDonacion(resumen(LocalDate.of(2026, 5, 1), EstadoDonacion.ENTREGADA, 5, "Ropa", "Comedor"));
        ProgresoMision progreso = perfil.getProgresos().get(0);
        assertFalse(progreso.isCompletada(), "5 no supera 5");
        assertEquals(1, progreso.distanciaRestante());

        perfil.actualizarConDonacion(resumen(LocalDate.of(2026, 5, 2), EstadoDonacion.ENTREGADA, 6, "Ropa", "Comedor"));
        assertTrue(progreso.isCompletada());
        assertEquals(0, progreso.distanciaRestante());
    }

    @Test
    @DisplayName("una donación sin fecha (en depósito) suma al total pero no a la actividad mensual")
    void donacionSinFecha() {
        var perfil = perfilCon(new MisionDonacionesExitosas("primera", 5, 1, CategoriaDonante.COLABORADOR,
                insignia("x"), null));

        perfil.actualizarConDonacion(resumen(null, EstadoDonacion.EN_DEPOSITO, 2, "Ropa", null));

        assertEquals(1, perfil.getMetricas().getTotalHistoricoDonaciones());
        assertTrue(perfil.getActividadesMensuales().isEmpty());
    }

    @Test
    @DisplayName("una organización cuenta como ayudada solo si la donación le llegó")
    void organizacionAyudadaSoloSiLlego() {
        var perfil = perfilCon();
        perfil.actualizarConDonacion(resumen(LocalDate.now(), EstadoDonacion.ASIGNACION_REALIZADA, 1, "Ropa", "Caritas"));
        perfil.actualizarConDonacion(resumen(LocalDate.now(), EstadoDonacion.ENTREGADA, 1, "Ropa", "Comedor"));

        assertEquals(1, perfil.getMetricas().getTotalOrganizacionesAyudadas());
    }

    @Test
    @DisplayName("al recalcular se conservan la posición en el ranking, la visibilidad y la difusión de las insignias")
    void conservaLoQueNoSaleDeLasDonaciones() {
        Insignia primerAporte = insignia("Primer aporte");
        var previo = perfilCon(new MisionDonacionesExitosas("primera", 1, 1, CategoriaDonante.COLABORADOR, primerAporte, null));
        previo.actualizarConDonacion(entregada(LocalDate.of(2026, 1, 1)));
        previo.publicarInsigniasPendientes(LocalDate.of(2026, 1, 1));
        previo.getInsigniasObtenidas().get(0).hacerVisible();
        previo.getMetricas().actualizarPosicionRanking(2);
        assertEquals(1, publicador.publicaciones);

        var recalculado = perfilCon(new MisionDonacionesExitosas("primera", 1, 1, CategoriaDonante.COLABORADOR, primerAporte, null));
        recalculado.actualizarConDonacion(entregada(LocalDate.of(2026, 1, 1)));
        recalculado.conservarDe(previo);
        recalculado.publicarInsigniasPendientes(LocalDate.now());

        assertEquals(2, recalculado.getMetricas().getPosicionRankingActivos());
        InsigniaObtenida obtenida = recalculado.getInsigniasObtenidas().get(0);
        assertTrue(obtenida.isVisibleEnPerfil());
        assertEquals(LocalDate.of(2026, 1, 1), obtenida.getFechaPublicacion());
        assertEquals(1, publicador.publicaciones, "no se vuelve a difundir al recalcular");
    }

    @Test
    @DisplayName("si la difusión falla, la insignia queda pendiente y se reintenta la próxima vez")
    void difusionFallidaQuedaPendiente() {
        var perfil = perfilCon(new MisionDonacionesExitosas("primera", 1, 1, CategoriaDonante.COLABORADOR,
                insignia("Primer aporte"), null));
        perfil.actualizarConDonacion(entregada(LocalDate.now()));
        publicador.falla = true;

        perfil.publicarInsigniasPendientes(LocalDate.now());
        assertTrue(perfil.getInsigniasObtenidas().get(0).pendienteDePublicar());
        assertNull(perfil.getInsigniasObtenidas().get(0).getFechaPublicacion());

        publicador.falla = false;
        perfil.publicarInsigniasPendientes(LocalDate.now());
        assertFalse(perfil.getInsigniasObtenidas().get(0).pendienteDePublicar());
        assertEquals(1, publicador.publicaciones);
    }
}
