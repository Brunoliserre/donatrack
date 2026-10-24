package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.NombreCatalogo;
import ar.edu.utn.frba.dds.donaciones.services.CatalogoService;
import java.util.Comparator;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** El catálogo, para que los formularios sugieran lo que ya existe en vez de escribirlo de nuevo. */
@RestController
public class CatalogoController {
    private final CatalogoService catalogo;

    public CatalogoController(CatalogoService catalogo) { this.catalogo = catalogo; }

    public record SubcategoriaDTO(String nombre, boolean esPerecedera) { }
    public record CategoriaDTO(String nombre, boolean sabeEstado, List<SubcategoriaDTO> subcategorias) { }

    @GetMapping("/categorias")
    public List<CategoriaDTO> listar() {
        return catalogo.listar().stream().map(c -> new CategoriaDTO(c.getNombre(), c.sabeEstado(),
                c.getSubcategorias().stream()
                        .sorted(Comparator.comparing(s -> NombreCatalogo.clave(s.getNombre())))
                        .map(s -> new SubcategoriaDTO(s.getNombre(), s.esPerecedera())).toList())).toList();
    }
}
