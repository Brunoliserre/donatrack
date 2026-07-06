package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.DispositivoGPS;

public class CamionRequestDTO {

    private String patente;
    private Double capacidadVolumen;
    private Double altura;
    private Double capacidadCarga;
    private DispositivoGPS dispositivoGPS;

    public CamionRequestDTO() {}

    public Camion aCamion() {
        Camion camion = new Camion();
        camion.setPatente(patente);
        camion.setCapacidadVolumen(capacidadVolumen);
        camion.setAltura(altura);
        camion.setCapacidadCarga(capacidadCarga);
        camion.setDispositivoGPS(dispositivoGPS);
        return camion;
    }

    public String getPatente() { return patente; }
    public void setPatente(String patente) { this.patente = patente; }
    public Double getCapacidadVolumen() { return capacidadVolumen; }
    public void setCapacidadVolumen(Double capacidadVolumen) { this.capacidadVolumen = capacidadVolumen; }
    public Double getAltura() { return altura; }
    public void setAltura(Double altura) { this.altura = altura; }
    public Double getCapacidadCarga() { return capacidadCarga; }
    public void setCapacidadCarga(Double capacidadCarga) { this.capacidadCarga = capacidadCarga; }
    public DispositivoGPS getDispositivoGPS() { return dispositivoGPS; }
    public void setDispositivoGPS(DispositivoGPS dispositivoGPS) { this.dispositivoGPS = dispositivoGPS; }
}
