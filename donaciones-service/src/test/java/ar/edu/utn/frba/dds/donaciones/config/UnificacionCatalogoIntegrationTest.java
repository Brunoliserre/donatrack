package ar.edu.utn.frba.dds.donaciones.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.NombreCatalogo;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.services.NecesidadService;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** Las copias viejas de una subcategoría se fusionan en la más antigua, y las altas nuevas ya no duplican. */
@SpringBootTest
@Transactional
@DisplayName("Unificación del catálogo contra MySQL real")
class UnificacionCatalogoIntegrationTest {

    @Autowired EntityManager em;
    @Autowired UnificacionCatalogo unificacion;
    @Autowired NecesidadService necesidades;

    private final String sufijo = UUID.randomUUID().toString().substring(0, 8);

    private Necesidad necesidadCon(EntidadBeneficiaria entidad, String subcategoria, String categoria) {
        // Como antes del catálogo: cada necesidad trae y persiste su propia subcategoría y categoría.
        Necesidad n = new NecesidadExtraordinaria(new Subcategoria(subcategoria, new Categoria(categoria, true), false),
                "Prueba", 3);
        entidad.registrarNecesidad(n);
        em.persist(n);
        return n;
    }

    private List<Subcategoria> subcategoriasLlamadas(String nombre) {
        return em.createQuery("from Subcategoria", Subcategoria.class).getResultList().stream()
                .filter(s -> NombreCatalogo.mismo(s.getNombre(), nombre)).toList();
    }

    @Test
    @DisplayName("tres copias escritas distinto quedan en una, con todas las necesidades apuntando a ella")
    void fusionaLasCopias() {
        EntidadBeneficiaria entidad = new EntidadBeneficiaria("Comedor " + sufijo, "Calle 1");
        em.persist(entidad);
        Necesidad primera = necesidadCon(entidad, "Abrigo " + sufijo, "Ropa " + sufijo);
        Necesidad segunda = necesidadCon(entidad, "  abrigo " + sufijo + " ", "ropa " + sufijo);
        Necesidad tercera = necesidadCon(entidad, "ABRIGÓ " + sufijo, "Ropa " + sufijo);
        em.flush();
        Long canonica = primera.getSubcategoria().getId();

        unificacion.unificar();
        em.clear();

        assertEquals(1, subcategoriasLlamadas("Abrigo " + sufijo).size());
        for (Necesidad n : List.of(primera, segunda, tercera)) {
            assertEquals(canonica, em.find(Necesidad.class, n.getId()).getSubcategoria().getId());
        }
        long categorias = em.createQuery("from Categoria", Categoria.class).getResultList().stream()
                .filter(c -> NombreCatalogo.mismo(c.getNombre(), "Ropa " + sufijo)).count();
        assertEquals(1, categorias);
    }

    @Test
    @DisplayName("registrar una necesidad con una subcategoría que ya existe no crea otra fila")
    void lasAltasNuevasReutilizan() {
        EntidadBeneficiaria entidad = new EntidadBeneficiaria("Comedor " + sufijo, "Calle 1");
        em.persist(entidad);
        necesidadCon(entidad, "Frazadas " + sufijo, "Abrigo " + sufijo);
        em.flush();

        // Misma subcategoría y categoría escritas distinto (otra categoría se rechaza: ver CatalogoServiceTest).
        necesidades.registrar(entidad.getId(), new NecesidadExtraordinaria(
                new Subcategoria(" FRAZADAS " + sufijo, new Categoria(" abrigo " + sufijo, false), false), "Más frazadas", 5));
        em.flush();

        assertEquals(1, subcategoriasLlamadas("Frazadas " + sufijo).size());
    }
}
