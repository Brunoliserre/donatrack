package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;

import java.time.LocalDate;
import java.time.LocalDateTime;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.FotoEntrega;
import java.util.List;

public class EntregaResponseDTO {

    private String id;
    private String codigoEntrega;
    private String direccionDestino;
    private EstadoEntrega estado;
    private LocalDate fechaProgramada;
    private LocalDateTime fechaHoraEntrega;
    private String motivoDeIncidencia;
    private List<FotoEntrega> fotos;
    private String camionResponsableId;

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
        dto.setCamionResponsableId(entrega.getCamionResponsableId());
        return dto;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCodigoEntrega() { return codigoEntrega; }
    public void setCodigoEntrega(String codigoEntrega) { this.codigoEntrega = codigoEntrega; }

    public String getDireccionDestino() { return direccionDestino; }
    public void setDireccionDestino(String direccionDestino) { this.direccionDestino = direccionDestino; }

    public EstadoEntrega getEstado() { return estado; }
    public void setEstado(EstadoEntrega estado) { this.estado = estado; }

    public LocalDate getFechaProgramada() { return fechaProgramada; }
    public void setFechaProgramada(LocalDate fechaProgramada) { this.fechaProgramada = fechaProgramada; }

    public LocalDateTime getFechaHoraEntrega() { return fechaHoraEntrega; }
    public void setFechaHoraEntrega(LocalDateTime fechaHoraEntrega) { this.fechaHoraEntrega = fechaHoraEntrega; }

    public String getMotivoDeIncidencia() { return motivoDeIncidencia; }
    public void setMotivoDeIncidencia(String motivoDeIncidencia) { this.motivoDeIncidencia = motivoDeIncidencia; }

    public List<FotoEntrega> getFotos() { return fotos; }
    public void setFotos(List<FotoEntrega> fotos) { this.fotos = fotos; }

    public String getCamionResponsableId() { return camionResponsableId; }
    public void setCamionResponsableId(String camionResponsableId) { this.camionResponsableId = camionResponsableId; }
}
