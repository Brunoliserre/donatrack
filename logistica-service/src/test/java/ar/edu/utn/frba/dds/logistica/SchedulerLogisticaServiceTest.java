package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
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
    @InjectMocks
    SchedulerLogisticaService scheduler;

    private DonacionLogisticaDTO donacionDeTest(String id) {
        return new DonacionLogisticaDTO(id, "Calle Falsa 123", -34.6, -58.3, 0.0, 0.0, "Entidad Test");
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
        when(camionRepository.listarTodos()).thenReturn(List.of());

        scheduler.planificarJornadaAutomatica();

        verify(planificacionService, never()).planificarJornada(any(), any());
    }

    @Test
    @DisplayName("planificarJornadaAutomatica - dispara planificación cuando hay donaciones asignadas y camiones disponibles")
    void planificarJornadaAutomatica_llamaPlanificarCuandoHayDonacionesYCamiones() {
        List<DonacionLogisticaDTO> donaciones = List.of(donacionDeTest("don-1"), donacionDeTest("don-2"));
        List<Camion> camiones = List.of(new Camion(), new Camion());

        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(donaciones);
        when(camionRepository.listarTodos()).thenReturn(camiones);

        scheduler.planificarJornadaAutomatica();

        verify(planificacionService).planificarJornada(donaciones, camiones);
    }

    @Test
    @DisplayName("planificarJornadaAutomatica - pasa exactamente las mismas donaciones y camiones obtenidos al servicio de planificación")
    void planificarJornadaAutomatica_pasaExactamenteLasMismasDonacionesYCamionesAlServicio() {
        DonacionLogisticaDTO donacion = donacionDeTest("don-42");
        Camion camion = new Camion();

        when(donacionesClient.obtenerDonacionesAsignadas()).thenReturn(List.of(donacion));
        when(camionRepository.listarTodos()).thenReturn(List.of(camion));

        scheduler.planificarJornadaAutomatica();

        verify(planificacionService).planificarJornada(List.of(donacion), List.of(camion));
    }
}
