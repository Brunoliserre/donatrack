import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienNoPerecedero;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienPerecedero;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadDeBien;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Asignacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Extraordinaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Recurrente;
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
        run("necesidad asigna donacion valida y la marca asignada", DominioTest::necesidadAsignaDonacionValida);
        run("necesidad rechaza donacion de otra subcategoria", DominioTest::necesidadRechazaOtraSubcategoria);
        run("necesidad rechaza nuevas asignaciones si ya esta satisfecha", DominioTest::necesidadRechazaAsignacionSiYaEstaSatisfecha);

        System.out.println();
        System.out.println("Tests aprobados: " + passed + "/" + total);

        if (passed != total) {
            System.exit(1);
        }
    }

    private static void segmentaPerecederosPorSubcategoriaYVencimiento() {
        Categoria categoriaAlimentos = new Categoria(false);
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
        Categoria categoriaRopa = new Categoria(true);
        Subcategoria abrigo = new Subcategoria(categoriaRopa);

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
        Categoria categoriaMuebles = new Categoria(false);
        Subcategoria madera = new Subcategoria(categoriaMuebles);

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
        Categoria categoriaRopa = new Categoria(true);
        Subcategoria abrigo = new Subcategoria(categoriaRopa);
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
        Extraordinaria extraordinaria = new Extraordinaria();
        List<Asignacion> asignaciones = List.of(
            new Asignacion(donacionNoPerecederaAgrupada(2), LocalDate.now().minusDays(40)),
            new Asignacion(donacionNoPerecederaAgrupada(3), LocalDate.now())
        );

        assertTrue(extraordinaria.estaSatisfecha(5, asignaciones), "deberia satisfacerse con cantidad igual a la requerida");
        assertFalse(extraordinaria.estaSatisfecha(6, asignaciones), "no deberia satisfacerse si falta cantidad");
    }

    private static void recurrenteCuentaSoloLoDentroDelPeriodo() {
        Recurrente recurrente = recurrente(LocalDate.of(2026, 4, 1), 7);
        List<Asignacion> asignaciones = List.of(
            new Asignacion(donacionNoPerecederaAgrupada(2), LocalDate.of(2026, 4, 1)),
            new Asignacion(donacionNoPerecederaAgrupada(1), LocalDate.of(2026, 4, 8)),
            new Asignacion(donacionNoPerecederaAgrupada(5), LocalDate.of(2026, 4, 9)),
            new Asignacion(donacionNoPerecederaAgrupada(10), LocalDate.of(2026, 3, 31))
        );

        assertTrue(recurrente.estaSatisfecha(3, asignaciones), "deberia contar fechas de inicio y fin inclusive");
        assertFalse(recurrente.estaSatisfecha(4, asignaciones), "no deberia contar asignaciones fuera del periodo");
    }

    private static void necesidadAsignaDonacionValida() {
        Categoria categoriaRopa = new Categoria(true);
        Subcategoria abrigo = new Subcategoria(categoriaRopa);
        Recurrente tipo = recurrente(LocalDate.now().minusDays(1), 5);
        Necesidad necesidad = new Necesidad(abrigo, "Abrigo para esta semana", tipo, 3);
        Donacion donacion = new Donacion(List.of(
            bienNoPerecedero("Campera", abrigo, 2, false),
            bienNoPerecedero("Buzo", abrigo, 1, false)
        ));

        necesidad.asignarDonacion(donacion);

        assertTrue(necesidad.estaSatisfecha(), "la necesidad deberia quedar satisfecha");
        assertTrue(getBooleanField(donacion, "estaAsignada"), "la donacion deberia quedar marcada como asignada");
    }

    private static void necesidadRechazaOtraSubcategoria() {
        Categoria categoriaRopa = new Categoria(true);
        Subcategoria abrigo = new Subcategoria(categoriaRopa);
        Subcategoria calzado = new Subcategoria(categoriaRopa);
        Necesidad necesidad = new Necesidad(abrigo, "Abrigo", new Extraordinaria(), 1);
        Donacion donacion = new Donacion(List.of(bienNoPerecedero("Zapatillas", calzado, 1, false)));

        Error error = expectThrows(Error.class, () -> necesidad.asignarDonacion(donacion));
        assertContains(error.getMessage(), "subcategoria requerida", "deberia explicar el rechazo");
    }

    private static void necesidadRechazaAsignacionSiYaEstaSatisfecha() {
        Categoria categoriaRopa = new Categoria(true);
        Subcategoria abrigo = new Subcategoria(categoriaRopa);
        Necesidad necesidad = new Necesidad(abrigo, "Abrigo", new Extraordinaria(), 2);

        necesidad.asignarDonacion(new Donacion(List.of(bienNoPerecedero("Campera", abrigo, 2, false))));

        Error error = expectThrows(Error.class, () ->
            necesidad.asignarDonacion(new Donacion(List.of(bienNoPerecedero("Bufanda", abrigo, 1, false))))
        );

        assertContains(error.getMessage(), "ya esta satisfecha", "deberia rechazar asignaciones de mas");
    }

    private static BienPerecedero bienPerecedero(String descripcion, Subcategoria subcategoria, int cantidad, LocalDate fechaVencimiento) {
        return new BienPerecedero(descripcion, "foto", subcategoria, cantidad, new UnidadDeBien("unidad"), fechaVencimiento);
    }

    private static BienNoPerecedero bienNoPerecedero(String descripcion, Subcategoria subcategoria, int cantidad, boolean usado) {
        return new BienNoPerecedero(descripcion, "foto", subcategoria, cantidad, new UnidadDeBien("unidad"), usado);
    }

    private static Donacion donacionNoPerecederaAgrupada(int cantidad) {
        Categoria categoria = new Categoria(false);
        Subcategoria subcategoria = new Subcategoria(categoria);
        return new Donacion(List.of(bienNoPerecedero("Bien", subcategoria, cantidad, false)));
    }

    private static Subcategoria subcategoriaPerecedera(Categoria categoria) {
        Subcategoria subcategoria = new Subcategoria(categoria);
        setField(subcategoria, "esPerecedera", true);
        return subcategoria;
    }

    private static Recurrente recurrente(LocalDate fechaInicio, int duracionDias) {
        Recurrente recurrente = new Recurrente();
        recurrente.actualizarPeriodo(fechaInicio);
        setField(recurrente, "duracionDiasPeriodo", duracionDias);
        return recurrente;
    }

    private static void assertDonationExists(
        List<Donacion> donaciones,
        Subcategoria subcategoria,
        boolean perecedera,
        LocalDate fechaVencimiento,
        Boolean usado,
        int cantidadTotal,
        int cantidadDeBienes
    ) {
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
            if (expectedType.isInstance(error)) {
                return expectedType.cast(error);
            }
            throw new AssertionError("se esperaba " + expectedType.getSimpleName() + " pero se recibio " + error.getClass().getSimpleName(), error);
        }
        throw new AssertionError("se esperaba una excepcion de tipo " + expectedType.getSimpleName());
    }

    private static void assertContains(String actual, String expectedSubstring, String message) {
        if (actual == null || !actual.contains(expectedSubstring)) {
            throw new AssertionError(message + ". Valor actual: " + actual);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ". Esperado: " + expected + ", actual: " + actual);
        }
    }

    private static void assertSame(Object expected, Object actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ". No son la misma referencia");
        }
    }
}
