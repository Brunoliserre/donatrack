package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.ReporteUbicacion;

import java.time.LocalDateTime;

public class ReporteGpsRequestDTO {

    private String rutaId;
    private String identificadorDispositivo;
    private Double latitud;
    private Double longitud;
    private Double velocidadKmH;
    private LocalDateTime fechaHora;

    public ReporteUbicacion aReporte() {
        ReporteUbicacion reporte = new ReporteUbicacion();
        reporte.setIdentificadorDispositivo(identificadorDispositivo);
        reporte.setLatitud(latitud);
        reporte.setLongitud(longitud);
        reporte.setVelocidadKmH(velocidadKmH);
        reporte.setFechaHora(fechaHora != null ? fechaHora : LocalDateTime.now());
        return reporte;
    }

    public String getRutaId() {
        return rutaId;
    }

    public void setRutaId(String rutaId) {
        this.rutaId = rutaId;
    }

    public String getIdentificadorDispositivo() {
        return identificadorDispositivo;
    }

    public void setIdentificadorDispositivo(String identificadorDispositivo) {
        this.identificadorDispositivo = identificadorDispositivo;
    }

    public Double getLatitud() {
        return latitud;
    }

    public void setLatitud(Double latitud) {
        this.latitud = latitud;
    }

    public Double getLongitud() {
        return longitud;
    }

    public void setLongitud(Double longitud) {
        this.longitud = longitud;
    }

    public Double getVelocidadKmH() {
        return velocidadKmH;
    }

    public void setVelocidadKmH(Double velocidadKmH) {
        this.velocidadKmH = velocidadKmH;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }
}
