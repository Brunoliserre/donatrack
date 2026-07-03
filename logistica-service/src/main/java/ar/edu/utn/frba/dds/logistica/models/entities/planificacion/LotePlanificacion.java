package ar.edu.utn.frba.dds.logistica.models.entities.planificacion;

import ar.edu.utn.frba.dds.logistica.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import java.util.ArrayList;
import java.util.List;

public class LotePlanificacion {

    private String requestId;
    private List<Donacion> donaciones = new ArrayList<>();
    private List<Camion> camionesDisponibles = new ArrayList<>();

    public boolean respetaLimitesProveedor() {
        return donaciones.size() <= 100;
    }
}
