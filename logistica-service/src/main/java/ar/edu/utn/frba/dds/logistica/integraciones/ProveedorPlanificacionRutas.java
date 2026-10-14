package ar.edu.utn.frba.dds.logistica.integraciones;

import ar.edu.utn.frba.dds.logistica.config.CredencialesPlanificador;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.DeliveryDTO;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.SolicitudPlanificacion;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.TimeWindow;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.TruckDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.LotePlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificadorRutas;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.LocalDate;

@Service
public class ProveedorPlanificacionRutas implements PlanificadorRutas {

    private static final Logger log = LoggerFactory.getLogger(ProveedorPlanificacionRutas.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final RestClient restClient;
    private final CredencialesPlanificador credenciales;
    private final Double warehouseLatitud;
    private final Double warehouseLongitud;
    private final String ventanaInicio;
    private final String ventanaFin;

    public ProveedorPlanificacionRutas(CredencialesPlanificador credenciales,
                                        @Value("${planificador.base-url}") String baseUrl,
                                        @Value("${planificador.warehouse.latitud}") Double warehouseLatitud,
                                        @Value("${planificador.warehouse.longitud}") Double warehouseLongitud,
                                        @Value("${planificador.ventana.inicio}") String ventanaInicio,
                                        @Value("${planificador.ventana.fin}") String ventanaFin) {
        this.credenciales = credenciales;
        this.warehouseLatitud = warehouseLatitud;
        this.warehouseLongitud = warehouseLongitud;
        this.ventanaInicio = ventanaInicio;
        this.ventanaFin = ventanaFin;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) TIMEOUT.toMillis());
        requestFactory.setReadTimeout((int) TIMEOUT.toMillis());
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public void solicitarPlanificacion(String requestId, LotePlanificacion lote, String callbackUrl) {
        if (!lote.respetaLimitesProveedor()) {
            throw new IllegalArgumentException("El lote no respeta los limites del proveedor externo");
        }

        SolicitudPlanificacion solicitud = construirSolicitud(requestId, lote, callbackUrl);

        try {
            restClient.post()
                    .uri("/api/v1/plan-route")
                    .header("X-Api-Key", credenciales.getApiKey())
                    .body(solicitud)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.error("Error al solicitar planificación al proveedor externo [requestId={}]: {}",
                    requestId, e.getMessage());
            throw new IllegalStateException("No se pudo solicitar la planificación al proveedor externo", e);
        }
    }

    private SolicitudPlanificacion construirSolicitud(String requestId, LotePlanificacion lote, String callbackUrl) {
        String fechaOperativa = LocalDate.now().plusDays(1).toString();
        TimeWindow timeWindow = new TimeWindow(
                fechaOperativa + "T" + ventanaInicio + ":00",
                fechaOperativa + "T" + ventanaFin + ":00"
        );

        return new SolicitudPlanificacion(
                requestId,
                timeWindow,
                warehouseLatitud,
                warehouseLongitud,
                lote.getDonaciones().stream().map(DeliveryDTO::crearDesde).toList(),
                lote.getCamionesDisponibles().stream().map(TruckDTO::crearDesde).toList(),
                callbackUrl
        );
    }
}
