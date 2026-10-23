package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import java.time.LocalDate;

/**
 * Representa los datos de una donacion tal como los expone, vía API REST,
 * el Servicio de Donaciones. Es la unica forma en la que ese dato "externo"
 * ingresa a Incentivos: deserializado desde la respuesta HTTP, nunca
 * mediante el modelo de dominio del otro servicio.
 */
public class DonacionExternaDTO {
    private LocalDate fechaDeAsignacion;
    private EstadoDonacion estado;
    private int cantidad;
    private String subcategoria;
    private String entidadBeneficiariaDestino;
    // La categoría del bien (la misión "Completitud" cuenta categorías distintas, no subcategorías).
    private String categoria;

    public DonacionExternaDTO() {
    }

    public DonacionExternaDTO(LocalDate fechaDeAsignacion, EstadoDonacion estado, int cantidad,
                              String subcategoria, String entidadBeneficiariaDestino) {
        this.fechaDeAsignacion = fechaDeAsignacion;
        this.estado = estado;
        this.cantidad = cantidad;
        this.subcategoria = subcategoria;
        this.entidadBeneficiariaDestino = entidadBeneficiariaDestino;
    }

    public LocalDate getFechaDeAsignacion() {
        return fechaDeAsignacion;
    }

    public void setFechaDeAsignacion(LocalDate fechaDeAsignacion) {
        this.fechaDeAsignacion = fechaDeAsignacion;
    }

    public EstadoDonacion getEstado() {
        return estado;
    }

    public void setEstado(EstadoDonacion estado) {
        this.estado = estado;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public String getSubcategoria() {
        return subcategoria;
    }

    public void setSubcategoria(String subcategoria) {
        this.subcategoria = subcategoria;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getEntidadBeneficiariaDestino() {
        return entidadBeneficiariaDestino;
    }

    public void setEntidadBeneficiariaDestino(String entidadBeneficiariaDestino) {
        this.entidadBeneficiariaDestino = entidadBeneficiariaDestino;
    }
}
