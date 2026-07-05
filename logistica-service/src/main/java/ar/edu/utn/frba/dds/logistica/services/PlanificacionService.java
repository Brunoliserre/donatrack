package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookData;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookError;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificacionRutas;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.EstadoPlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.models.entities.donaciones.Donacion;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PlanificacionService {

  // Guarda las planificaciones en curso por requestId
  private final Map<String, PlanificacionRutas> planificacionesEnCurso = new HashMap<>();

  /**
   * Procesa el callback exitoso del componente externo.
   * Convierte los DTOs del webhook a objetos de dominio
   * y registra el resultado en la planificación correspondiente.
   */
  public void procesarResultadoExitoso(String requestId, WebhookData data) {
    PlanificacionRutas planificacion = obtenerPlanificacion(requestId);

    // Convertir rutas del webhook a objetos de dominio
    List<RutaReparto> rutasGeneradas = convertirRutas(data);

    // Obtener donaciones sin asignar
    List<Donacion> sinAsignar = obtenerDonacionesSinAsignar(data);

    // Registrar resultado en la planificación
    planificacion.registrarResultado(rutasGeneradas, sinAsignar);

    // Si quedan donaciones sin asignar, replanificar
    if (planificacion.requiereReplanificacion()) {
      // TODO: disparar replanificación con las donaciones pendientes
    }
  }

  /**
   * Procesa el callback de fallo del componente externo.
   */
  public void procesarResultadoFallido(String requestId, WebhookError error) {
    PlanificacionRutas planificacion = obtenerPlanificacion(requestId);
    // TODO: marcar planificación como fallida y loguear el error
    System.err.println("Planificación fallida [" + requestId + "]: "
        + error.getCode() + " - " + error.getMessage());
  }

  /**
   * Registra una nueva planificación en curso.
   */
  public void registrarPlanificacion(String requestId, PlanificacionRutas planificacion) {
    planificacionesEnCurso.put(requestId, planificacion);
  }

  private PlanificacionRutas obtenerPlanificacion(String requestId) {
    PlanificacionRutas planificacion = planificacionesEnCurso.get(requestId);
    if (planificacion == null) {
      throw new IllegalArgumentException("No se encontró planificación para requestId: " + requestId);
    }
    return planificacion;
  }

  private List<RutaReparto> convertirRutas(WebhookData data) {
    // TODO: convertir WebhookRoute a RutaReparto con sus destinos y entregas
    return new ArrayList<>();
  }

  private List<Donacion> obtenerDonacionesSinAsignar(WebhookData data) {
    // TODO: buscar donaciones por deliveryCode
    return new ArrayList<>();
  }
}