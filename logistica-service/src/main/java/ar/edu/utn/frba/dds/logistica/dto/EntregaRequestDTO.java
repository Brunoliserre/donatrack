package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.FotoEntrega;

import java.time.LocalDate;
import java.util.List;

public class EntregaRequestDTO {

    private String codigoEntrega;
    private String direccionDestino;
    private EstadoEntrega estado;
    private LocalDate fechaProgramada;
    private String motivoDeIncidencia;
    private List<FotoEntrega> fotos;

    public Entrega aEntrega() {
        Entrega entrega = new Entrega();
        entrega.setCodigoEntrega(codigoEntrega);
        entrega.setDireccionDestino(direccionDestino);
        entrega.setEstado(estado != null ? estado : EstadoEntrega.PENDIENTE);
        entrega.setFechaProgramada(fechaProgramada);
        entrega.setMotivoDeIncidencia(motivoDeIncidencia);
        if (fotos != null) {
            entrega.setFotos(fotos);
        }
        return entrega;
    }

    public String getCodigoEntrega() {
        return codigoEntrega;
    }

    public void setCodigoEntrega(String codigoEntrega) {
        this.codigoEntrega = codigoEntrega;
    }

    public String getDireccionDestino() {
        return direccionDestino;
    }

    public void setDireccionDestino(String direccionDestino) {
        this.direccionDestino = direccionDestino;
    }

    public EstadoEntrega getEstado() {
        return estado;
    }

    public void setEstado(EstadoEntrega estado) {
        this.estado = estado;
    }

    public LocalDate getFechaProgramada() {
        return fechaProgramada;
    }

    public void setFechaProgramada(LocalDate fechaProgramada) {
        this.fechaProgramada = fechaProgramada;
    }

    public String getMotivoDeIncidencia() {
        return motivoDeIncidencia;
    }

    public void setMotivoDeIncidencia(String motivoDeIncidencia) {
        this.motivoDeIncidencia = motivoDeIncidencia;
    }

    public List<FotoEntrega> getFotos() {
        return fotos;
    }

    public void setFotos(List<FotoEntrega> fotos) {
        this.fotos = fotos;
    }
}
