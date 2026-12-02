package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.NombreCatalogo;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.SubcategoriaRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Catálogo de categorías y subcategorías. Llegan escritas a mano dentro del JSON de donaciones y necesidades; antes
 * cada una creaba su propia fila. Ahora se reutiliza la que ya existe con el mismo nombre (sin importar mayúsculas,
 * tildes ni espacios) y solo se crea si es nueva.
 *
 * La subcategoría es única por nombre: si ya existe, se usa con su categoría y sus datos (perecedera, sabe estado),
 * aunque el pedido traiga otros. Es lo que compara el matchmaking.
 */
@Service
public class CatalogoService {
    private final SubcategoriaRepository subcategorias;
    private final CategoriaRepository categorias;

    public CatalogoService(SubcategoriaRepository subcategorias, CategoriaRepository categorias) {
        this.subcategorias = subcategorias;
        this.categorias = categorias;
    }

    /** Las categorías con sus subcategorías, ordenadas por nombre (para sugerirlas en los formularios). */
    public List<Categoria> listar() {
        return categorias.findAll().stream()
                .sorted(Comparator.comparing(c -> NombreCatalogo.clave(c.getNombre())))
                .toList();
    }

    /** La subcategoría del catálogo que corresponde a la que llegó en el pedido; si no existe, se crea una. */
    public Subcategoria resolver(Subcategoria pedida) {
        if (pedida == null) return null;
        if (pedida.getId() != null) {
            Optional<Subcategoria> porId = subcategorias.findById(pedida.getId());
            if (porId.isPresent()) return porId.get();
        }
        if (NombreCatalogo.clave(pedida.getNombre()).isEmpty()) {
            throw new IllegalArgumentException("La subcategoría es obligatoria");
        }
        return buscar(subcategorias.findAll(), pedida.getNombre(), Subcategoria::getNombre, Subcategoria::getId)
                .orElseGet(() -> subcategorias.save(new Subcategoria(prolijo(pedida.getNombre()),
                        resolverCategoria(pedida.getCategoria()), pedida.esPerecedera())));
    }

    /**
     * Resuelve la subcategoría contra el catálogo y rechaza con 400 Bad Request si ya existe bajo una categoría
     * distinta a la enviada.
     */
    public Subcategoria resolverValidandoCategoria(Subcategoria pedida) {
        Subcategoria resuelta = resolver(pedida);
        if (resuelta != null && pedida != null && pedida.getCategoria() != null
                && !NombreCatalogo.clave(pedida.getCategoria().getNombre()).isEmpty()
                && resuelta.getCategoria() != null) {
            String clavePedida = NombreCatalogo.clave(pedida.getCategoria().getNombre());
            String claveExistente = NombreCatalogo.clave(resuelta.getCategoria().getNombre());
            if (!clavePedida.equals(claveExistente)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La subcategoría '" + resuelta.getNombre() + "' ya existe bajo la categoría '"
                                + resuelta.getCategoria().getNombre() + "', no bajo '"
                                + pedida.getCategoria().getNombre().trim() + "'.");
            }
        }
        return resuelta;
    }

    private Categoria resolverCategoria(Categoria pedida) {
        if (pedida == null || NombreCatalogo.clave(pedida.getNombre()).isEmpty()) {
            throw new IllegalArgumentException("La categoría es obligatoria");
        }
        return buscar(categorias.findAll(), pedida.getNombre(), Categoria::getNombre, Categoria::getId)
                .orElseGet(() -> categorias.save(new Categoria(prolijo(pedida.getNombre()), pedida.sabeEstado())));
    }

    /** Si hubiera más de una con el mismo nombre (datos viejos), la más antigua. */
    private static <T> Optional<T> buscar(List<T> existentes, String nombre,
            java.util.function.Function<T, String> nombreDe, java.util.function.Function<T, Long> idDe) {
        String clave = NombreCatalogo.clave(nombre);
        return existentes.stream().filter(e -> clave.equals(NombreCatalogo.clave(nombreDe.apply(e))))
                .min(Comparator.comparing(idDe, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    /** Sin espacios de más y con mayúscula inicial; lo que vino todo en mayúsculas se pasa a minúsculas. */
    static String prolijo(String nombre) {
        String limpio = nombre.trim().replaceAll("\\s+", " ");
        if (limpio.equals(limpio.toUpperCase(Locale.ROOT)) && limpio.length() > 3) {
            limpio = limpio.toLowerCase(Locale.ROOT);
        }
        return limpio.substring(0, 1).toUpperCase(Locale.ROOT) + limpio.substring(1);
    }
}
