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
    private Double pesoKgPorUnidad;
    private Double volumenM3PorUnidad;

    public BienRequestDTO() {}

    public Bien aBien() {
        Bien bien = subcategoria.esPerecedera()
                ? new BienPerecedero(descripcion, foto, subcategoria, cantidad, unidadMedida, fechaDeVencimiento)
                : new BienUsable(descripcion, foto, subcategoria, cantidad, unidadMedida, usado);
        bien.setPesoKgPorUnidad(positivoONull(pesoKgPorUnidad));
        bien.setVolumenM3PorUnidad(positivoONull(volumenM3PorUnidad));
        return bien;
    }

    /** Un peso o volumen en cero o negativo no sirve para planificar: se toma como no informado. */
    private static Double positivoONull(Double valor) {
        return valor != null && valor > 0 ? valor : null;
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
    public Double getPesoKgPorUnidad() { return pesoKgPorUnidad; }
    public void setPesoKgPorUnidad(Double pesoKgPorUnidad) { this.pesoKgPorUnidad = pesoKgPorUnidad; }
    public Double getVolumenM3PorUnidad() { return volumenM3PorUnidad; }
    public void setVolumenM3PorUnidad(Double volumenM3PorUnidad) { this.volumenM3PorUnidad = volumenM3PorUnidad; }
}
