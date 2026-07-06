package ar.edu.utn.frba.dds.logistica.models.entities.camiones;

import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.DispositivoGPS;

public class Camion {

    private Long id;
    private String patente;
    private Double capacidadVolumen;
    private Double altura;
    private Double capacidadCarga;
    private DispositivoGPS dispositivoGPS;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public boolean puedeTransportar(Double volumen, Double peso) {
        return volumen <= capacidadVolumen && peso <= capacidadCarga;
    }

    public boolean tieneGPSActivo() {
        return dispositivoGPS != null && dispositivoGPS.estaActivo();
    }
    public String getPatente() {
        return patente;
    }

    public void setPatente(String patente) {
        this.patente = patente;
    }

    public Double getCapacidadVolumen() {
        return capacidadVolumen;
    }

    public void setCapacidadVolumen(Double capacidadVolumen) {
        this.capacidadVolumen = capacidadVolumen;
    }

    public Double getAltura() {
        return altura;
    }

    public void setAltura(Double altura) {
        this.altura = altura;
    }

    public Double getCapacidadCarga() {
        return capacidadCarga;
    }

    public void setCapacidadCarga(Double capacidadCarga) {
        this.capacidadCarga = capacidadCarga;
    }

    public DispositivoGPS getDispositivoGPS() {
        return dispositivoGPS;
    }

    public void setDispositivoGPS(DispositivoGPS dispositivoGPS) {
        this.dispositivoGPS = dispositivoGPS;
    }
}