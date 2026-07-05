package ar.edu.utn.frba.dds.logistica.models.entities.entregas;

import ar.edu.utn.frba.dds.logistica.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.logistica.models.entities.entidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Entrega {

    private Long id;
    private String codigoEntrega;
    private Donacion donacion;
    private EntidadBeneficiaria entidadBeneficiaria;
    private String direccionDestino;
    private EstadoEntrega estado;
    private Camion camionResponsable;
    private LocalDate fechaProgramada;
    private LocalDateTime fechaHoraEntrega;
    private String motivoDeIncidencia;
    private List<String> fotos = new ArrayList<>();

    public void marcarEnTraslado(Camion camion) {
        this.camionResponsable = camion;
        this.estado = EstadoEntrega.EN_TRASLADO;
    }

    public void confirmarRecepcion(Camion camion) {
        this.camionResponsable = camion;
        this.estado = EstadoEntrega.ENTREGADA;
        this.fechaHoraEntrega = LocalDateTime.now();
    }

    public void informarNoRecibida(String motivo) {
        estado = EstadoEntrega.NO_RECIBIDA;
        motivoDeIncidencia = motivo;
    }

    public void registrarNoSatisfactoria(String motivo) {
        estado = EstadoEntrega.NO_SATISFACTORIA;
        motivoDeIncidencia = motivo;
    }

    public void volverAPendiente() {
        estado = EstadoEntrega.PENDIENTE;
    }

    public String generarComprobante() {
        return "ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega realizada el " + fechaHoraEntrega;
    }

    public void agregarFoto(String urlFoto) {
        fotos.add(urlFoto);
    }

    public boolean tieneFotosCargadas() {
        return !fotos.isEmpty();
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

    public EstadoEntrega getEstado() {
        return estado;
    }

    public void setEstado(EstadoEntrega estado) {
        this.estado = estado;
    }

    public Camion getCamionResponsable() {
        return camionResponsable;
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

    public String getMotivoDeIncidencia() {
        return motivoDeIncidencia;
    }

    public String getDireccionDestino(){
        return this.direccionDestino;
    }

    public void setDireccionDestino(String direccionDestino) {
        this.direccionDestino = direccionDestino;
    }

    public EntidadBeneficiaria getEntidadBeneficiaria(){
        return new EntidadBeneficiaria();
    }
}
