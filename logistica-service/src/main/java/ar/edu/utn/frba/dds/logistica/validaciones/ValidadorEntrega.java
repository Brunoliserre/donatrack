package ar.edu.utn.frba.dds.logistica.validaciones;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;

import java.util.Map;
import java.util.Set;

public class ValidadorEntrega {

  // Transiciones válidas: estado actual → estados a los que puede pasar
  private static final Map<EstadoEntrega, Set<EstadoEntrega>> TRANSICIONES_VALIDAS = Map.of(
      EstadoEntrega.PENDIENTE, Set.of(EstadoEntrega.EN_TRASLADO),
      EstadoEntrega.EN_TRASLADO, Set.of(EstadoEntrega.CONFIRMACION_PENDIENTE, EstadoEntrega.NO_RECIBIDA, EstadoEntrega.NO_SATISFACTORIA),
      EstadoEntrega.CONFIRMACION_PENDIENTE, Set.of(EstadoEntrega.ENTREGADA),
      EstadoEntrega.NO_RECIBIDA, Set.of(EstadoEntrega.PENDIENTE),
      EstadoEntrega.NO_SATISFACTORIA, Set.of(EstadoEntrega.PENDIENTE),
      EstadoEntrega.ENTREGADA, Set.of()
  );

  public static void validarTransicion(Entrega entrega, EstadoEntrega nuevoEstado) {
    EstadoEntrega estadoActual = entrega.getEstado();
    // Map.of no admite claves nulas: sin este control, una entrega sin estado daba NullPointerException.
    if (estadoActual == null) {
      throw new IllegalStateException("La entrega no tiene estado; no se puede pasar a " + nuevoEstado);
    }

    Set<EstadoEntrega> permitidos = TRANSICIONES_VALIDAS.getOrDefault(estadoActual, Set.of());

    if (!permitidos.contains(nuevoEstado)) {
      throw new IllegalStateException(
          "No se puede pasar de " + estadoActual + " a " + nuevoEstado
              + ". Transiciones válidas desde " + estadoActual + ": " + permitidos);
    }
  }

  public static void validarConfirmacionRecepcion(Entrega entrega) {
    validarTransicion(entrega, EstadoEntrega.CONFIRMACION_PENDIENTE);
  }

  public static void validarInformarNoRecibida(Entrega entrega, String motivo) {
    validarTransicion(entrega, EstadoEntrega.NO_RECIBIDA);
    validarMotivo(motivo);
  }

  public static void validarRegistrarNoSatisfactoria(Entrega entrega, String motivo) {
    validarTransicion(entrega, EstadoEntrega.NO_SATISFACTORIA);
    validarMotivo(motivo);
  }

  public static void validarVolverAPendiente(Entrega entrega) {
    validarTransicion(entrega, EstadoEntrega.PENDIENTE);
  }

  public static void validarRevisionAdmin(Entrega entrega) {
    EstadoEntrega estado = entrega.getEstado();
    if (estado != EstadoEntrega.NO_RECIBIDA && estado != EstadoEntrega.NO_SATISFACTORIA) {
      throw new IllegalStateException(
          "Solo se pueden revisar entregas en estado NO_RECIBIDA o NO_SATISFACTORIA. Estado actual: " + estado);
    }
  }

  private static void validarMotivo(String motivo) {
    if (motivo == null || motivo.isBlank()) {
      throw new IllegalArgumentException("El motivo es obligatorio");
    }
  }
}
