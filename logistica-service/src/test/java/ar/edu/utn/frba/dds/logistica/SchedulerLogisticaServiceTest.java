package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.PlanificacionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.EstadoPlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificacionRutas;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.services.PlanificacionService;
import ar.edu.utn.frba.dds.logistica.services.SchedulerLogisticaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchedulerLogisticaServiceTest {

    @Mock
    DonacionesClient donacionesClient;
    @Mock
    PlanificacionService planificacionService;
    @Mock
    CamionRepository camionRepository;
    @Mock
    PlanificacionRepository planificacionRepository;
    @Mock
    RutaRepository rutaRepository;
    @InjectMocks
    SchedulerLogisticaService scheduler;

    private DonacionLogisticaDTO donacionDeTest(String id) {
        return new DonacionLogisticaDTO(id, "Calle Falsa 123", -34.6, -58.3, 0.0, 0.0, "Entidad Test", "eb-1");
    }

    private Camion camionDeTest(String id) {
        Camion camion = new Camion();
        camion.setId(id);
        return camion;
    }

    @Test
    @DisplayName("planificarJornadaAutomatica - no planifica si donaciones-service no devuelve donaciones asignadas")
    void planificarJornadaAutomatica_noLlamaPlanificarSiNoHayDonaciones() {
        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(List.of());

        scheduler.planificarJornadaAutomatica();

        verify(planificacionService, never()).planificarJornada(any(), any());
    }

    @Test
    @DisplayName("planificarJornadaAutomatica - no planifica si no hay camiones registrados en el sistema")
    void planificarJornadaAutomatica_noLlamaPlanificarSiNoHayCamiones() {
        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(List.of(donacionDeTest("don-1")));
        when(camionRepository.findAll()).thenReturn(List.of());

        scheduler.planificarJornadaAutomatica();

        verify(planificacionService, never()).planificarJornada(any(), any());
    }

    @Test
    @DisplayName("planificarJornadaAutomatica - dispara planificación cuando hay donaciones asignadas y camiones disponibles")
    void planificarJornadaAutomatica_llamaPlanificarCuandoHayDonacionesYCamiones() {
        List<DonacionLogisticaDTO> donaciones = List.of(donacionDeTest("don-1"), donacionDeTest("don-2"));
        List<Camion> camiones = List.of(new Camion(), new Camion());

        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(donaciones);
        when(camionRepository.findAll()).thenReturn(camiones);

        scheduler.planificarJornadaAutomatica();

        verify(planificacionService).planificarJornada(donaciones, camiones);
    }

    @Test
    @DisplayName("planificarJornadaAutomatica - pasa exactamente las mismas donaciones y camiones obtenidos al servicio de planificación")
    void planificarJornadaAutomatica_pasaExactamenteLasMismasDonacionesYCamionesAlServicio() {
        DonacionLogisticaDTO donacion = donacionDeTest("don-42");
        Camion camion = new Camion();

        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(List.of(donacion));
        when(camionRepository.findAll()).thenReturn(List.of(camion));

        scheduler.planificarJornadaAutomatica();

        verify(planificacionService).planificarJornada(List.of(donacion), List.of(camion));
    }

    @Test
    @DisplayName("planificarPendientes - saltea las donaciones que ya esperan el resultado de una solicitud anterior")
    void planificarPendientes_salteaLasQueYaEsperanResultado() {
        DonacionLogisticaDTO enEspera = donacionDeTest("don-1");
        DonacionLogisticaDTO nueva = donacionDeTest("don-2");
        PlanificacionRutas solicitada = new PlanificacionRutas("req-1", java.time.LocalDate.now(), List.of(enEspera));
        List<Camion> camiones = List.of(new Camion());
        when(planificacionRepository.findByEstado(EstadoPlanificacion.SOLICITADA)).thenReturn(List.of(solicitada));
        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(List.of(enEspera, nueva));
        when(camionRepository.findAll()).thenReturn(camiones);
        when(planificacionService.planificarJornada(List.of(nueva), camiones)).thenReturn(List.of("req-2"));

        var resultado = scheduler.planificarPendientes();

        verify(planificacionService).planificarJornada(List.of(nueva), camiones);
        org.junit.jupiter.api.Assertions.assertEquals(1, resultado.donaciones());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("req-2"), resultado.requestIds());
    }

    @Test
    @DisplayName("planificarPendientes - una solicitud sin respuesta hace rato ya no bloquea a sus donaciones")
    void planificarPendientes_unaSolicitudPerdidaNoBloquea() throws Exception {
        DonacionLogisticaDTO donacion = donacionDeTest("don-1");
        PlanificacionRutas vieja = new PlanificacionRutas("req-viejo", java.time.LocalDate.now(), List.of(donacion));
        var campo = PlanificacionRutas.class.getDeclaredField("fechaHoraSolicitud");
        campo.setAccessible(true);
        campo.set(vieja, java.time.LocalDateTime.now().minusHours(2));
        List<Camion> camiones = List.of(new Camion());
        when(planificacionRepository.findByEstado(EstadoPlanificacion.SOLICITADA)).thenReturn(List.of(vieja));
        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(List.of(donacion));
        when(camionRepository.findAll()).thenReturn(camiones);

        scheduler.planificarPendientes();

        verify(planificacionService).planificarJornada(List.of(donacion), camiones);
    }

    @Test
    @DisplayName("planificarPendientes - las donaciones cuya entidad no tiene ubicación no se mandan y se cuentan aparte")
    void planificarPendientes_sinUbicacionQuedanAfuera() {
        DonacionLogisticaDTO ubicada = donacionDeTest("don-1");
        DonacionLogisticaDTO sinUbicacion = new DonacionLogisticaDTO("don-2", "Calle 1", null, null, 1.0, 0.1, "Entidad", "eb-2");
        List<Camion> camiones = List.of(new Camion());
        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(List.of(ubicada, sinUbicacion));
        when(camionRepository.findAll()).thenReturn(camiones);

        var resultado = scheduler.planificarPendientes();

        verify(planificacionService).planificarJornada(List.of(ubicada), camiones);
        org.junit.jupiter.api.Assertions.assertEquals(1, resultado.donaciones());
        org.junit.jupiter.api.Assertions.assertEquals(1, resultado.sinUbicacion());
    }

    @Test
    @DisplayName("planificarPendientes - excluye camiones que ya tienen ruta para la fecha operativa")
    void planificarPendientes_excluyeCamionesConRutaEnLaFechaOperativa() {
        Camion libre = camionDeTest("camion-libre");
        Camion ocupado = camionDeTest("camion-ocupado");
        DonacionLogisticaDTO donacion = donacionDeTest("don-1");
        RutaReparto ruta = new RutaReparto();
        ruta.setCamionId(ocupado.getId());

        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(List.of(donacion));
        when(camionRepository.findAll()).thenReturn(List.of(libre, ocupado));
        when(rutaRepository.findByFechaOperativa(java.time.LocalDate.now().plusDays(1))).thenReturn(List.of(ruta));

        scheduler.planificarPendientes();

        verify(planificacionService).planificarJornada(List.of(donacion), List.of(libre));
    }
}
