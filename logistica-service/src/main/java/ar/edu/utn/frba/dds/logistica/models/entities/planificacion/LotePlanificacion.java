package ar.edu.utn.frba.dds.logistica.models.entities.planificacion;

import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import java.util.ArrayList;
import java.util.List;

/**
 * Representa un lote de donaciones a planificar. El componente externo acepta
 * como máximo 100 entregas por solicitud, por lo que las donaciones se
 * particionan en lotes que respetan ese límite.
 *
 * <p>Las donaciones se transportan como {@link DonacionLogisticaDTO} para
 * desacoplar la logística del dominio del servicio de Donaciones.
 */
public class LotePlanificacion {

    public static final int LIMITE_ENTREGAS_PROVEEDOR = 100;

    private String requestId;
    private List<DonacionLogisticaDTO> donaciones = new ArrayList<>();
    private List<Camion> camionesDisponibles = new ArrayList<>();

    public LotePlanificacion() {
    }

    public LotePlanificacion(String requestId,
                             List<DonacionLogisticaDTO> donaciones,
                             List<Camion> camionesDisponibles) {
        this.requestId = requestId;
        this.donaciones = donaciones;
        this.camionesDisponibles = camionesDisponibles;
    }

    public boolean respetaLimitesProveedor() {
        return donaciones.size() <= LIMITE_ENTREGAS_PROVEEDOR;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public List<DonacionLogisticaDTO> getDonaciones() {
        return donaciones;
    }

    public void setDonaciones(List<DonacionLogisticaDTO> donaciones) {
        this.donaciones = donaciones;
    }

    public List<Camion> getCamionesDisponibles() {
        return camionesDisponibles;
    }

    public void setCamionesDisponibles(List<Camion> camionesDisponibles) {
        this.camionesDisponibles = camionesDisponibles;
    }
}
