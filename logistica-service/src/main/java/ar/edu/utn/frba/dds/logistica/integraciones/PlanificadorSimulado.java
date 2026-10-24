package ar.edu.utn.frba.dds.logistica.integraciones;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookData;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookRoute;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookStop;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookUnassignedDelivery;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.LotePlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificadorRutas;
import ar.edu.utn.frba.dds.logistica.services.PlanificacionService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Planificador local para desarrollo y demo (planificador.modo=simulado). El proveedor real devuelve el resultado por
 * webhook, y en local no puede alcanzar http://localhost:8084; este arma el resultado en el momento y lo procesa por
 * el mismo camino que el webhook (PlanificacionService.procesarResultadoExitoso), así que rutas, estados y avisos se
 * comportan igual que con el proveedor.
 *
 * Reparte las entregas entre los camiones sin pasarse de su peso ni de su volumen (primero las más pesadas, cada una en
 * el primer camión donde entra) y ordena las paradas de cada camión por cercanía: desde el depósito, siempre a la más
 * próxima a la parada anterior. Lo que no entra en ningún camión queda sin asignar para la próxima planificación.
 */
@Service
@ConditionalOnProperty(name = "planificador.modo", havingValue = "simulado")
public class PlanificadorSimulado implements PlanificadorRutas {
    private static final Logger log = LoggerFactory.getLogger(PlanificadorSimulado.class);
    static final String SIN_CAPACIDAD = "SIN_CAPACIDAD";

    private final PlanificacionService planificacion;
    private final double depositoLatitud;
    private final double depositoLongitud;

    public PlanificadorSimulado(@Lazy PlanificacionService planificacion,
                                @Value("${planificador.warehouse.latitud}") double depositoLatitud,
                                @Value("${planificador.warehouse.longitud}") double depositoLongitud) {
        this.planificacion = planificacion;
        this.depositoLatitud = depositoLatitud;
        this.depositoLongitud = depositoLongitud;
    }

    @Override
    public void solicitarPlanificacion(String requestId, LotePlanificacion lote) {
        WebhookData resultado = planificar(lote.getDonaciones(), lote.getCamionesDisponibles());
        log.info("Planificación simulada [requestId={}]: {} rutas, {} entregas sin asignar", requestId,
                resultado.getRoutes().size(), resultado.getUnassignedDeliveries().size());
        planificacion.procesarResultadoExitoso(requestId, resultado);
    }

    WebhookData planificar(List<DonacionLogisticaDTO> entregas, List<Camion> camiones) {
        Map<Camion, Carga> cargas = new LinkedHashMap<>();
        camiones.stream().sorted(Comparator.comparing(Camion::getPatente)).forEach(c -> cargas.put(c, new Carga(c)));
        List<WebhookUnassignedDelivery> sinAsignar = new ArrayList<>();

        entregas.stream().sorted(Comparator.comparing(DonacionLogisticaDTO::getPesoTotalKg).reversed()).forEach(e -> {
            Carga destino = cargas.values().stream().filter(c -> c.entra(e)).findFirst().orElse(null);
            if (destino != null) {
                destino.agregar(e);
            } else {
                WebhookUnassignedDelivery afuera = new WebhookUnassignedDelivery();
                afuera.setDeliveryCode(e.getDonacionId());
                afuera.setReason(SIN_CAPACIDAD);
                sinAsignar.add(afuera);
            }
        });

        List<WebhookRoute> rutas = new ArrayList<>();
        for (Carga carga : cargas.values()) {
            if (carga.entregas.isEmpty()) continue;
            rutas.add(ruta(carga));
        }
        WebhookData data = new WebhookData();
        data.setRoutes(rutas);
        data.setUnassignedDeliveries(sinAsignar);
        return data;
    }

    /** Las paradas del camión, siempre a la más cercana a donde está (vecino más próximo desde el depósito). */
    private WebhookRoute ruta(Carga carga) {
        List<DonacionLogisticaDTO> pendientes = new ArrayList<>(carga.entregas);
        List<WebhookStop> paradas = new ArrayList<>();
        double lat = depositoLatitud;
        double lon = depositoLongitud;
        double distancia = 0;
        while (!pendientes.isEmpty()) {
            final double desdeLat = lat;
            final double desdeLon = lon;
            DonacionLogisticaDTO proxima = pendientes.stream()
                    .min(Comparator.comparingDouble(e -> km(desdeLat, desdeLon, e.getLatitudDestino(), e.getLongitudDestino())))
                    .orElseThrow();
            pendientes.remove(proxima);
            distancia += km(lat, lon, proxima.getLatitudDestino(), proxima.getLongitudDestino());
            lat = proxima.getLatitudDestino();
            lon = proxima.getLongitudDestino();
            WebhookStop parada = new WebhookStop();
            parada.setStopNumber(paradas.size() + 1);
            parada.setDeliveryCode(proxima.getDonacionId());
            paradas.add(parada);
        }
        WebhookRoute ruta = new WebhookRoute();
        ruta.setTruckId(carga.camion.getPatente());
        ruta.setStops(paradas);
        ruta.setTotalDistanceKm(Math.round(distancia * 10) / 10.0);
        return ruta;
    }

    /** Distancia en línea recta (haversine): alcanza para ordenar paradas dentro de una ciudad. */
    static double km(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLon / 2), 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Lo que ya lleva un camión, para no pasarse de su capacidad. */
    private static final class Carga {
        final Camion camion;
        final List<DonacionLogisticaDTO> entregas = new ArrayList<>();
        double peso;
        double volumen;

        Carga(Camion camion) { this.camion = camion; }

        boolean entra(DonacionLogisticaDTO e) {
            return peso + e.getPesoTotalKg() <= capacidad(camion.getCapacidadCarga())
                    && volumen + e.getVolumenTotalM3() <= capacidad(camion.getCapacidadVolumen());
        }

        void agregar(DonacionLogisticaDTO e) {
            entregas.add(e);
            peso += e.getPesoTotalKg();
            volumen += e.getVolumenTotalM3();
        }

        private static double capacidad(Double valor) { return valor == null ? 0 : valor; }
    }
}
