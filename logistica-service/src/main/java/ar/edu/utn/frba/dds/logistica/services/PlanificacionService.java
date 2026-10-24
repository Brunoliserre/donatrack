package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookData;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookError;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookRoute;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookStop;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookUnassignedDelivery;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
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
import ar.edu.utn.frba.dds.logistica.repositories.PlanificacionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PlanificacionService {

  private static final Logger log = LoggerFactory.getLogger(PlanificacionService.class);

  private final PlanificadorRutas planificador;
  private final RutaRepository rutaRepository;
  private final CamionRepository camionRepository;
  private final PlanificacionRepository planificacionRepository;
  private final DonacionesClient donacionesClient;

  public PlanificacionService(PlanificadorRutas planificador,
                              RutaRepository rutaRepository,
                              CamionRepository camionRepository,
                              PlanificacionRepository planificacionRepository,
                              DonacionesClient donacionesClient) {
    this.planificador = planificador;
    this.rutaRepository = rutaRepository;
    this.camionRepository = camionRepository;
    this.planificacionRepository = planificacionRepository;
    this.donacionesClient = donacionesClient;
  }

  public List<String> planificarJornada(List<DonacionLogisticaDTO> donaciones, List<Camion> camionesDisponibles) {
    List<String> requestIds = new ArrayList<>();
    int limite = LotePlanificacion.LIMITE_ENTREGAS_PROVEEDOR;

    for (int desde = 0; desde < donaciones.size(); desde += limite) {
      int hasta = Math.min(desde + limite, donaciones.size());
      List<DonacionLogisticaDTO> donacionesLote =
          new ArrayList<>(donaciones.subList(desde, hasta));

      String requestId = UUID.randomUUID().toString();

      // Se persiste antes de enviar para que el webhook siempre encuentre la planificación
      PlanificacionRutas planificacion =
          new PlanificacionRutas(requestId, LocalDate.now().plusDays(1), donacionesLote);
      planificacionRepository.save(planificacion);

      LotePlanificacion lote =
          new LotePlanificacion(requestId, donacionesLote, camionesDisponibles);
      try {
        planificador.solicitarPlanificacion(requestId, lote);
      } catch (RuntimeException e) {
        // Si el proveedor no la recibió, nunca va a llegar un webhook para esta solicitud
        planificacion.marcarFallida();
        planificacionRepository.save(planificacion);
        throw e;
      }

      requestIds.add(requestId);
    }

    return requestIds;
  }

  public void procesarResultadoExitoso(String requestId, WebhookData data) {
    PlanificacionRutas planificacion = obtenerPlanificacion(requestId);
    if (!planificacion.estaPendienteDeResultado()) {
      log.warn("Resultado duplicado ignorado para planificación [{}] en estado {}",
          requestId, planificacion.getEstado());
      return;
    }

    List<RutaReparto> rutasGeneradas = convertirRutas(data, planificacion);
    List<DonacionLogisticaDTO> sinAsignar = obtenerDonacionesSinAsignar(planificacion, data);

    List<String> rutaIds = rutasGeneradas.stream()
        .map(RutaReparto::getId)
        .toList();
    List<String> sinAsignarIds = sinAsignar.stream()
        .map(DonacionLogisticaDTO::getDonacionId)
        .toList();

    planificacion.registrarResultado(rutaIds, sinAsignarIds);
    planificacionRepository.save(planificacion);

    rutasGeneradas.forEach(ruta ->
        ruta.obtenerEntregas().forEach(entrega ->
            donacionesClient.marcarListaParaEntregar(entrega.getCodigoEntrega())
        )
    );

    // Lo que no entró queda en "Asignación realizada" y lo toma la próxima planificación (la de las 3:00 o
    // "Planificar ahora"). Pedirlo de nuevo en el acto, con los mismos camiones, volvía a quedar afuera: un bucle.
    if (!sinAsignar.isEmpty()) {
      log.info("Planificación [{}]: {} donaciones sin asignar quedan para la próxima planificación",
          requestId, sinAsignar.size());
    }
  }

  public void procesarResultadoFallido(String requestId, WebhookError error) {
    PlanificacionRutas planificacion = obtenerPlanificacion(requestId);
    if (!planificacion.estaPendienteDeResultado()) {
      log.warn("Resultado duplicado ignorado para planificación [{}] en estado {}",
          requestId, planificacion.getEstado());
      return;
    }
    planificacion.marcarFallida();
    planificacionRepository.save(planificacion);
    log.error("Planificación fallida [{}]: {} - {}", requestId,
        error != null ? error.getCode() : null, error != null ? error.getMessage() : null);
  }

  public EstadoPlanificacion estadoDe(String requestId) {
    return obtenerPlanificacion(requestId).getEstado();
  }

  private PlanificacionRutas obtenerPlanificacion(String requestId) {
    return planificacionRepository.findById(requestId)
        .orElseThrow(() -> new IllegalArgumentException(
            "No se encontró planificación para requestId: " + requestId));
  }

  private List<RutaReparto> convertirRutas(WebhookData data, PlanificacionRutas planificacion) {
    List<RutaReparto> rutas = new ArrayList<>();
    if (data == null || data.getRoutes() == null) {
      return rutas;
    }

    LocalDate fechaOperativa = planificacion.getFechaOperativa();
    Map<String, DonacionLogisticaDTO> donacionesPorId = new LinkedHashMap<>();
    for (DonacionLogisticaDTO donacion : planificacion.getDonacionesSolicitadas()) {
      donacionesPorId.put(donacion.getDonacionId(), donacion);
    }

    for (WebhookRoute rutaWebhook : data.getRoutes()) {
      RutaReparto ruta = new RutaReparto();
      ruta.setFechaOperativa(fechaOperativa);
      ruta.setEstado(EstadoRuta.PLANIFICADA);
      ruta.setSeguimientoRuta(new SeguimientoRuta());

      camionRepository.findByPatente(rutaWebhook.getTruckId())
          .ifPresent(camion -> ruta.setCamionId(camion.getId()));

      if (rutaWebhook.getStops() != null) {
        for (WebhookStop stop : rutaWebhook.getStops()) {
          DestinoRuta destino = new DestinoRuta();
          if (stop.getStopNumber() != null) {
            destino.setOrden(stop.getStopNumber());
          }
          destino.agregarEntrega(
              crearEntrega(stop, donacionesPorId.get(stop.getDeliveryCode()), fechaOperativa));
          ruta.agregarDestino(destino);
        }
      }

      rutas.add(rutaRepository.save(ruta));
    }

    return rutas;
  }

  // El webhook solo informa el deliveryCode (= donacionId). El resto de los datos de la entrega
  // sale de la donación solicitada. El id es necesario para poder confirmarla o informarla luego.
  private Entrega crearEntrega(WebhookStop stop, DonacionLogisticaDTO donacion, LocalDate fechaOperativa) {
    Entrega entrega = new Entrega();
    entrega.setId(UUID.randomUUID().toString());
    entrega.setCodigoEntrega(stop.getDeliveryCode());
    entrega.setEstado(EstadoEntrega.PENDIENTE);
    entrega.setFechaProgramada(fechaOperativa);
    if (donacion != null) {
      entrega.setDonacionId(donacion.getDonacionId());
      entrega.setEntidadBeneficiariaId(donacion.getEntidadBeneficiariaId());
      entrega.setEntidadBeneficiariaNombre(donacion.getNombreBeneficiaria());
      entrega.setDireccionDestino(donacion.getDireccionDestino());
    } else {
      log.warn("El webhook devolvió un deliveryCode que no se solicitó: {}", stop.getDeliveryCode());
    }
    return entrega;
  }

  private List<DonacionLogisticaDTO> obtenerDonacionesSinAsignar(PlanificacionRutas planificacion,
                                                                WebhookData data) {
    List<DonacionLogisticaDTO> sinAsignar = new ArrayList<>();
    if (data == null || data.getUnassignedDeliveries() == null) {
      return sinAsignar;
    }

    Map<String, DonacionLogisticaDTO> porCodigo = new LinkedHashMap<>();
    for (DonacionLogisticaDTO donacion : planificacion.getDonacionesSolicitadas()) {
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