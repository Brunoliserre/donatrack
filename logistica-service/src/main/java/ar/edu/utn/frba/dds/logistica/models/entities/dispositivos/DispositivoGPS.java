package ar.edu.utn.frba.dds.logistica.models.entities.dispositivos;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * El GPS de un camión. Para mandar posiciones se autentica con una clave propia: se genera al darlo de alta (o al
 * regenerarla), se muestra una sola vez y acá solo se guarda su hash SHA-256. El hash no entra ni sale por JSON.
 */
public class DispositivoGPS {

    private String identificador;
    private boolean activo;
    private int frecuenciaReporteSegundos;
    @JsonIgnore
    private String claveHash;

    /** Guarda el hash de una clave nueva (la anterior deja de valer). */
    public void asignarClave(String clave) {
        this.claveHash = hash(clave);
    }

    public boolean tieneClave() {
        return claveHash != null;
    }

    /** Compara en tiempo constante: no revela por cuánto difiere una clave equivocada. */
    public boolean claveValida(String clave) {
        if (claveHash == null || clave == null || clave.isBlank()) return false;
        return MessageDigest.isEqual(claveHash.getBytes(StandardCharsets.UTF_8),
                hash(clave).getBytes(StandardCharsets.UTF_8));
    }

    /** Al reemplazar el dispositivo por uno con el mismo identificador, la clave sigue valiendo. */
    public void conservarClaveDe(DispositivoGPS anterior) {
        if (anterior != null && identificador != null && identificador.equals(anterior.identificador)) {
            this.claveHash = anterior.claveHash;
        }
    }

    private static String hash(String clave) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(clave.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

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
