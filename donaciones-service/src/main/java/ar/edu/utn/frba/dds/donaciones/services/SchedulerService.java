package ar.edu.utn.frba.dds.donaciones.services;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SchedulerService {

    private final MatchmakingService matchmakingService;
    private final DonanteService donanteService;

    public SchedulerService(MatchmakingService matchmakingService, DonanteService donanteService) {
        this.matchmakingService = matchmakingService;
        this.donanteService = donanteService;
    }

    // Se ejecuta todos los dias a las 2 AM (horario de baja carga)
    @Scheduled(cron = "0 0 2 * * *")
    public void ejecutarMatchmakingDiario() {
        System.out.println("[Scheduler] Ejecutando matchmaking diario...");
        matchmakingService.ejecutarParaTodas();
    }

    // Se ejecuta todos los dias a las 8 AM para notificar donantes inactivos
    @Scheduled(cron = "0 0 8 * * *")
    public void notificarDonantesInactivos() {
        System.out.println("[Scheduler] Verificando donantes inactivos...");
        donanteService.notificarDonantesInactivos();
    }
}
