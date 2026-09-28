package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Representante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * EntidadBeneficiaria tiene dos @OneToMany en cascada (representantes, necesidades)
 * que le pertenecen exclusivamente (a diferencia de Bien/Subcategoria, que son
 * compartidos). Este test confirma que guardar la entidad persiste ambas listas
 * completas en una sola operacion, y que se recuperan enteras al releer.
 */
@SpringBootTest
@Transactional
@DisplayName("Cascada de EntidadBeneficiaria (representantes + necesidades) contra MySQL real")
class EntidadBeneficiariaIntegrationTest {

    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("guardar una entidad con representantes y necesidades persiste todo en cascada")
    void guardaRepresentantesYNecesidadesEnCascada() {
        Categoria mobiliario = new Categoria("Mobiliario", true);
        Subcategoria sillas = new Subcategoria("Sillas", mobiliario, false);

        EntidadBeneficiaria entidad = new EntidadBeneficiaria("Escuela Rural N10", "Ruta 5 km 30");
        entidad.agregarRepresentante(new Representante("Directora Garcia"));
        entidad.registrarNecesidad(new NecesidadExtraordinaria(sillas, "30 sillas por inundacion", 30));

        EntidadBeneficiaria guardada = entidadRepository.guardar(entidad);

        entityManager.flush();
        entityManager.clear();

        EntidadBeneficiaria releida = entidadRepository.buscarPorId(guardada.getId()).orElseThrow();

        assertEquals(1, releida.getRepresentantes().size());
        assertEquals("Directora Garcia", releida.getRepresentantes().get(0).getNombre());

        assertEquals(1, releida.getNecesidades().size());
        assertEquals(30, releida.getNecesidades().get(0).getCantidadRequerida());
    }
}
