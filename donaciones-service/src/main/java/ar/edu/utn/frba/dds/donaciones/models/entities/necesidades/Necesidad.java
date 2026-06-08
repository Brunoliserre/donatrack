package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public abstract class Necesidad {

    private Long id;
    private Subcategoria subcategoria;
    private String descripcion;
    private int cantidadRequerida;
    private List<AsignacionDonacion> asignaciones = new ArrayList<>();
    private EntidadBeneficiaria entidadBeneficiaria;

    protected Necesidad() {}

    public Necesidad(Subcategoria subcategoria, String descripcion, int cantidadRequerida) {
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
        this.cantidadRequerida = cantidadRequerida;
    }

    public abstract boolean fueSatisfecha();

    public void asignarDonacion(Donacion donacion, LocalDate fechaDeAsingacion) {
        cumpleRequisitos(donacion);
        donacion.asignar(fechaDeAsingacion);
        registrarAsignacionParcial(new AsignacionDonacion(donacion, this, null, fechaDeAsingacion));
    }

    public void registrarAsignacionParcial(AsignacionDonacion asignacion) {
        this.asignaciones.add(asignacion);
    }

    public boolean cumpleRequisitos(Donacion donacion) {
        if (donacion.getSubcategoria() != this.subcategoria) {
            throw new Error("La donacion no puede asignarse, no pertenece a la subcategoria requerida");
        }
        if (this.fueSatisfecha()) {
            throw new Error("La donacion no puede asignarse, la necesidad ya esta satisfecha");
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

    public List<AsignacionDonacion> getAsignaciones() {
        return this.asignaciones;
    }

    @JsonIgnore
    public EntidadBeneficiaria getEntidadBeneficiaria() {
        return entidadBeneficiaria;
    }

    public void setEntidadBeneficiaria(EntidadBeneficiaria entidadBeneficiaria) {
        this.entidadBeneficiaria = entidadBeneficiaria;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public void setSubcategoria(Subcategoria subcategoria) { this.subcategoria = subcategoria; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setCantidadRequerida(int cantidadRequerida) { this.cantidadRequerida = cantidadRequerida; }
}
