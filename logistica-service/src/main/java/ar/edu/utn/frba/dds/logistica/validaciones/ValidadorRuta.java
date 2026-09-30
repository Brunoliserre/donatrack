package ar.edu.utn.frba.dds.logistica.validaciones;

import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;

public class ValidadorRuta {

  public static void validarInicioRuta(RutaReparto ruta, String identificadorChofer) {
    if (ruta.getEstado() != EstadoRuta.PLANIFICADA) {
      throw new IllegalStateException(
          "Solo se pueden iniciar rutas en estado PLANIFICADA. Estado actual: " + ruta.getEstado());
    }
    if (identificadorChofer == null || identificadorChofer.isBlank()) {
      throw new IllegalArgumentException("El identificador del chofer es obligatorio para iniciar la ruta");
    }
    if (ruta.getCamionId() == null || ruta.getCamionId().isBlank()) {
      throw new IllegalStateException("La ruta no tiene un camión asignado");
    }
    if (ruta.getDestinos() == null || ruta.getDestinos().isEmpty()) {
      throw new IllegalStateException("La ruta no tiene destinos asignados");
    }
  }

  public static void validarEliminacion(RutaReparto ruta) {
    if (ruta.getEstado() == EstadoRuta.INICIADA) {
      throw new IllegalStateException(
          "No se puede eliminar una ruta en estado INICIADA. Debe finalizarla primero");
    }
  }
}