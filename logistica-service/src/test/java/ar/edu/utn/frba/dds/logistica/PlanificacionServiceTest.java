package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookData;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookRoute;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookStop;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificadorRutas;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.PlanificacionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.PlanificacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanificacionServiceTest {

    @Mock PlanificadorRutas planificador;
    @Mock RutaRepository rutaRepository;
    @Mock CamionRepository camionRepository;
    @Mock PlanificacionRepository planificacionRepository;
    @Mock DonacionesClient donacionesClient;

    PlanificacionService planificacionService;

    @BeforeEach
    void setUp() {
        planificacionService = new PlanificacionService(
            planificador, rutaRepository, camionRepository,
            planificacionRepository, donacionesClient, "http://test/webhook"
        );
    }

    private String lanzarPlanificacion(List<DonacionLogisticaDTO> donaciones) {
        String[] capturedId = {null};
        doAnswer(inv -> {
            capturedId[0] = inv.getArgument(0);
            return null;
        }).when(planificador).solicitarPlanificacion(anyString(), any(), anyString());

        when(planificacionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        planificacionService.planificarJornada(donaciones, List.of(new Camion()));
        return capturedId[0];
    }

    private DonacionLogisticaDTO donacionDeTest(String id) {
        return new DonacionLogisticaDTO(id, "Calle Falsa 123", -34.6, -58.3, 0.0, 0.0, "Entidad Test", "eb-1");
    }

    private WebhookData webhookConStop(String truckId, String deliveryCode) {
        WebhookStop stop = new WebhookStop();
        stop.setDeliveryCode(deliveryCode);
        stop.setStopNumber(1);

        WebhookRoute route = new WebhookRoute();
        route.setTruckId(truckId);
        route.setStops(List.of(stop));

        WebhookData data = new WebhookData();
        data.setRoutes(List.of(route));
        data.setUnassignedDeliveries(List.of());
        return data;
    }

    @Test
    @DisplayName("procesarResultadoExitoso - marca lista-para-entregar por cada stop del webhook")
    void procesarResultadoExitoso_marcaListaParaEntregarPorCadaStopDelWebhook() {
        String requestId = lanzarPlanificacion(List.of(donacionDeTest("don-1")));

        when(camionRepository.findByPatente(anyString())).thenReturn(Optional.empty());
        when(rutaRepository.save(any())).thenAnswer(inv -> {
            RutaReparto r = inv.getArgument(0);
            if (r.getId() == null) r.setId("ruta-gen-1");
            return r;
        });
        when(planificacionRepository.findById(requestId)).thenReturn(
            Optional.of(new ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificacionRutas()));

        planificacionService.procesarResultadoExitoso(requestId, webhookConStop("ABC-123", "don-1"));

        verify(donacionesClient).marcarListaParaEntregar("don-1");
    }

    @Test
    @DisplayName("procesarResultadoExitoso - no llama a donaciones-service si webhook sin rutas")
    void procesarResultadoExitoso_noLlamaDonacionesClientSiWebhookNoTieneRutas() {
        String requestId = lanzarPlanificacion(List.of(donacionDeTest("don-1")));

        when(planificacionRepository.findById(requestId)).thenReturn(
            Optional.of(new ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificacionRutas()));

        WebhookData data = new WebhookData();
        data.setRoutes(List.of());
        data.setUnassignedDeliveries(List.of());

        planificacionService.procesarResultadoExitoso(requestId, data);

        verify(donacionesClient, never()).marcarListaParaEntregar(any());
    }

    @Test
    @DisplayName("planificarJornada - delega la solicitud al proveedor externo")
    void planificarJornada_lanzaPlanificacionAlProveedorPorCadaLote() {
        when(planificacionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        List<DonacionLogisticaDTO> donaciones = List.of(
            donacionDeTest("don-1"),
            donacionDeTest("don-2")
        );

        planificacionService.planificarJornada(donaciones, List.of(new Camion()));

        verify(planificador).solicitarPlanificacion(anyString(), any(), anyString());
    }
}