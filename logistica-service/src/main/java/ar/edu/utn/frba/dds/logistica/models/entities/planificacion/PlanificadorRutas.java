package ar.edu.utn.frba.dds.logistica.models.entities.planificacion;

public interface PlanificadorRutas {

    void solicitarPlanificacion(
            String requestId,
            LotePlanificacion lote,
            String callbackUrl
    );
}
