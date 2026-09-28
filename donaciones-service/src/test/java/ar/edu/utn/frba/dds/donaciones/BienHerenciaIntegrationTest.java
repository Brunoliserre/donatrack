package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienPerecedero;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.repositories.CargaDonacionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba que la herencia SINGLE_TABLE de Bien/BienPerecedero/BienUsable funcione
 * de verdad contra MySQL: que la tabla "bienes" quede aplanada con el discriminador
 * "tipo_bien", y que al releer se reconstruya el subtipo correcto (no un Bien generico).
 */
@SpringBootTest
@Transactional
@DisplayName("Herencia SINGLE_TABLE de Bien contra MySQL real")
class BienHerenciaIntegrationTest {

    @Autowired
    private CargaDonacionRepository cargaDonacionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("un BienPerecedero se guarda y se relee como BienPerecedero, con su fecha de vencimiento")
    void bienPerecederoMantieneSuSubtipoYSusDatos() {
        Categoria alimentos = new Categoria("Alimentos", false);
        Subcategoria fideos = new Subcategoria("Fideos", alimentos, true);
        LocalDate vencimiento = LocalDate.now().plusMonths(6);

        BienPerecedero fideosDonados = new BienPerecedero("Fideos secos", null, fideos, 10,
                new UnidadMedida("kg"), vencimiento);

        CargaDonacion carga = new CargaDonacion("donacion de fideos", List.of(fideosDonados));
        CargaDonacion guardada = cargaDonacionRepository.guardar(carga);

        entityManager.flush();
        entityManager.clear();

        CargaDonacion releida = cargaDonacionRepository.buscarPorId(guardada.getId()).orElseThrow();
        Bien bienReleido = releida.getBienes().get(0);

        assertInstanceOf(BienPerecedero.class, bienReleido, "deberia reconstruirse como BienPerecedero, no como Bien generico");
        assertTrue(bienReleido.esPerecedero());
        assertEquals(vencimiento, bienReleido.getFechaDeVencimiento());
    }

    @Test
    @DisplayName("un BienUsable se guarda y se relee como BienUsable, con su estado de uso")
    void bienUsableMantieneSuSubtipoYSuEstadoDeUso() {
        Categoria vestimenta = new Categoria("Vestimenta", true);
        Subcategoria camperas = new Subcategoria("Camperas", vestimenta, false);

        BienUsable campera = new BienUsable("Campera de abrigo", null, camperas, 1,
                new UnidadMedida("unidad"), true);

        CargaDonacion carga = new CargaDonacion("donacion de ropa", List.of(campera));
        CargaDonacion guardada = cargaDonacionRepository.guardar(carga);

        entityManager.flush();
        entityManager.clear();

        CargaDonacion releida = cargaDonacionRepository.buscarPorId(guardada.getId()).orElseThrow();
        Bien bienReleido = releida.getBienes().get(0);

        assertInstanceOf(BienUsable.class, bienReleido, "deberia reconstruirse como BienUsable, no como Bien generico");
        assertFalse(bienReleido.esPerecedero());
        assertTrue(bienReleido.esUsable());
        assertTrue(bienReleido.estaUsado());
    }
}
