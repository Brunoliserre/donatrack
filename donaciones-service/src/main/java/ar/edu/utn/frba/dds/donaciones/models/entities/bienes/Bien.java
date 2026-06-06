package ar.edu.utn.frba.dds.donaciones.models.entities.bienes;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;

import java.time.LocalDate;

public abstract class Bien {

    private String descripcion;
    private String foto;
    private Subcategoria subcategoria;
    private int cantidad;
    private UnidadDeBien unidadMedida;

    public Bien(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadDeBien unidadMedida) {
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
    public UnidadDeBien getUnidadMedida() {
        return unidadMedida;
    }


    public abstract boolean esDonable();

    public boolean esPerecedero() {
        return false;
    }

    public LocalDate getFechaVencimiento() {
        return null;
    }

    public boolean esUsable() {
        return false;
    }

    public Boolean estaUsado() {
        return null;
    }

}
