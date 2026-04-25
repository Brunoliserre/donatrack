package necesidades;

import categorias.Subcategoria;
import donaciones.*;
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

    public abstract boolean estaSatisfecha(int cantidadRequerida, List<Donacion> donacionesRecibidas);

    public void asignarDonacion(Donacion donacion, LocalDate fechaDeAsingacion) {
        if (!cumpleRequisitos(donacion)) {
            throw new Error("No se cumplen requisitos para asignar la donación");
        }

        donacion.asignar(fechaDeAsingacion);

    }

    public boolean cumpleRequisitos(Donacion donacion) { //podria tener otra clase este metodo, no se si corresponde a la responsabilidad de la necesidad
        if (donacion.getSubcategoria() != this.subcategoria) {
            throw new Error("La donacion no puede asignarse, no pertenece a la subcategoria requerida");
        }
        if (this.estaSatisfecha(cantidadRequerida, donacionesRecibidas)) {
            throw new Error("La donacion no puede asignarse, la necesidad ya esta satisfecha");
        }
        //donacion vencida? doancion usada?
        return true;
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
