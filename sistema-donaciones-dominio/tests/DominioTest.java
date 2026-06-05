import bienes.Bien;
import bienes.BienUsable;
import bienes.BienPerecedero;
import bienes.UnidadDeBien;
import categorias.Categoria;
import categorias.Subcategoria;
import donaciones.CargaDonacion;
import donaciones.Donacion;
import donaciones.AsignacionDonacion;
import necesidades.NecesidadExtraordinaria;
import necesidades.NecesidadRecurrente;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;

public class DominioTest {
    private static int total = 0;
    private static int passed = 0;

    public static void main(String[] args) {
        run("segmenta por subcategoria y vencimiento en perecederos", DominioTest::segmentaPerecederosPorSubcategoriaYVencimiento);
        run("segmenta bienes usables por estado", DominioTest::segmentaNoPerecederosUsablesPorEstado);
        run("segmenta bienes no usables en una sola donacion", DominioTest::segmentaNoPerecederosNoUsablesEnUnaSolaDonacion);
        run("donacion expone metadatos del primer bien del grupo", DominioTest::donacionExponeMetadatosConsistentes);
        run("necesidad extraordinaria se satisface con cantidad suficiente", DominioTest::necesidadExtraordinariaSeSatisfaceConCantidadSuficiente);
        run("recurrente cuenta solo asignaciones dentro del periodo", DominioTest::recurrenteCuentaSoloLoDentroDelPeriodo);
        run("necesidad rechaza donacion de otra subcategoria", DominioTest::necesidadRechazaOtraSubcategoria);
        run("necesidad rechaza nuevas asignaciones si ya esta satisfecha", DominioTest::necesidadRechazaAsignacionSiYaEstaSatisfecha);

        System.out.println();
        System.out.println("Tests aprobados: " + passed + "/" + total);

        if (passed != total) {
            System.exit(1);
        }
    }

    private static void segmentaPerecederosPorSubcategoriaYVencimiento() {
        Categoria categoriaAlimentos = new Categoria("Alimentos", false);
        Subcategoria lacteos = subcategoriaPerecedera(categoriaAlimentos);
        Subcategoria verduras = subcategoriaPerecedera(categoriaAlimentos);

        LocalDate hoy = LocalDate.now();
        LocalDate manana = hoy.plusDays(1);

        List<Bien> bienes = List.of(
                bienPerecedero("Leche 1", lacteos, 2, hoy),
                bienPerecedero("Leche 2", lacteos, 3, hoy),
                bienPerecedero("Yogur", lacteos, 1, manana),
                bienPerecedero("Tomate", verduras, 4, hoy)
        );

        List<Donacion> donaciones = new CargaDonacion("Carga mixta", bienes).segmentar();

        assertEquals(3, donaciones.size(), "deberia generar una donacion por cada grupo de subcategoria + criterio interno");
        assertDonationExists(donaciones, lacteos, true, hoy, null, 5, 2);
        assertDonationExists(donaciones, lacteos, true, manana, null, 1, 1);
        assertDonationExists(donaciones, verduras, true, hoy, null, 4, 1);
    }

    private static void segmentaNoPerecederosUsablesPorEstado() {
        Categoria categoriaRopa = new Categoria("Ropa", true);
        Subcategoria abrigo = new Subcategoria("Ropa", categoriaRopa, false);

        List<Bien> bienes = List.of(
                bienNoPerecedero("Campera usada", abrigo, 2, true),
                bienNoPerecedero("Bufanda usada", abrigo, 1, true),
                bienNoPerecedero("Campera nueva", abrigo, 4, false)
        );

        List<Donacion> donaciones = new CargaDonacion("Ropa", bienes).segmentar();

        assertEquals(2, donaciones.size(), "deberia separar usados de nuevos");
        assertDonationExists(donaciones, abrigo, false, null, true, 3, 2);
        assertDonationExists(donaciones, abrigo, false, null, false, 4, 1);
    }

    private static void segmentaNoPerecederosNoUsablesEnUnaSolaDonacion() {
        Categoria categoriaMuebles = new Categoria("Muebles", false);
        Subcategoria madera = new Subcategoria("Madera", categoriaMuebles, false);

        List<Bien> bienes = List.of(
                bienNoPerecedero("Mesa rota", madera, 1, false),
                bienNoPerecedero("Silla rota", madera, 2, true)
        );

        List<Donacion> donaciones = new CargaDonacion("Muebles", bienes).segmentar();

        assertEquals(1, donaciones.size(), "los no usables deberian quedar juntos");
        Donacion donacion = donaciones.get(0);
        assertEquals(3, donacion.getCantidad(), "deberia sumar las cantidades");
        assertFalse(donacion.requiereEstadoDeUso(), "una donacion no usable no deberia requerir estado de uso");
    }

    private static void donacionExponeMetadatosConsistentes() {
        Categoria categoriaRopa = new Categoria("Ropa", true);
        Subcategoria abrigo = new Subcategoria("Abrigo", categoriaRopa, false);
        Donacion donacion = new Donacion(List.of(
                bienNoPerecedero("Campera", abrigo, 2, true),
                bienNoPerecedero("Pantalon", abrigo, 1, true)
        ));

        assertFalse(donacion.esPerecedera(), "no deberia ser perecedera");
        assertTrue(donacion.requiereEstadoDeUso(), "deberia requerir estado de uso");
        assertTrue(donacion.tieneBienesUsados(), "deberia reflejar el estado del grupo");
        assertEquals(3, donacion.getCantidad(), "deberia sumar cantidades");
        assertSame(abrigo, donacion.getSubcategoria(), "deberia conservar la subcategoria");
    }

    private static void necesidadExtraordinariaSeSatisfaceConCantidadSuficiente() {
        Categoria categoria = new Categoria("Cat", false);
        Subcategoria subcategoria = new Subcategoria("Sub", categoria, false);

        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(subcategoria, "desc", 5, null);
        necesidad.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 2), null, LocalDate.now().minusDays(40)));
        necesidad.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 3), null, LocalDate.now()));
        assertTrue(necesidad.estaSatisfecha(), "deberia satisfacerse con cantidad igual a la requerida");

        NecesidadExtraordinaria necesidad2 = new NecesidadExtraordinaria(subcategoria, "desc", 6, null);
        necesidad2.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 2), null, LocalDate.now()));
        necesidad2.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 3), null, LocalDate.now()));
        assertFalse(necesidad2.estaSatisfecha(), "no deberia satisfacerse si falta cantidad");
    }

    private static void recurrenteCuentaSoloLoDentroDelPeriodo() {
        Categoria categoria = new Categoria("Cat", false);
        Subcategoria subcategoria = new Subcategoria("Sub", categoria, false);

        NecesidadRecurrente necesidad = new NecesidadRecurrente(subcategoria, "desc", 7, LocalDate.of(2026, 4, 1), 3, null);
        necesidad.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 2), null, LocalDate.of(2026, 4, 1)));
        necesidad.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 1), null, LocalDate.of(2026, 4, 8)));
        necesidad.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 5), null, LocalDate.of(2026, 4, 9)));
        necesidad.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 10), null, LocalDate.of(2026, 3, 31)));
        assertTrue(necesidad.estaSatisfecha(), "deberia contar fechas de inicio y fin inclusive");

        NecesidadRecurrente necesidad2 = new NecesidadRecurrente(subcategoria, "desc", 7, LocalDate.of(2026, 4, 1), 4, null);
        necesidad2.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 2), null, LocalDate.of(2026, 4, 1)));
        necesidad2.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(subcategoria, 1), null, LocalDate.of(2026, 4, 8)));
        assertFalse(necesidad2.estaSatisfecha(), "no deberia contar asignaciones fuera del periodo");
    }

    private static void necesidadRechazaAsignacionSiYaEstaSatisfecha() {
        Categoria categoriaRopa = new Categoria("Ropa", true);
        Subcategoria abrigo = new Subcategoria("Abrigo", categoriaRopa, false);
        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(abrigo, "Abrigo", 2, null);
        necesidad.registrarAsignacionParcial(new AsignacionDonacion(donacionAgrupada(abrigo, 2), null, LocalDate.now()));

        Error error = expectThrows(Error.class, () -> necesidad.cumpleRequisitos(
                new Donacion(List.of(bienNoPerecedero("Bufanda", abrigo, 1, false)))
        ));
        assertContains(error.getMessage(), "ya está satisfecha", "deberia rechazar asignaciones de mas");
    }

    private static void necesidadRechazaOtraSubcategoria() {
        Categoria categoriaRopa = new Categoria("Ropa", true);
        Subcategoria abrigo = new Subcategoria("Abrigo", categoriaRopa, false);
        Subcategoria calzado = new Subcategoria("Calzado", categoriaRopa, false);
        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(abrigo, "Abrigo", 1, null);
        Donacion donacion = new Donacion(List.of(bienNoPerecedero("Zapatillas", calzado, 1, false)));

        Error error = expectThrows(Error.class, () -> necesidad.cumpleRequisitos(donacion));
        assertContains(error.getMessage(), "subcategoria requerida", "deberia explicar el rechazo");
    }

    private static BienPerecedero bienPerecedero(String descripcion, Subcategoria subcategoria, int cantidad, LocalDate fechaVencimiento) {
        return new BienPerecedero(descripcion, "foto", subcategoria, cantidad, new UnidadDeBien("unidad"), fechaVencimiento);
    }

    private static BienUsable bienNoPerecedero(String descripcion, Subcategoria subcategoria, int cantidad, boolean usado) {
        return new BienUsable(descripcion, "foto", subcategoria, cantidad, new UnidadDeBien("unidad"), usado);
    }

    private static Donacion donacionAgrupada(Subcategoria subcategoria, int cantidad) {
        return new Donacion(List.of(bienNoPerecedero("Bien", subcategoria, cantidad, false)));
    }

    private static Subcategoria subcategoriaPerecedera(Categoria categoria) {
        return new Subcategoria("Sub", categoria, true);
    }

    private static void assertDonationExists(List<Donacion> donaciones, Subcategoria subcategoria, boolean perecedera, LocalDate fechaVencimiento, Boolean usado, int cantidadTotal, int cantidadDeBienes) {
        boolean encontrada = donaciones.stream().anyMatch(donacion ->
                donacion.getSubcategoria() == subcategoria
                        && donacion.esPerecedera() == perecedera
                        && (fechaVencimiento == null || fechaVencimiento.equals(donacion.fechaDeVencimiento()))
                        && (usado == null || usado.equals(donacion.tieneBienesUsados()))
                        && donacion.getCantidad() == cantidadTotal
                        && donacion.getBienes().size() == cantidadDeBienes
        );
        assertTrue(encontrada, "no se encontro la donacion esperada");
    }

    private static void run(String name, Runnable test) {
        total++;
        try {
            test.run();
            passed++;
            System.out.println("[OK] " + name);
        } catch (Throwable error) {
            System.out.println("[FAIL] " + name);
            error.printStackTrace(System.out);
        }
    }

    private static void setField(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("no se pudo setear el campo " + fieldName, e);
        }
    }

    private static boolean getBooleanField(Object target, String fieldName) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.getBoolean(target);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("no se pudo leer el campo " + fieldName, e);
        }
    }

    private static <T extends Throwable> T expectThrows(Class<T> expectedType, Runnable action) {
        try {
            action.run();
        } catch (Throwable error) {
            if (expectedType.isInstance(error)) return expectedType.cast(error);
            throw new AssertionError("se esperaba " + expectedType.getSimpleName() + " pero se recibio " + error.getClass().getSimpleName(), error);
        }
        throw new AssertionError("se esperaba una excepcion de tipo " + expectedType.getSimpleName());
    }

    private static void assertContains(String actual, String expectedSubstring, String message) {
        if (actual == null || !actual.contains(expectedSubstring))
            throw new AssertionError(message + ". Valor actual: " + actual);
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!expected.equals(actual))
            throw new AssertionError(message + ". Esperado: " + expected + ", actual: " + actual);
    }

    private static void assertSame(Object expected, Object actual, String message) {
        if (expected != actual) throw new AssertionError(message + ". No son la misma referencia");
    }
}
