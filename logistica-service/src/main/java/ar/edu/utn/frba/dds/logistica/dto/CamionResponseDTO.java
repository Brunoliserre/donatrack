package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Un camión. Del GPS se informa el identificador y si tiene clave; la clave en sí solo viene en
 * {@code claveDispositivo} en la respuesta que la acaba de generar (y nunca más).
 */
public record CamionResponseDTO(
        String id,
        String patente,
        Double capacidadVolumen,
        Double altura,
        Double capacidadCarga,
        String identificadorGps,
        boolean gpsConClave,
        @JsonInclude(JsonInclude.Include.NON_NULL) String claveDispositivo
) {
    public static CamionResponseDTO desde(Camion camion) {
        return desde(camion, null);
    }

    public static CamionResponseDTO desde(Camion camion, String claveNueva) {
        var gps = camion.getDispositivoGPS();
        return new CamionResponseDTO(
                camion.getId(),
                camion.getPatente(),
                camion.getCapacidadVolumen(),
                camion.getAltura(),
                camion.getCapacidadCarga(),
                gps != null ? gps.getIdentificador() : null,
                gps != null && gps.tieneClave(),
                claveNueva
        );
    }
}
