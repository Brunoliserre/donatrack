package ar.edu.utn.frba.dds.logistica.validaciones;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;

public class ValidadorCamion {

  public static void validarCreacion(Camion camion) {
    validarPatente(camion.getPatente());
    validarCapacidades(camion);
    validarGPS(camion);
  }

  public static void validarActualizacion(Camion camion) {
    validarPatente(camion.getPatente());
    validarCapacidades(camion);
    validarGPS(camion);
  }

  private static void validarPatente(String patente) {
    if (patente == null || patente.isBlank()) {
      throw new IllegalArgumentException("La patente es obligatoria");
    }
    String limpia = patente.replaceAll("[\\s-]", "");
    if (limpia.length() < 6 || limpia.length() > 7) {
      throw new IllegalArgumentException("La patente debe tener 6 o 7 caracteres alfanuméricos");
    }
  }

  private static void validarCapacidades(Camion camion) {
    if (camion.getCapacidadVolumen() == null || camion.getCapacidadVolumen() <= 0) {
      throw new IllegalArgumentException("La capacidad de volumen debe ser mayor a 0");
    }
    if (camion.getCapacidadCarga() == null || camion.getCapacidadCarga() <= 0) {
      throw new IllegalArgumentException("La capacidad de carga debe ser mayor a 0");
    }
    if (camion.getAltura() == null || camion.getAltura() <= 0) {
      throw new IllegalArgumentException("La altura debe ser mayor a 0");
    }
  }

  private static void validarGPS(Camion camion) {
    if (camion.getDispositivoGPS() != null) {
      var gps = camion.getDispositivoGPS();
      if (gps.getIdentificador() == null || gps.getIdentificador().isBlank()) {
        throw new IllegalArgumentException("El identificador del dispositivo GPS es obligatorio");
      }
      if (gps.getFrecuenciaReporteSegundos() <= 0) {
        throw new IllegalArgumentException("La frecuencia de reporte GPS debe ser mayor a 0");
      }
    }
  }
}