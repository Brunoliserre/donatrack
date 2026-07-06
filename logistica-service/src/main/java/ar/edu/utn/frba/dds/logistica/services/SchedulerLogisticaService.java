package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SchedulerLogisticaService {

    private final DonacionesClient donacionesClient;
    private final PlanificacionService planificacionService;
    private final CamionRepository camionRepository;

    public SchedulerLogisticaService(DonacionesClient donacionesClient,
                                     PlanificacionService planificacionService,
                                     CamionRepository camionRepository) {
        this.donacionesClient = donacionesClient;
        this.planificacionService = planificacionService;
        this.camionRepository = camionRepository;
    }

    @Scheduled(cron = "${planificador.cron}")
    public void planificarJornadaAutomatica() {
        System.out.println("[Scheduler] Iniciando planificación automática de jornada...");

        List<DonacionLogisticaDTO> donaciones = donacionesClient.obtenerDonacionesAsignadas();
        if (donaciones.isEmpty()) {
            System.out.println("[Scheduler] No hay donaciones asignadas para planificar.");
            return;
        }

        List<Camion> camiones = camionRepository.listarTodos();
        if (camiones.isEmpty()) {
            System.out.println("[Scheduler] No hay camiones disponibles para planificar.");
            return;
        }

        System.out.println("[Scheduler] Planificando " + donaciones.size()
                + " donaciones con " + camiones.size() + " camiones.");
        planificacionService.planificarJornada(donaciones, camiones);
    }
}
