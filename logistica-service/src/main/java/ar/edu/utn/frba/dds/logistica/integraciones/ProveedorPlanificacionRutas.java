package ar.edu.utn.frba.dds.logistica.integraciones;

import ar.edu.utn.frba.dds.logistica.config.CredencialesPlanificador;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.DeliveryDTO;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.RespuestaPlanificacion;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.TimeWindow;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.TruckDTO;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.Warehouse;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.LotePlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificadorRutas;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** El proveedor externo real (planificador.modo=externo, el valor por defecto). Ver PlanificadorSimulado para local. */
@Service
@ConditionalOnProperty(name = "planificador.modo", havingValue = "externo", matchIfMissing = true)
public class ProveedorPlanificacionRutas implements PlanificadorRutas {

    private static final Logger log = LoggerFactory.getLogger(ProveedorPlanificacionRutas.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final ZoneId ZONA_OPERATIVA = ZoneId.of("America/Argentina/Buenos_Aires");
    // La API usa ISO-8601 en UTC con milisegundos (ej. 2026-03-18T08:00:00.000Z)
    private static final DateTimeFormatter FORMATO_API =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    private final RestClient restClient;
    private final CredencialesPlanificador credenciales;
    private final Warehouse warehouse;
    private final LocalTime ventanaInicio;
    private final LocalTime ventanaFin;

    public ProveedorPlanificacionRutas(CredencialesPlanificador credenciales,
                                        @Value("${planificador.base-url}") String baseUrl,
                                        @Value("${planificador.warehouse.latitud}") Double warehouseLatitud,
                                        @Value("${planificador.warehouse.longitud}") Double warehouseLongitud,
                                        @Value("${planificador.warehouse.direccion}") String warehouseDireccion,
                                        @Value("${planificador.ventana.inicio}") String ventanaInicio,
                                        @Value("${planificador.ventana.fin}") String ventanaFin) {
        this.credenciales = credenciales;
        this.warehouse = new Warehouse(warehouseLatitud, warehouseLongitud, warehouseDireccion);
        this.ventanaInicio = LocalTime.parse(ventanaInicio);
        this.ventanaFin = LocalTime.parse(ventanaFin);

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) TIMEOUT.toMillis());
        requestFactory.setReadTimeout((int) TIMEOUT.toMillis());
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public void solicitarPlanificacion(String requestId, LotePlanificacion lote) {
        if (!lote.respetaLimitesProveedor()) {
            throw new IllegalArgumentException("El lote no respeta los limites del proveedor externo");
        }

        SolicitudPlanificacion solicitud = construirSolicitud(requestId, lote);

        try {
            ResponseEntity<RespuestaPlanificacion> respuesta = restClient.post()
                    .uri("/api/v1/plan-route")
                    .headers(h -> h.setBearerAuth(credenciales.getApiKey()))
                    .body(solicitud)
                    .retrieve()
                    .toEntity(RespuestaPlanificacion.class);

            RespuestaPlanificacion cuerpo = respuesta.getBody();
            log.info("Planificación solicitada [requestId={}, http={}, status={}]",
                    requestId, respuesta.getStatusCode().value(),
                    cuerpo != null ? cuerpo.getStatus() : null);
        } catch (RestClientException e) {
            log.error("Error al solicitar planificación al proveedor externo [requestId={}]: {}",
                    requestId, e.getMessage());
            throw new IllegalStateException("No se pudo solicitar la planificación al proveedor externo", e);
        }
    }

    private SolicitudPlanificacion construirSolicitud(String requestId, LotePlanificacion lote) {
        LocalDate fechaOperativa = LocalDate.now(ZONA_OPERATIVA).plusDays(1);
        TimeWindow timeWindow = new TimeWindow(
                enUtc(fechaOperativa, ventanaInicio),
                enUtc(fechaOperativa, ventanaFin)
        );

        return new SolicitudPlanificacion(
                requestId,
                timeWindow,
                warehouse,
                lote.getDonaciones().stream().map(DeliveryDTO::crearDesde).toList(),
                lote.getCamionesDisponibles().stream().map(TruckDTO::crearDesde).toList()
        );
    }

    // La ventana se configura en hora local; la API la espera en ISO 8601 UTC
    private String enUtc(LocalDate fecha, LocalTime hora) {
        return FORMATO_API.format(fecha.atTime(hora).atZone(ZONA_OPERATIVA));
    }
}
