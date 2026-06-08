package ar.edu.utn.frba.dds.donaciones.dto;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienPerecedero;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;

import java.time.LocalDate;

public class BienRequestDTO {

    private String descripcion;
    private String foto;
    private Subcategoria subcategoria;
    private int cantidad;
    private UnidadMedida unidadMedida;
    private LocalDate fechaDeVencimiento;
    private Boolean usado;

    public BienRequestDTO() {}

    public Bien aBien() {
        if (subcategoria.esPerecedera()) {
            return new BienPerecedero(descripcion, foto, subcategoria, cantidad, unidadMedida, fechaDeVencimiento);
        }
        return new BienUsable(descripcion, foto, subcategoria, cantidad, unidadMedida, usado);
    }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getFoto() { return foto; }
    public void setFoto(String foto) { this.foto = foto; }
    public Subcategoria getSubcategoria() { return subcategoria; }
    public void setSubcategoria(Subcategoria subcategoria) { this.subcategoria = subcategoria; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public UnidadMedida getUnidadMedida() { return unidadMedida; }
    public void setUnidadMedida(UnidadMedida unidadMedida) { this.unidadMedida = unidadMedida; }
    public LocalDate getFechaDeVencimiento() { return fechaDeVencimiento; }
    public void setFechaDeVencimiento(LocalDate fechaDeVencimiento) { this.fechaDeVencimiento = fechaDeVencimiento; }
    public Boolean getUsado() { return usado; }
    public void setUsado(Boolean usado) { this.usado = usado; }
}
