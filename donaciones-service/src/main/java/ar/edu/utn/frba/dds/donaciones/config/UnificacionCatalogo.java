package ar.edu.utn.frba.dds.donaciones.config;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.NombreCatalogo;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import jakarta.persistence.EntityManager;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Antes cada donación y cada necesidad creaba su propia fila de subcategoría (y de categoría). Al arrancar se deja una
 * sola por nombre (la más antigua), se reapuntan bienes, necesidades y subcategorías a ella y se borran las copias.
 * Si no hay duplicados no hace nada, así que se puede ejecutar en cada arranque.
 */
@Component
@Order(0)
public class UnificacionCatalogo implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(UnificacionCatalogo.class);

    private final EntityManager em;
    private final TransactionTemplate transaccion;

    public UnificacionCatalogo(EntityManager em, TransactionTemplate transaccion) {
        this.em = em;
        this.transaccion = transaccion;
    }

    @Override
    public void run(ApplicationArguments args) {
        transaccion.executeWithoutResult(estado -> unificar());
    }

    void unificar() {
        int subcategorias = unificar(em.createQuery("from Subcategoria", Subcategoria.class).getResultList(),
                Subcategoria::getNombre, Subcategoria::getId, (canonica, copias) -> {
                    em.createQuery("update Bien b set b.subcategoria = :c where b.subcategoria in :copias")
                            .setParameter("c", canonica).setParameter("copias", copias).executeUpdate();
                    em.createQuery("update Necesidad n set n.subcategoria = :c where n.subcategoria in :copias")
                            .setParameter("c", canonica).setParameter("copias", copias).executeUpdate();
                    em.createQuery("delete from Subcategoria s where s in :copias")
                            .setParameter("copias", copias).executeUpdate();
                });
        int categorias = unificar(em.createQuery("from Categoria", Categoria.class).getResultList(),
                Categoria::getNombre, Categoria::getId, (canonica, copias) -> {
                    em.createQuery("update Subcategoria s set s.categoria = :c where s.categoria in :copias")
                            .setParameter("c", canonica).setParameter("copias", copias).executeUpdate();
                    em.createQuery("delete from Categoria c where c in :copias")
                            .setParameter("copias", copias).executeUpdate();
                });
        if (subcategorias + categorias > 0) {
            log.info("Catálogo unificado: {} subcategorías y {} categorías repetidas fusionadas", subcategorias, categorias);
        }
    }

    /** Agrupa por nombre normalizado y fusiona cada grupo en su elemento más antiguo; devuelve cuántas copias quitó. */
    private static <T> int unificar(List<T> todas, Function<T, String> nombre, Function<T, Long> id,
            java.util.function.BiConsumer<T, List<T>> fusionar) {
        Map<String, List<T>> porNombre = todas.stream()
                .collect(Collectors.groupingBy(t -> NombreCatalogo.clave(nombre.apply(t))));
        int quitadas = 0;
        for (List<T> grupo : porNombre.values()) {
            if (grupo.size() < 2) continue;
            List<T> ordenado = grupo.stream().sorted(Comparator.comparing(id)).toList();
            fusionar.accept(ordenado.get(0), ordenado.subList(1, ordenado.size()));
            quitadas += ordenado.size() - 1;
        }
        return quitadas;
    }
}
