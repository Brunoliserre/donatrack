package ar.edu.utn.frba.dds.logistica.validaciones;

import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.DispositivoGPS;
import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.ReporteUbicacion;

public class ValidadorGps {

  public static void validarReporte(ReporteUbicacion reporte) {
    if (reporte.getIdentificadorDispositivo() == null || reporte.getIdentificadorDispositivo().isBlank()) {
      throw new IllegalArgumentException("El identificador del dispositivo GPS es obligatorio");
    }
    if (!reporte.tieneCoordenadasValidas()) {
      throw new IllegalArgumentException("El reporte GPS contiene coordenadas invalidas");
    }
    if (!reporte.esReciente()) {
      throw new IllegalArgumentException("El reporte GPS no es reciente");
    }
  }

  public static void validarDispositivo(DispositivoGPS dispositivo, ReporteUbicacion reporte) {
    if (dispositivo == null) return;
    if (!dispositivo.estaActivo()) {
      throw new IllegalArgumentException("El dispositivo GPS del camion no esta activo");
    }
    if (!dispositivo.correspondeA(reporte)) {
      throw new IllegalArgumentException("El reporte GPS no corresponde al camion de la ruta");
    }
  }
}