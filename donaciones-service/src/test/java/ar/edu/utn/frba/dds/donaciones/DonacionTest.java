package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienPerecedero;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.*;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDonante;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class DonacionTest {

    private Subcategoria subcategoriaRopa;
    private Subcategoria subcategoriaAlimentos;

    @BeforeEach
    void setUp() {
        Categoria vestimenta = new Categoria("Vestimenta", true);
        subcategoriaRopa = new Subcategoria("Ropa", vestimenta, false);

        Categoria comida = new Categoria("Comida", false);
        subcategoriaAlimentos = new Subcategoria("Alimentos", comida, true);
    }

    // --- Constructor y estado inicial ---

    @Test
    @DisplayName("una donacion nueva arranca en EN_DEPOSITO, sin fecha de asignacion y sin asignar")
    void donacionNuevaComienzaEnDeposito() {
        Donacion d = new Donacion(List.of(
            new BienUsable("Campera", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false)
        ));
        assertEquals(EstadosDonacion.EN_DEPOSITO, d.getEstado().getTipo());
        assertNull(d.getFechaDeAsignacion());
        assertFalse(d.estaAsignada());
    }

    @Test
    @DisplayName("una donacion con bienes perecederos se marca como perecedera")
    void donacionConBienesPerecederosEsPerecedera() {
        Donacion d = new Donacion(List.of(
            new BienPerecedero("Arroz", "foto", subcategoriaAlimentos, 5, new UnidadMedida("kg"), LocalDate.now().plusDays(30))
        ));
        assertTrue(d.esPerecedera());
    }

    @Test
    @DisplayName("una donacion con bienes no perecederos no se marca como perecedera")
    void donacionConBienesNoPerecederosNoEsPerecedera() {
        Donacion d = new Donacion(List.of(
            new BienUsable("Campera", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false)
        ));
        assertFalse(d.esPerecedera());
    }

    // --- Asignacion ---

    @Test
    @DisplayName("asignar una donacion le fija la fecha de asignacion y la marca como asignada")
    void asignarDonacionCambiaFechaYEstado() {
        Donacion d = new Donacion(List.of(
            new BienUsable("Campera", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false)
        ));
        LocalDate fecha = LocalDate.of(2026, 7, 1);
        d.asignar(fecha);

        assertTrue(d.estaAsignada());
        assertEquals(fecha, d.getFechaDeAsignacion());
    }

    // --- Metadatos del primer bien ---

    @Test
    @DisplayName("la subcategoria de la donacion es la del primer bien del grupo")
    void subcategoriaEsDelPrimerBien() {
        Donacion d = new Donacion(List.of(
            new BienUsable("Campera", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false),
            new BienUsable("Pantalon", "foto", subcategoriaRopa, 1, new UnidadMedida("unidad"), true)
        ));
        assertSame(subcategoriaRopa, d.getSubcategoria());
    }

    @Test
    @DisplayName("la cantidad total es la suma de las cantidades de todos los bienes")
    void cantidadEsSumaDeTodosLosBienes() {
        Donacion d = new Donacion(List.of(
            new BienUsable("Campera", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false),
            new BienUsable("Pantalon", "foto", subcategoriaRopa, 3, new UnidadMedida("unidad"), true)
        ));
        assertEquals(5, d.getCantidad());
    }

    @Test
    @DisplayName("tieneBienesUsados refleja el estado de uso del primer bien")
    void tieneBienesUsadosReflejaPrimerBien() {
        Donacion d = new Donacion(List.of(
            new BienUsable("Pantalon usado", "foto", subcategoriaRopa, 1, new UnidadMedida("unidad"), true),
            new BienUsable("Campera nueva", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false)
        ));
        assertTrue(d.tieneBienesUsados());

        Donacion d2 = new Donacion(List.of(
            new BienUsable("Campera nueva", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false)
        ));
        assertFalse(d2.tieneBienesUsados());
    }

    @Test
    @DisplayName("una donacion de una categoria usable requiere estado de uso")
    void requiereEstadoDeUsoParaCategoriaUsable() {
        Donacion d = new Donacion(List.of(
            new BienUsable("Campera", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false)
        ));
        assertTrue(d.requiereEstadoDeUso());
    }

    // --- Donante ---

    @Test
    @DisplayName("una donacion puede asociarse a un donante")
    void donacionPuedeTenerDonante() {
        Donacion d = new Donacion(List.of(
            new BienUsable("Campera", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false)
        ));
        Donante donante = new Donante("Juan", 12345678L, TipoDocumento.DNI, TipoDonante.HUMANO);
        d.setDonante(donante);
        assertSame(donante, d.getDonante());
    }

    // --- CargaDonacion segmenta correctamente ---

    @Test
    @DisplayName("una carga con bienes de distintas subcategorias se segmenta en una donacion por subcategoria")
    void cargaDonacionSegmentaPorSubcategoria() {
        Categoria cat = new Categoria("Vestimenta", true);
        Subcategoria ropa = new Subcategoria("Ropa", cat, false);
        Subcategoria calzado = new Subcategoria("Calzado", cat, false);

        CargaDonacion carga = new CargaDonacion("test", List.of(
            new BienUsable("Campera", "foto", ropa, 2, new UnidadMedida("unidad"), false),
            new BienUsable("Zapatillas", "foto", calzado, 1, new UnidadMedida("unidad"), false)
        ));

        List<Donacion> donaciones = carga.segmentarDonaciones();
        assertEquals(2, donaciones.size());
    }

    @Test
    @DisplayName("una carga con perecederos de distinta fecha de vencimiento se segmenta en una donacion por fecha")
    void cargaDonacionSegmentaPerecederosPorVencimiento() {
        Categoria cat = new Categoria("Comida", false);
        Subcategoria alimento = new Subcategoria("Alimentos", cat, true);

        CargaDonacion carga = new CargaDonacion("test", List.of(
            new BienPerecedero("Arroz", "foto", alimento, 5, new UnidadMedida("kg"), LocalDate.of(2026, 8, 1)),
            new BienPerecedero("Arroz2", "foto", alimento, 3, new UnidadMedida("kg"), LocalDate.of(2026, 12, 1))
        ));

        List<Donacion> donaciones = carga.segmentarDonaciones();
        assertEquals(2, donaciones.size());
    }

    @Test
    @DisplayName("una carga con bienes usables se segmenta separando usados de nuevos")
    void cargaDonacionSegmentaUsablesPorEstadoDeUso() {
        Categoria cat = new Categoria("Vestimenta", true);
        Subcategoria ropa = new Subcategoria("Ropa", cat, false);

        CargaDonacion carga = new CargaDonacion("test", List.of(
            new BienUsable("Campera nueva", "foto", ropa, 2, new UnidadMedida("unidad"), false),
            new BienUsable("Campera usada", "foto", ropa, 1, new UnidadMedida("unidad"), true)
        ));

        List<Donacion> donaciones = carga.segmentarDonaciones();
        assertEquals(2, donaciones.size());
    }

    // --- Donante.donar() ---

    @Test
    @DisplayName("Donante.donar() crea las donaciones y les asigna el donante correspondiente")
    void donanteDonarCreaDonaciones() {
        Donante donante = new Donante("Juan", 12345678L, TipoDocumento.DNI, TipoDonante.HUMANO);
        List<Donacion> donaciones = donante.donar(List.of(
            new BienUsable("Campera", "foto", subcategoriaRopa, 3, new UnidadMedida("unidad"), false)
        ));

        assertFalse(donaciones.isEmpty());
        donaciones.forEach(d -> assertSame(donante, d.getDonante()));
    }
}
