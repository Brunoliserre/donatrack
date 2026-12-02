package ar.edu.utn.frba.dds.donaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.SubcategoriaRepository;
import ar.edu.utn.frba.dds.donaciones.services.CatalogoService;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Las subcategorías que llegan escritas a mano se resuelven contra el catálogo en vez de duplicarse. */
@DisplayName("Catálogo de categorías y subcategorías")
class CatalogoServiceTest {

    private final List<Subcategoria> subcategoriasGuardadas = new ArrayList<>();
    private final List<Categoria> categoriasGuardadas = new ArrayList<>();
    private SubcategoriaRepository subcategorias;
    private CategoriaRepository categorias;
    private CatalogoService catalogo;
    private Subcategoria abrigo;

    @BeforeEach
    void preparar() {
        subcategorias = mock(SubcategoriaRepository.class);
        categorias = mock(CategoriaRepository.class);
        when(subcategorias.findAll()).thenReturn(subcategoriasGuardadas);
        when(categorias.findAll()).thenReturn(categoriasGuardadas);
        when(subcategorias.save(any())).thenAnswer(i -> { subcategoriasGuardadas.add(i.getArgument(0)); return i.getArgument(0); });
        when(categorias.save(any())).thenAnswer(i -> { categoriasGuardadas.add(i.getArgument(0)); return i.getArgument(0); });
        catalogo = new CatalogoService(subcategorias, categorias);

        Categoria ropa = new Categoria("Ropa", true);
        categoriasGuardadas.add(ropa);
        abrigo = new Subcategoria("Abrigo", ropa, false);
        subcategoriasGuardadas.add(abrigo);
    }

    @Test
    @DisplayName("una subcategoría escrita distinto (mayúsculas, tildes, espacios) reutiliza la existente")
    void reutilizaLaExistente() {
        Subcategoria pedida = new Subcategoria("  ABRIGÓ ", new Categoria("otra categoría", false), true);

        assertSame(abrigo, catalogo.resolver(pedida));
        verify(subcategorias, never()).save(any());
        verify(categorias, never()).save(any());
    }

    @Test
    @DisplayName("una subcategoría nueva se crea una sola vez, prolija, y usa la categoría existente")
    void creaUnaSolaVez() {
        Subcategoria creada = catalogo.resolver(new Subcategoria("  frazadas   de lana ", new Categoria("ROPA", true), false));
        Subcategoria otraVez = catalogo.resolver(new Subcategoria("Frazadas de lana", new Categoria("Ropa", true), false));

        assertEquals("Frazadas de lana", creada.getNombre());
        assertSame(categoriasGuardadas.get(0), creada.getCategoria(), "reutiliza la categoría Ropa");
        assertSame(creada, otraVez);
        assertEquals(2, subcategoriasGuardadas.size());
        assertEquals(1, categoriasGuardadas.size());
    }

    @Test
    @DisplayName("una categoría nueva también se crea con nombre prolijo; lo que vino en mayúsculas pasa a minúsculas")
    void categoriaNueva() {
        Subcategoria creada = catalogo.resolver(new Subcategoria("ARROZ", new Categoria("  ALIMENTOS ", false), true));

        assertEquals("Arroz", creada.getNombre());
        assertEquals("Alimentos", creada.getCategoria().getNombre());
    }

    @Test
    @DisplayName("sin nombre de subcategoría o de categoría se rechaza (400)")
    void nombresObligatorios() {
        assertThrows(IllegalArgumentException.class, () -> catalogo.resolver(new Subcategoria(" ", new Categoria("Ropa", true), false)));
        assertThrows(IllegalArgumentException.class, () -> catalogo.resolver(new Subcategoria("Medias", null, false)));
    }

    @Test
    @DisplayName("resolverValidandoCategoria rechaza con 400 si la subcategoría ya existe bajo otra categoría")
    void rechazaSubcategoriaBajoOtraCategoria() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> catalogo.resolverValidandoCategoria(new Subcategoria("  ABRIGÓ ", new Categoria("Mobiliario", false), false)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(subcategorias, never()).save(any());
        verify(categorias, never()).save(any());
    }

    @Test
    @DisplayName("resolverValidandoCategoria reutiliza la existente cuando la categoría coincide")
    void aceptaSubcategoriaBajoLaMismaCategoria() {
        Subcategoria resuelta = catalogo.resolverValidandoCategoria(
                new Subcategoria("abrigo", new Categoria("  rópa ", true), false));

        assertSame(abrigo, resuelta);
        verify(subcategorias, never()).save(any());
    }
}
