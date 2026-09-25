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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PlanificacionService {

  // Donaciones originales de cada lote, para poder replanificar las sin asignar
  private final Map<String, List<DonacionLogisticaDTO>> donacionesPorRequest = new ConcurrentHashMap<>();

  private final PlanificadorRutas planificador;
  private final RutaRepository rutaRepository;
  private final CamionRepository camionRepository;
  private final PlanificacionRepository planificacionRepository;
  private final DonacionesClient donacionesClient;
  private final String callbackUrl;

  public PlanificacionService(PlanificadorRutas planificador,
                              RutaRepository rutaRepository,
                              CamionRepository camionRepository,
                              PlanificacionRepository planificacionRepository,
                              DonacionesClient donacionesClient,
                              @Value("${planificador.callback-url}") String callbackUrl) {
    this.planificador = planificador;
    this.rutaRepository = rutaRepository;
    this.camionRepository = camionRepository;
    this.planificacionRepository = planificacionRepository;
    this.donacionesClient = donacionesClient;
    this.callbackUrl = callbackUrl;
  }

  public List<String> planificarJornada(List<DonacionLogisticaDTO> donaciones, List<Camion> camionesDisponibles) {
    List<String> requestIds = new ArrayList<>();
    int limite = LotePlanificacion.LIMITE_ENTREGAS_PROVEEDOR;

    for (int desde = 0; desde < donaciones.size(); desde += limite) {
      int hasta = Math.min(desde + limite, donaciones.size());
      List<DonacionLogisticaDTO> donacionesLote =
          new ArrayList<>(donaciones.subList(desde, hasta));

      String requestId = UUID.randomUUID().toString();

      PlanificacionRutas planificacion = new PlanificacionRutas();
      planificacion.marcarSolicitada();
      planificacionRepository.save(planificacion);
      donacionesPorRequest.put(requestId, donacionesLote);

      LotePlanificacion lote =
          new LotePlanificacion(requestId, donacionesLote, camionesDisponibles);
      planificador.solicitarPlanificacion(requestId, lote, callbackUrl);

      requestIds.add(requestId);
    }

    return requestIds;
  }

  public void procesarResultadoExitoso(String requestId, WebhookData data) {
    PlanificacionRutas planificacion = obtenerPlanificacion(requestId);

    List<RutaReparto> rutasGeneradas = convertirRutas(data);
    List<DonacionLogisticaDTO> sinAsignar = obtenerDonacionesSinAsignar(requestId, data);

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

    donacionesPorRequest.remove(requestId);

    if (!sinAsignar.isEmpty()) {
      planificarJornada(sinAsignar, camionRepository.findAll());
    }
  }

  public void procesarResultadoFallido(String requestId, WebhookError error) {
    PlanificacionRutas planificacion = obtenerPlanificacion(requestId);
    planificacion.marcarFallida();
    planificacionRepository.save(planificacion);
    donacionesPorRequest.remove(requestId);
    System.err.println("Planificación fallida [" + requestId + "]: "
        + error.getCode() + " - " + error.getMessage());
  }

  public EstadoPlanificacion estadoDe(String requestId) {
    return obtenerPlanificacion(requestId).getEstado();
  }

  private PlanificacionRutas obtenerPlanificacion(String requestId) {
    return planificacionRepository.findById(requestId)
        .orElseThrow(() -> new IllegalArgumentException(
            "No se encontró planificación para requestId: " + requestId));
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

      camionRepository.findByPatente(rutaWebhook.getTruckId())
          .ifPresent(camion -> ruta.setCamionId(camion.getId()));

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

      rutas.add(rutaRepository.save(ruta));
    }

    return rutas;
  }

  private Entrega crearEntrega(WebhookStop stop) {
    Entrega entrega = new Entrega();
    entrega.setCodigoEntrega(stop.getDeliveryCode());
    entrega.setEstado(EstadoEntrega.PENDIENTE);
    return entrega;
  }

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