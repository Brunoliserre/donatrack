package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienPerecedero;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadRecurrente;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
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
        Categoria categoriaAlimentos = new Categoria("alimentos", false);
        Subcategoria lacteos = subcategoriaPerecedera(categoriaAlimentos);
        Subcategoria verduras = subcategoriaPerecedera(categoriaAlimentos);

        LocalDate hoy = LocalDate.now();
        LocalDate manana = hoy.plusDays(1);

        List<BienPerecedero> bienes = List.of(
            bienPerecedero("Leche 1", lacteos, 2, hoy),
            bienPerecedero("Leche 2", lacteos, 3, hoy),
            bienPerecedero("Yogur", lacteos, 1, manana),
            bienPerecedero("Tomate", verduras, 4, hoy)
        );

        CargaDonacion carga = new CargaDonacion("carga de prueba", new ArrayList<Bien>(bienes));
        List<Donacion> donaciones = carga.segmentarDonaciones();

        assertEquals(3, donaciones.size(), "deberia generar una donacion por cada grupo de subcategoria + criterio interno");
        assertDonationExists(donaciones, lacteos, true, hoy, null, 5, 2);
        assertDonationExists(donaciones, lacteos, true, manana, null, 1, 1);
        assertDonationExists(donaciones, verduras, true, hoy, null, 4, 1);
    }

    private static void segmentaNoPerecederosUsablesPorEstado() {
        Categoria categoriaRopa = new Categoria("ropa", true);
        Subcategoria abrigo = new Subcategoria("abrigo", categoriaRopa, false);

        List<BienUsable> bienes = List.of(
            bienNoPerecedero("Campera usada", abrigo, 2, true),
            bienNoPerecedero("Bufanda usada", abrigo, 1, true),
            bienNoPerecedero("Campera nueva", abrigo, 4, false)
        );

        CargaDonacion carga = new CargaDonacion("carga de prueba", new ArrayList<Bien>(bienes));
        List<Donacion> donaciones = carga.segmentarDonaciones();

        assertEquals(2, donaciones.size(), "deberia separar usados de nuevos");
        assertDonationExists(donaciones, abrigo, false, null, true, 3, 2);
        assertDonationExists(donaciones, abrigo, false, null, false, 4, 1);
    }

    private static void segmentaNoPerecederosNoUsablesEnUnaSolaDonacion() {
        Categoria categoriaMuebles = new Categoria("muebles", false);
        Subcategoria madera = new Subcategoria("madera", categoriaMuebles, false);

        List<BienUsable> bienes = List.of(
            bienNoPerecedero("Mesa rota", madera, 1, false),
            bienNoPerecedero("Silla rota", madera, 2, true)
        );

        CargaDonacion carga = new CargaDonacion("carga de prueba", new ArrayList<Bien>(bienes));
        List<Donacion> donaciones = carga.segmentarDonaciones();

        assertEquals(1, donaciones.size(), "los no usables deberian quedar juntos");
        Donacion donacion = donaciones.getFirst();
        assertEquals(3, donacion.getCantidad(), "deberia sumar las cantidades");
        assertFalse(donacion.requiereEstadoDeUso(), "una donacion no usable no deberia requerir estado de uso");
    }

    private static void donacionExponeMetadatosConsistentes() {
        Categoria categoriaRopa = new Categoria("ropa", true);
        Subcategoria abrigo = new Subcategoria("abrigo", categoriaRopa, false);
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
        Categoria cat = new Categoria("cat", false);
        Subcategoria sub = new Subcategoria("sub", cat, false);

        NecesidadExtraordinaria satisfecha = new NecesidadExtraordinaria(sub, "desc", 5);
        satisfecha.asignarDonacion(donacionConSubcategoria(sub, 2), LocalDate.now().minusDays(40));
        satisfecha.asignarDonacion(donacionConSubcategoria(sub, 3), LocalDate.now());
        assertTrue(satisfecha.fueSatisfecha(), "deberia satisfacerse con cantidad igual a la requerida");

        NecesidadExtraordinaria noSatisfecha = new NecesidadExtraordinaria(sub, "desc", 6);
        noSatisfecha.asignarDonacion(donacionConSubcategoria(sub, 2), LocalDate.now().minusDays(40));
        noSatisfecha.asignarDonacion(donacionConSubcategoria(sub, 3), LocalDate.now());
        assertFalse(noSatisfecha.fueSatisfecha(), "no deberia satisfacerse si falta cantidad");
    }

    private static void recurrenteCuentaSoloLoDentroDelPeriodo() {
        Categoria cat = new Categoria("cat", false);
        Subcategoria sub = new Subcategoria("sub", cat, false);

        AsignacionDonacion a1 = new AsignacionDonacion(donacionConSubcategoria(sub, 2), null, 1.0, LocalDate.of(2026, 4, 1));
        AsignacionDonacion a2 = new AsignacionDonacion(donacionConSubcategoria(sub, 1), null, 1.0, LocalDate.of(2026, 4, 8));
        AsignacionDonacion a3 = new AsignacionDonacion(donacionConSubcategoria(sub, 5), null, 1.0, LocalDate.of(2026, 4, 9));
        AsignacionDonacion a4 = new AsignacionDonacion(donacionConSubcategoria(sub, 10), null, 1.0, LocalDate.of(2026, 3, 31));

        NecesidadRecurrente recurrente3 = new NecesidadRecurrente(sub, "recurrente", 3, 7, LocalDate.of(2026, 4, 1));
        setFieldInHierarchy(recurrente3, "asignaciones", new ArrayList<>(List.of(a1, a2, a3, a4)));
        assertTrue(recurrente3.fueSatisfecha(), "deberia contar fechas de inicio y fin inclusive");

        NecesidadRecurrente recurrente4 = new NecesidadRecurrente(sub, "recurrente", 4, 7, LocalDate.of(2026, 4, 1));
        setFieldInHierarchy(recurrente4, "asignaciones", new ArrayList<>(List.of(a1, a2, a3, a4)));
        assertFalse(recurrente4.fueSatisfecha(), "no deberia contar asignaciones fuera del periodo");
    }

    private static void necesidadAsignaDonacionValida() {
        Categoria categoriaRopa = new Categoria("ropa", true);
        Subcategoria abrigo = new Subcategoria("abrigo", categoriaRopa, false);
        NecesidadRecurrente necesidad = new NecesidadRecurrente(abrigo, "Abrigo para esta semana", 3, 5, LocalDate.now().minusDays(1));
        Donacion donacion = new Donacion(List.of(
            bienNoPerecedero("Campera", abrigo, 2, false),
            bienNoPerecedero("Buzo", abrigo, 1, false)
        ));

        necesidad.asignarDonacion(donacion, LocalDate.now());

        assertTrue(necesidad.fueSatisfecha(), "la necesidad deberia quedar satisfecha");
        assertTrue(donacion.estaAsignada(), "la donacion deberia quedar marcada como asignada");
    }

    private static void necesidadRechazaOtraSubcategoria() {
        Categoria categoriaRopa = new Categoria("ropa", true);
        Subcategoria abrigo = new Subcategoria("abrigo", categoriaRopa, false);
        Subcategoria calzado = new Subcategoria("calzado", categoriaRopa, false);
        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(abrigo, "Abrigo", 1);
        Donacion donacion = new Donacion(List.of(bienNoPerecedero("Zapatillas", calzado, 1, false)));

        Error error = expectThrows(Error.class, () -> necesidad.asignarDonacion(donacion, LocalDate.now()));
        assertContains(error.getMessage(), "subcategoria requerida", "deberia explicar el rechazo");
    }

    private static void necesidadRechazaAsignacionSiYaEstaSatisfecha() {
        Categoria categoriaRopa = new Categoria("ropa", true);
        Subcategoria abrigo = new Subcategoria("abrigo", categoriaRopa, false);
        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(abrigo, "Abrigo", 2);

        necesidad.asignarDonacion(new Donacion(List.of(bienNoPerecedero("Campera", abrigo, 2, false))), LocalDate.now());

        Error error = expectThrows(Error.class, () ->
            necesidad.asignarDonacion(new Donacion(List.of(bienNoPerecedero("Bufanda", abrigo, 1, false))), LocalDate.now())
        );

        assertContains(error.getMessage(), "ya esta satisfecha", "deberia rechazar asignaciones de mas");
    }

    private static BienPerecedero bienPerecedero(String descripcion, Subcategoria subcategoria, int cantidad, LocalDate fechaVencimiento) {
        return new BienPerecedero(descripcion, "foto", subcategoria, cantidad, new UnidadMedida("unidad"), fechaVencimiento);
    }

    private static BienUsable bienNoPerecedero(String descripcion, Subcategoria subcategoria, int cantidad, boolean usado) {
        return new BienUsable(descripcion, "foto", subcategoria, cantidad, new UnidadMedida("unidad"), usado);
    }

    private static Donacion donacionConSubcategoria(Subcategoria subcategoria, int cantidad) {
        return new Donacion(List.of(bienNoPerecedero("Bien", subcategoria, cantidad, false)));
    }

    private static Subcategoria subcategoriaPerecedera(Categoria categoria) {
        Subcategoria subcategoria = new Subcategoria("subcategoria", categoria, false);
        setField(subcategoria, "esPerecedera", true);
        return subcategoria;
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

    private static void setFieldInHierarchy(Object target, String fieldName, Object value) {
        Class<?> clazz = target.getClass();
        while (clazz != null) {
            try {
                Field field = clazz.getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            } catch (IllegalAccessException e) {
                throw new RuntimeException("no se pudo setear el campo " + fieldName, e);
            }
        }
        throw new RuntimeException("campo no encontrado en jerarquia: " + fieldName);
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
