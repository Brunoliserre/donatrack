package necesidades;

import categorias.Subcategoria;
import donaciones.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public abstract class Necesidad {
    private Subcategoria subcategoria;
    private String descripcion;
    private List<Asignacion> donacionesRecibidas;
    private int cantidadRequerida;

    public Necesidad(Subcategoria subcategoria, String descripcion, int cantidadRequerida) {
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
        this.donacionesRecibidas = new ArrayList<>();
        this.cantidadRequerida = cantidadRequerida;
    }

    public abstract boolean estaSatisfecha();

    public void asignarDonacion(Donacion donacion){
        if(!cumpleRequisitos(donacion)){
            throw new Error("No se cumplen requisitos para asignar la donación");
        }

        donacion.asignar();

        generarNuevaAsignacion(donacion);
    }

    public void generarNuevaAsignacion(Donacion donacion){
        Asignacion asignacion = new Asignacion( donacion,LocalDate.now());

        this.donacionesRecibidas.add(asignacion);
    }

    public boolean cumpleRequisitos(Donacion donacion){ //podria tener otra clase este metodo, no se si corresponde a la responsabilidad de la necesidad
        if(donacion.getSubcategoria() != this.subcategoria){
            throw new Error("la donacion no puede asignarse, no pertenece a la subcategoria requerida");
        }
        if(this.estaSatisfecha()){
            throw new Error("la donacion no puede asignarse, la necesidad ya esta satisfecha");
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

    public List<Asignacion> getDonacionesRecibidas() {
    return this.donacionesRecibidas;
    }

    public int getCantidadRequerida() {
    return this.cantidadRequerida;
    }
}
