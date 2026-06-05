package ar.edu.utn.frba.dds.donaciones.models.entities.categorias;

public class Categoria {
    private boolean usable;
    private String nombre;

    public Categoria(String nombre, boolean usable){
        this.nombre = nombre;
        this.usable = usable;
    }

    public String getNombre() {
        return nombre;
    }

    public boolean esUsable(){
        return this.usable;
    }
}
