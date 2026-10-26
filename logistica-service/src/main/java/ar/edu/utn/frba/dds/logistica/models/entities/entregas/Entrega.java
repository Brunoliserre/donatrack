package ar.edu.utn.frba.dds.logistica.models.entities.entregas;

import ar.edu.utn.frba.dds.logistica.validaciones.ValidadorEntrega;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Entrega {

    private String id;
    private String codigoEntrega;
    private String donacionId;
    private String entidadBeneficiariaId;
    private String entidadBeneficiariaNombre;
    private String direccionDestino;
    // Toda entrega nueva arranca pendiente (como ya hacían el DTO, la planificación y el seeder por su cuenta).
    private EstadoEntrega estado = EstadoEntrega.PENDIENTE;
    private String camionResponsableId;
    private LocalDate fechaProgramada;
    private LocalDateTime fechaHoraEntrega;
    private String motivoDeIncidencia;
    private List<FotoEntrega> fotos = new ArrayList<>();

    public void marcarEnTraslado(String camionId) {
        ValidadorEntrega.validarTransicion(this, EstadoEntrega.EN_TRASLADO);
        this.camionResponsableId = camionId;
        this.estado = EstadoEntrega.EN_TRASLADO;
    }

    public void confirmarRecepcion(String camionId) {
        // Reintento: la recepción ya quedó registrada y solo falta que donaciones la confirme.
        if (estado == EstadoEntrega.CONFIRMACION_PENDIENTE) return;
        ValidadorEntrega.validarConfirmacionRecepcion(this);
        if (!tieneFotosCargadas()) {
            throw new IllegalArgumentException("Debe cargar al menos una foto como evidencia de la recepción");
        }
        this.camionResponsableId = camionId;
        this.estado = EstadoEntrega.CONFIRMACION_PENDIENTE;
        this.fechaHoraEntrega = LocalDateTime.now();
    }

    public void confirmarEnDonaciones() {
        ValidadorEntrega.validarTransicion(this, EstadoEntrega.ENTREGADA);
        this.estado = EstadoEntrega.ENTREGADA;
    }

    public void informarNoRecibida(String motivo) {
        ValidadorEntrega.validarInformarNoRecibida(this, motivo);
        this.estado = EstadoEntrega.NO_RECIBIDA;
        this.motivoDeIncidencia = motivo;
    }

    public void registrarNoSatisfactoria(String motivo) {
        this.estado = EstadoEntrega.NO_SATISFACTORIA;
        this.motivoDeIncidencia = motivo;
    }

    public void volverAPendiente() {
        this.estado = EstadoEntrega.PENDIENTE;
    }

    public String generarComprobante() {
        return "Entrega realizada el " + fechaHoraEntrega;
    }

    public void agregarFoto(FotoEntrega foto) {
        fotos.add(foto);
    }

    public boolean tieneFotosCargadas() {
        return !fotos.isEmpty();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCodigoEntrega() { return codigoEntrega; }
    public void setCodigoEntrega(String codigoEntrega) { this.codigoEntrega = codigoEntrega; }

    public EstadoEntrega getEstado() { return estado; }
    public void setEstado(EstadoEntrega estado) { this.estado = estado; }

    public String getCamionResponsableId() { return camionResponsableId; }
    public void setCamionResponsableId(String camionResponsableId) { this.camionResponsableId = camionResponsableId; }

    public LocalDate getFechaProgramada() { return fechaProgramada; }
    public void setFechaProgramada(LocalDate fechaProgramada) { this.fechaProgramada = fechaProgramada; }

    public LocalDateTime getFechaHoraEntrega() { return fechaHoraEntrega; }
    public void setFechaHoraEntrega(LocalDateTime fechaHoraEntrega) { this.fechaHoraEntrega = fechaHoraEntrega; }

    public String getMotivoDeIncidencia() { return motivoDeIncidencia; }
    public void setMotivoDeIncidencia(String motivoDeIncidencia) { this.motivoDeIncidencia = motivoDeIncidencia; }

    public List<FotoEntrega> getFotos() { return fotos; }
    public void setFotos(List<FotoEntrega> fotos) { this.fotos = fotos == null ? new ArrayList<>() : fotos; }

    public String getDireccionDestino() { return direccionDestino; }
    public void setDireccionDestino(String direccionDestino) { this.direccionDestino = direccionDestino; }

    public String getEntidadBeneficiariaId() { return entidadBeneficiariaId; }
    public void setEntidadBeneficiariaId(String entidadBeneficiariaId) { this.entidadBeneficiariaId = entidadBeneficiariaId; }

    public String getEntidadBeneficiariaNombre() { return entidadBeneficiariaNombre; }
    public void setEntidadBeneficiariaNombre(String entidadBeneficiariaNombre) { this.entidadBeneficiariaNombre = entidadBeneficiariaNombre; }

    public String getDonacionId() { return donacionId; }
    public void setDonacionId(String donacionId) { this.donacionId = donacionId; }
}
