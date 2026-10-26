package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookData;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookRoute;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookStop;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.EstadoPlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificacionRutas;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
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
            planificacionRepository, donacionesClient
        );
    }

    private String lanzarPlanificacion(List<DonacionLogisticaDTO> donaciones) {
        String[] capturedId = {null};
        doAnswer(inv -> {
            capturedId[0] = inv.getArgument(0);
            return null;
        }).when(planificador).solicitarPlanificacion(anyString(), any());

        when(planificacionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        planificacionService.planificarJornada(donaciones, List.of(new Camion()));
        return capturedId[0];
    }

    private PlanificacionRutas planificacionSolicitada(String requestId) {
        return new PlanificacionRutas(requestId, LocalDate.now().plusDays(1), List.of(donacionDeTest("don-1")));
    }

    private DonacionLogisticaDTO donacionDeTest(String id) {
        return new DonacionLogisticaDTO(id, "Calle Falsa 123", -34.6, -58.3, 0.0, 0.0, "Entidad Test", "eb-1");
    }

    private Camion camionDeTest() {
        Camion camion = new Camion();
        camion.setId("camion-1");
        camion.setPatente("ABC-123");
        return camion;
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

        when(camionRepository.findByPatente("ABC-123")).thenReturn(Optional.of(camionDeTest()));
        when(rutaRepository.save(any())).thenAnswer(inv -> {
            RutaReparto r = inv.getArgument(0);
            if (r.getId() == null) r.setId("ruta-gen-1");
            return r;
        });
        when(planificacionRepository.findById(requestId)).thenReturn(
            Optional.of(planificacionSolicitada(requestId)));

        planificacionService.procesarResultadoExitoso(requestId, webhookConStop("ABC-123", "don-1"));

        verify(donacionesClient).marcarListaParaEntregar("don-1");
    }

    @Test
    @DisplayName("procesarResultadoExitoso - las entregas generadas tienen id y los datos de la donación solicitada")
    void procesarResultadoExitoso_completaLaEntregaConLosDatosDeLaDonacion() {
        String requestId = lanzarPlanificacion(List.of(donacionDeTest("don-1")));

        when(camionRepository.findByPatente("ABC-123")).thenReturn(Optional.of(camionDeTest()));
        List<RutaReparto> guardadas = new java.util.ArrayList<>();
        when(rutaRepository.save(any())).thenAnswer(inv -> {
            RutaReparto r = inv.getArgument(0);
            if (r.getId() == null) r.setId("ruta-gen-1");
            guardadas.add(r);
            return r;
        });
        PlanificacionRutas planificacion = planificacionSolicitada(requestId);
        when(planificacionRepository.findById(requestId)).thenReturn(Optional.of(planificacion));

        planificacionService.procesarResultadoExitoso(requestId, webhookConStop("ABC-123", "don-1"));

        Entrega entrega = guardadas.get(0).obtenerEntregas().get(0);
        assertNotNull(entrega.getId());
        assertEquals("don-1", entrega.getCodigoEntrega());
        assertEquals("don-1", entrega.getDonacionId());
        assertEquals("eb-1", entrega.getEntidadBeneficiariaId());
        assertEquals("Entidad Test", entrega.getEntidadBeneficiariaNombre());
        assertEquals("Calle Falsa 123", entrega.getDireccionDestino());
        assertEquals(planificacion.getFechaOperativa(), entrega.getFechaProgramada());
        assertTrue(guardadas.get(0).buscarEntrega(entrega.getId()).isPresent());
    }

    @Test
    @DisplayName("procesarResultadoExitoso - rechaza un webhook que no informa las donaciones solicitadas")
    void procesarResultadoExitoso_rechazaWebhookIncompleto() {
        String requestId = lanzarPlanificacion(List.of(donacionDeTest("don-1")));

        when(planificacionRepository.findById(requestId)).thenReturn(
            Optional.of(planificacionSolicitada(requestId)));

        WebhookData data = new WebhookData();
        data.setRoutes(List.of());
        data.setUnassignedDeliveries(List.of());

        assertThrows(IllegalArgumentException.class,
            () -> planificacionService.procesarResultadoExitoso(requestId, data));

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

        verify(planificador).solicitarPlanificacion(anyString(), any());
    }

    @Test
    @DisplayName("planificarJornada - envía sólo el primer lote y deja los siguientes pendientes")
    void planificarJornada_enviaLotesDeFormaSecuencial() {
        when(planificacionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        List<DonacionLogisticaDTO> donaciones = java.util.stream.IntStream.range(0, 101)
            .mapToObj(i -> donacionDeTest("don-" + i)).toList();

        planificacionService.planificarJornada(donaciones, List.of(camionDeTest()));

        verify(planificador).solicitarPlanificacion(anyString(), any());
        verify(planificacionRepository, atLeastOnce()).save(argThat(p ->
            p.getEstado() == EstadoPlanificacion.PENDIENTE && p.getDonacionesSolicitadas().size() == 1));
    }

    @Test
    @DisplayName("planificarJornada - persiste la planificación con el requestId enviado al proveedor")
    void planificarJornada_persisteLaPlanificacionConElRequestId() {
        String requestId = lanzarPlanificacion(List.of(donacionDeTest("don-1")));

        verify(planificacionRepository, atLeastOnce()).save(argThat(p ->
            requestId.equals(p.getId()) && p.getDonacionesSolicitadas().size() == 1));
    }

    @Test
    @DisplayName("planificarJornada - marca la planificación como fallida si el proveedor no la recibe")
    void planificarJornada_marcaFallidaSiElProveedorFalla() {
        when(planificacionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        doThrow(new IllegalStateException("proveedor caído"))
            .when(planificador).solicitarPlanificacion(anyString(), any());

        assertThrows(IllegalStateException.class, () ->
            planificacionService.planificarJornada(List.of(donacionDeTest("don-1")), List.of(new Camion())));

        verify(planificacionRepository, atLeastOnce()).save(argThat(p ->
            p.getEstado() == EstadoPlanificacion.FALLIDA));
    }

    @Test
    @DisplayName("procesarResultadoExitoso - ignora un webhook repetido para una planificación ya resuelta")
    void procesarResultadoExitoso_ignoraWebhookDuplicado() {
        PlanificacionRutas resuelta = planificacionSolicitada("req-1");
        resuelta.registrarResultado(List.of("ruta-1"), List.of());
        when(planificacionRepository.findById("req-1")).thenReturn(Optional.of(resuelta));

        planificacionService.procesarResultadoExitoso("req-1", webhookConStop("ABC-123", "don-1"));

        verify(rutaRepository, never()).save(any());
        verify(donacionesClient, never()).marcarListaParaEntregar(any());
    }
}
