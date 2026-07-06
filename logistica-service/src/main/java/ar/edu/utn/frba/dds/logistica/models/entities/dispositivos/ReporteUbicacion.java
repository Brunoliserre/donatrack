package ar.edu.utn.frba.dds.logistica.models.entities.dispositivos;

import java.time.LocalDateTime;

public class ReporteUbicacion {

    private Double latitud;
    private Double longitud;
    private Double velocidadKmH;
    private LocalDateTime fechaHora;
    private String identificadorDispositivo;

    public boolean tieneCoordenadasValidas() {
        return latitud >= -90 && latitud <= 90
                && longitud >= -180 && longitud <= 180;
    }

    public boolean esReciente() {
        return fechaHora.isAfter(LocalDateTime.now().minusMinutes(10));
    }

    // Getters y Setters

    public Double getLatitud() {
        return latitud;
    }

    public Double getLongitud() {
        return longitud;
    }

    public Double getVelocidadKmH() {
        return velocidadKmH;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public String getIdentificadorDispositivo() {
        return identificadorDispositivo;
    }

    public void setLatitud(Double latitud) {
        this.latitud = latitud;
    }

    public void setLongitud(Double longitud) {
        this.longitud = longitud;
    }

    public void setVelocidadKmH(Double velocidadKmH) {
        this.velocidadKmH = velocidadKmH;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public void setIdentificadorDispositivo(String identificadorDispositivo) {
        this.identificadorDispositivo = identificadorDispositivo;
    }
}
