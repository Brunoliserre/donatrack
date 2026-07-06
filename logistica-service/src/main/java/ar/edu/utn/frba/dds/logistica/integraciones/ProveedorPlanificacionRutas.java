package ar.edu.utn.frba.dds.logistica.integraciones;

import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.LotePlanificacion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.PlanificadorRutas;
import org.springframework.stereotype.Service;

@Service
public class ProveedorPlanificacionRutas implements PlanificadorRutas {

    @Override
    public void solicitarPlanificacion(String requestId, LotePlanificacion lote, String callbackUrl) {
        if (!lote.respetaLimitesProveedor()) {
            throw new IllegalArgumentException("El lote no respeta los limites del proveedor externo");
        }

        // Primer paso: dejamos la integración simulada para no bloquear los CRUD.
        // Después acá se reemplaza por la llamada HTTP real a POST /api/v1/plan-route.
        System.out.println("Solicitud de planificación enviada. requestId=" + requestId
                + ", entregas=" + lote.getDonaciones().size()
                + ", camiones=" + lote.getCamionesDisponibles().size()
                + ", callback=" + callbackUrl);
    }
}
