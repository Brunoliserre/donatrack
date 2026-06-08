package ar.edu.utn.frba.dds.donaciones.models.entities.categorias;

import java.util.ArrayList;
import java.util.List;

public class Categoria {
    private boolean sabeEstado;
    private String nombre;
    private List<Subcategoria> subcategorias = new ArrayList<>();

    public Categoria(String nombre, boolean sabeEstado){
        this.nombre = nombre;
        this.sabeEstado = sabeEstado;
    }

    public String getNombre() {
        return nombre;
    }

    public boolean sabeEstado(){
        return this.sabeEstado;
    }

    public List<Subcategoria> getSubcategorias() {
        return subcategorias;
    }

    public void agregarSubcategoria(Subcategoria subcategoria) {
        this.subcategorias.add(subcategoria);
    }
}
