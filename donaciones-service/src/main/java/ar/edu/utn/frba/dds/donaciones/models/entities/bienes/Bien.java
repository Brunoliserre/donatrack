package ar.edu.utn.frba.dds.donaciones.models.entities.bienes;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import java.time.LocalDate;

public abstract class Bien {

    private String descripcion;
    private String foto;
    private Subcategoria subcategoria;
    private int cantidad;
    private UnidadMedida unidadMedida;

    protected Bien() {}

    public Bien(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadMedida unidadMedida) {
        this.descripcion = descripcion;
        this.foto = foto;
        this.subcategoria = subcategoria;
        this.cantidad = cantidad;
        this.unidadMedida = unidadMedida;
    }

    //GETTERS
    public String getDescripcion() {
        return descripcion;
    }
    public String getFoto() {
        return foto;
    }
    public Subcategoria getSubcategoria() {
        return subcategoria;
    }
    public int getCantidad() {
        return cantidad;
    }
    public UnidadMedida getUnidadMedida() {
        return unidadMedida;
    }


    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setFoto(String foto) { this.foto = foto; }
    public void setSubcategoria(Subcategoria subcategoria) { this.subcategoria = subcategoria; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public void setUnidadMedida(UnidadMedida unidadMedida) { this.unidadMedida = unidadMedida; }

    public abstract boolean esDonable();

    public boolean esPerecedero() {
        return false;
    }

    public LocalDate getFechaDeVencimiento() {
        return null;
    }

    public boolean esUsable() {
        return false;
    }

    public Boolean estaUsado() {
        return null;
    }

}
