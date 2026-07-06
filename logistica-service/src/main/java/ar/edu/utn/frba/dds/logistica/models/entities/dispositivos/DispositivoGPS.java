package ar.edu.utn.frba.dds.logistica.models.entities.dispositivos;

public class DispositivoGPS {

    private String identificador;
    private boolean activo;
    private int frecuenciaReporteSegundos;

    public boolean correspondeA(ReporteUbicacion reporte) {
        return identificador.equals(reporte.getIdentificadorDispositivo());
    }

    public boolean estaActivo() {
        return activo;
    }

    // Getters y Setters

    public String getIdentificador() {
        return identificador;
    }

    public void setIdentificador(String identificador) {
        this.identificador = identificador;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public int getFrecuenciaReporteSegundos() {
        return frecuenciaReporteSegundos;
    }

    public void setFrecuenciaReporteSegundos(int frecuenciaReporteSegundos) {
        this.frecuenciaReporteSegundos = frecuenciaReporteSegundos;
    }
}
