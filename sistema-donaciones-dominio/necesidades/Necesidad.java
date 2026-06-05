package necesidades;

import categorias.Subcategoria;
import donaciones.*;
import entidades.EntidadBeneficiaria;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public abstract class Necesidad {

    private Subcategoria subcategoria;
    private String descripcion;
    private int cantidadRequerida;
    private List<AsignacionDonacion> asignaciones = new ArrayList<>();
    private EntidadBeneficiaria entidadBeneficiaria; // Tengo que hacer que conozca a entidad para el matchmaking

    public Necesidad(Subcategoria subcategoria, String descripcion, int cantidadRequerida, EntidadBeneficiaria entidadBeneficiaria) {
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
        this.cantidadRequerida = cantidadRequerida;
        this.entidadBeneficiaria = entidadBeneficiaria;
    }

    public abstract boolean estaSatisfecha();

    public void registrarAsignacionParcial(AsignacionDonacion asignacion) {
        this.asignaciones.add(asignacion);
    }

    public boolean cumpleRequisitos(Donacion donacion) {
        if (donacion.getSubcategoria() != this.subcategoria) {
            throw new Error("La donacion no puede asignarse, no pertenece a la subcategoria requerida");
        }
        if (this.estaSatisfecha()) {
            throw new Error("La necesidad ya está satisfecha");
        }
        return true;
    }

    public Subcategoria getSubcategoria() {
        return this.subcategoria;
    }

    public String getDescripcion() {
        return this.descripcion;
    }

    public int getCantidadRequerida() {
        return this.cantidadRequerida;
    }
    public List<AsignacionDonacion> getAsignaciones() {return this.asignaciones;}

    public EntidadBeneficiaria getEntidadBeneficiaria() {
        return entidadBeneficiaria;
    }
}
