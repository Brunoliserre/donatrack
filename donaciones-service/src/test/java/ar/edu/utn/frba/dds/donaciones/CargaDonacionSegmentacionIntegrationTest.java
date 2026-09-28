package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.repositories.CargaDonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Un Bien queda ligado a DOS agregados via FKs unidireccionales distintas
 * (carga_donacion_id y donacion_id), que se completan en momentos distintos:
 * la primera al persistir la carga original, la segunda recien despues de
 * segmentar. Este test confirma que ambas quedan bien seteadas en MySQL real.
 */
@SpringBootTest
@Transactional
@DisplayName("Doble FK de Bien (carga_donacion_id y donacion_id) contra MySQL real")
class CargaDonacionSegmentacionIntegrationTest {

    @Autowired
    private CargaDonacionRepository cargaDonacionRepository;

    @Autowired
    private DonacionRepository donacionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("tras segmentar, cada Bien queda visible tanto desde su CargaDonacion original como desde su Donacion resultante")
    void bienQuedaLigadoACargaYADonacionALaVez() {
        Categoria vestimenta = new Categoria("Vestimenta", true);
        Subcategoria camperas = new Subcategoria("Camperas", vestimenta, false);
        BienUsable campera = new BienUsable("Campera", null, camperas, 1, new UnidadMedida("unidad"), false);

        CargaDonacion carga = new CargaDonacion("carga original", List.of(campera));
        CargaDonacion cargaGuardada = cargaDonacionRepository.guardar(carga);

        List<Donacion> donaciones = carga.segmentarDonaciones();
        assertEquals(1, donaciones.size(), "un solo bien usable no vencido deberia dar una sola donacion");
        Donacion donacionGuardada = donacionRepository.guardar(donaciones.get(0));

        entityManager.flush();
        entityManager.clear();

        CargaDonacion cargaReleida = cargaDonacionRepository.buscarPorId(cargaGuardada.getId()).orElseThrow();
        Donacion donacionReleida = donacionRepository.buscarPorId(donacionGuardada.getId()).orElseThrow();

        assertEquals(1, cargaReleida.getBienes().size(), "carga_donacion_id deberia seguir apuntando al bien");
        assertEquals(1, donacionReleida.getBienes().size(), "donacion_id deberia apuntar al mismo bien tras segmentar");

        Bien bienDesdeCarga = cargaReleida.getBienes().get(0);
        Bien bienDesdeDonacion = donacionReleida.getBienes().get(0);
        assertEquals(bienDesdeCarga.getId(), bienDesdeDonacion.getId(),
                "es el mismo Bien fisico, visible por las dos FKs independientes");
    }
}
