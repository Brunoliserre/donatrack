package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookData;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookError;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookRoute;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookStop;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookUnassignedDelivery;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.EstadoPlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.LotePlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificacionRutas;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificadorRutas;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.DestinoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.SeguimientoRuta;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Orquesta el ciclo de vida de la planificación de rutas:
 * <ul>
 *   <li>Particiona las donaciones en lotes que respetan el límite del proveedor
 *       (100 entregas por solicitud) y delega el envío en {@link PlanificadorRutas}.</li>
 *   <li>Guarda cada planificación en curso y las donaciones originales por
 *       {@code requestId} para poder asociar el callback y replanificar.</li>
 *   <li>Procesa el callback: registra las rutas generadas y, si el proveedor
 *       devolvió donaciones sin asignar, las vuelve a planificar.</li>
 * </ul>
 */
@Service
public class PlanificacionService {

  // Planificaciones en curso indexadas por requestId
  private final Map<String, PlanificacionRutas> planificacionesEnCurso = new ConcurrentHashMap<>();
  // Donaciones originales de cada lote, para poder replanificar las sin asignar
  private final Map<String, List<DonacionLogisticaDTO>> donacionesPorRequest = new ConcurrentHashMap<>();

  private final PlanificadorRutas planificador;
  private final RutaRepository rutaRepository;
  private final CamionRepository camionRepository;
  private final String callbackUrl;

  public PlanificacionService(PlanificadorRutas planificador,
                              RutaRepository rutaRepository,
                              CamionRepository camionRepository,
                              @Value("${planificador.callback-url}") String callbackUrl) {
    this.planificador = planificador;
    this.rutaRepository = rutaRepository;
    this.camionRepository = camionRepository;
    this.callbackUrl = callbackUrl;
  }

  /**
   * Punto de entrada de la planificación de una jornada: particiona las
   * donaciones en lotes de a lo sumo {@link LotePlanificacion#LIMITE_ENTREGAS_PROVEEDOR}
   * entregas y solicita una planificación por lote. Devuelve los {@code requestId}
   * generados (uno por lote).
   */
  public List<String> planificarJornada(List<DonacionLogisticaDTO> donaciones,
                                         List<Camion> camionesDisponibles) {
    List<String> requestIds = new ArrayList<>();
    int limite = LotePlanificacion.LIMITE_ENTREGAS_PROVEEDOR;

    for (int desde = 0; desde < donaciones.size(); desde += limite) {
      int hasta = Math.min(desde + limite, donaciones.size());
      List<DonacionLogisticaDTO> donacionesLote =
          new ArrayList<>(donaciones.subList(desde, hasta));

      String requestId = UUID.randomUUID().toString();

      PlanificacionRutas planificacion = new PlanificacionRutas();
      planificacion.marcarSolicitada();
      registrarPlanificacion(requestId, planificacion);
      donacionesPorRequest.put(requestId, donacionesLote);

      LotePlanificacion lote =
          new LotePlanificacion(requestId, donacionesLote, camionesDisponibles);
      planificador.solicitarPlanificacion(requestId, lote, callbackUrl);

      requestIds.add(requestId);
    }

    return requestIds;
  }

  /**
   * Procesa el callback exitoso del componente externo: convierte las rutas del
   * webhook a dominio y las persiste, y replanifica las donaciones sin asignar.
   */
  public void procesarResultadoExitoso(String requestId, WebhookData data) {
    PlanificacionRutas planificacion = obtenerPlanificacion(requestId);

    List<RutaReparto> rutasGeneradas = convertirRutas(data);
    List<DonacionLogisticaDTO> sinAsignar = obtenerDonacionesSinAsignar(requestId, data);

    planificacion.registrarResultado(rutasGeneradas, sinAsignar.size());

    // Cerrado el lote, ya no necesitamos guardar sus donaciones originales.
    donacionesPorRequest.remove(requestId);

    // Es responsabilidad del sistema volver a planificar las donaciones sin asignar.
    if (!sinAsignar.isEmpty()) {
      planificarJornada(sinAsignar, camionRepository.listarTodos());
    }
  }

  /**
   * Procesa el callback de fallo del componente externo.
   */
  public void procesarResultadoFallido(String requestId, WebhookError error) {
    PlanificacionRutas planificacion = obtenerPlanificacion(requestId);
    planificacion.marcarFallida();
    donacionesPorRequest.remove(requestId);
    System.err.println("Planificación fallida [" + requestId + "]: "
        + error.getCode() + " - " + error.getMessage());
  }

  public void registrarPlanificacion(String requestId, PlanificacionRutas planificacion) {
    planificacionesEnCurso.put(requestId, planificacion);
  }

  public EstadoPlanificacion estadoDe(String requestId) {
    return obtenerPlanificacion(requestId).getEstado();
  }

  private PlanificacionRutas obtenerPlanificacion(String requestId) {
    PlanificacionRutas planificacion = planificacionesEnCurso.get(requestId);
    if (planificacion == null) {
      throw new IllegalArgumentException("No se encontró planificación para requestId: " + requestId);
    }
    return planificacion;
  }

  private List<RutaReparto> convertirRutas(WebhookData data) {
    List<RutaReparto> rutas = new ArrayList<>();
    if (data == null || data.getRoutes() == null) {
      return rutas;
    }

    for (WebhookRoute rutaWebhook : data.getRoutes()) {
      RutaReparto ruta = new RutaReparto();
      ruta.setFechaOperativa(LocalDate.now().plusDays(1));
      ruta.setEstado(EstadoRuta.PLANIFICADA);
      ruta.setSeguimientoRuta(new SeguimientoRuta());

      // El truckId enviado al componente externo es la patente del camión.
      camionRepository.buscarPorPatente(rutaWebhook.getTruckId())
          .ifPresent(ruta::setCamion);

      if (rutaWebhook.getStops() != null) {
        for (WebhookStop stop : rutaWebhook.getStops()) {
          DestinoRuta destino = new DestinoRuta();
          if (stop.getStopNumber() != null) {
            destino.setOrden(stop.getStopNumber());
          }
          destino.agregarEntrega(crearEntrega(stop));
          ruta.agregarDestino(destino);
        }
      }

      rutas.add(rutaRepository.guardar(ruta));
    }

    return rutas;
  }

  private Entrega crearEntrega(WebhookStop stop) {
    Entrega entrega = new Entrega();
    entrega.setCodigoEntrega(stop.getDeliveryCode());
    entrega.setEstado(EstadoEntrega.PENDIENTE);
    return entrega;
  }

  /**
   * Reconstruye las donaciones que el proveedor no pudo asignar, buscando por
   * su {@code deliveryCode} (== donacionId) entre las donaciones originales del
   * lote guardadas para este {@code requestId}.
   */
  private List<DonacionLogisticaDTO> obtenerDonacionesSinAsignar(String requestId, WebhookData data) {
    List<DonacionLogisticaDTO> sinAsignar = new ArrayList<>();
    if (data == null || data.getUnassignedDeliveries() == null) {
      return sinAsignar;
    }

    Map<String, DonacionLogisticaDTO> porCodigo = new LinkedHashMap<>();
    for (DonacionLogisticaDTO donacion : donacionesPorRequest.getOrDefault(requestId, List.of())) {
      porCodigo.put(donacion.getDonacionId(), donacion);
    }

    for (WebhookUnassignedDelivery noAsignada : data.getUnassignedDeliveries()) {
      DonacionLogisticaDTO donacion = porCodigo.get(noAsignada.getDeliveryCode());
      if (donacion != null) {
        sinAsignar.add(donacion);
      }
    }

    return sinAsignar;
  }
}
