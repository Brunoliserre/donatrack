package ar.edu.utn.frba.dds.donaciones.models.entities.categorias;

public class Subcategoria {
    private String nombre;
    private Categoria categoria;
    private boolean esPerecedera;

    public Subcategoria(String nombre, Categoria categoria, boolean esPerecedera){
        this.categoria = categoria;
        this.nombre = nombre;
        this.esPerecedera = esPerecedera;
    }

    public String getNombre() {
        return nombre;
    }

    public Categoria getCategoria() {
        return categoria;
    }
    
    public boolean esUsable(){
        return categoria.esUsable();
    }

    public boolean esPerecedera(){
        return this.esPerecedera;
    }
}
