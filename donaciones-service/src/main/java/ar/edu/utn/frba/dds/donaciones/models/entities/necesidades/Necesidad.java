package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public abstract class Necesidad {

    private Subcategoria subcategoria;
    private String descripcion;
    private List<Donacion> donacionesRecibidas;
    private int cantidadRequerida;

    public Necesidad(Subcategoria subcategoria, String descripcion, int cantidadRequerida) {
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
        this.donacionesRecibidas = new ArrayList<>();
        this.cantidadRequerida = cantidadRequerida;
    }

    public abstract boolean estaSatisfecha();

    public void asignarDonacion(Donacion donacion, LocalDate fechaDeAsingacion) {
        cumpleRequisitos(donacion); //si no cumple tira el error del motivo

        donacion.asignar(fechaDeAsingacion);
        getDonacionesRecibidas().add(donacion);
    }

    public void cumpleRequisitos(Donacion donacion) { //podria tener otra clase este metodo, no se si corresponde a la responsabilidad de la necesidad
        if (donacion.getSubcategoria() != this.subcategoria) {
            throw new Error("La donacion no puede asignarse, no pertenece a la subcategoria requerida");
        }
        if (this.estaSatisfecha()) {
            throw new Error("La donacion no puede asignarse, la necesidad ya esta satisfecha");
        }
        //donacion vencida? doancion usada?
    }

    public Subcategoria getSubcategoria() {
        return this.subcategoria;
    }

    public String getDescripcion() {
        return this.descripcion;
    }

    public List<Donacion> getDonacionesRecibidas() {
        return this.donacionesRecibidas;
    }

    public int getCantidadRequerida() {
        return this.cantidadRequerida;
    }

}
