package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class EntregaResponseDTO {

    private Long id;
    private String codigoEntrega;
    private String direccionDestino;
    private EstadoEntrega estado;
    private LocalDate fechaProgramada;
    private LocalDateTime fechaHoraEntrega;
    private String motivoDeIncidencia;
    private List<String> fotos;
    private Long camionResponsableId;
    private String patenteCamionResponsable;

    public static EntregaResponseDTO desde(Entrega entrega) {
        EntregaResponseDTO dto = new EntregaResponseDTO();
        dto.setId(entrega.getId());
        dto.setCodigoEntrega(entrega.getCodigoEntrega());
        dto.setDireccionDestino(entrega.getDireccionDestino());
        dto.setEstado(entrega.getEstado());
        dto.setFechaProgramada(entrega.getFechaProgramada());
        dto.setFechaHoraEntrega(entrega.getFechaHoraEntrega());
        dto.setMotivoDeIncidencia(entrega.getMotivoDeIncidencia());
        dto.setFotos(entrega.getFotos());

        Camion camion = entrega.getCamionResponsable();
        if (camion != null) {
            dto.setCamionResponsableId(camion.getId());
            dto.setPatenteCamionResponsable(camion.getPatente());
        }

        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public LocalDateTime getFechaHoraEntrega() {
        return fechaHoraEntrega;
    }

    public void setFechaHoraEntrega(LocalDateTime fechaHoraEntrega) {
        this.fechaHoraEntrega = fechaHoraEntrega;
    }

    public String getMotivoDeIncidencia() {
        return motivoDeIncidencia;
    }

    public void setMotivoDeIncidencia(String motivoDeIncidencia) {
        this.motivoDeIncidencia = motivoDeIncidencia;
    }

    public List<String> getFotos() {
        return fotos;
    }

    public void setFotos(List<String> fotos) {
        this.fotos = fotos;
    }

    public Long getCamionResponsableId() {
        return camionResponsableId;
    }

    public void setCamionResponsableId(Long camionResponsableId) {
        this.camionResponsableId = camionResponsableId;
    }

    public String getPatenteCamionResponsable() {
        return patenteCamionResponsable;
    }

    public void setPatenteCamionResponsable(String patenteCamionResponsable) {
        this.patenteCamionResponsable = patenteCamionResponsable;
    }
}
