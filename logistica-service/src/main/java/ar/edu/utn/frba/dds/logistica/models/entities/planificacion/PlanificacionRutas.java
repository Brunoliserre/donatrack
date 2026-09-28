package ar.edu.utn.frba.dds.logistica.models.entities.planificacion;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "planificaciones")
public class PlanificacionRutas {

    @Id
    private String id;
    private LocalDate fechaOperativa;
    private EstadoPlanificacion estado;

    private List<String> donacionesAPlanificarIds = new ArrayList<>();
    private List<String> camionesDisponiblesIds = new ArrayList<>();
    private List<LotePlanificacion> lotes = new ArrayList<>();
    private List<String> rutasGeneradasIds = new ArrayList<>();
    private List<String> donacionesSinAsignarIds = new ArrayList<>();

    public List<LotePlanificacion> generarLotes() {
        // TODO implementar
        return lotes;
    }

    public void marcarSolicitada() {
        this.estado = EstadoPlanificacion.SOLICITADA;
    }

    public void marcarFallida() {
        this.estado = EstadoPlanificacion.FALLIDA;
    }

    public void registrarResultado(List<String> rutaIds, List<String> sinAsignarIds) {
        this.rutasGeneradasIds = rutaIds;
        this.donacionesSinAsignarIds = sinAsignarIds;
        this.estado = sinAsignarIds.isEmpty()
            ? EstadoPlanificacion.COMPLETADA
            : EstadoPlanificacion.PARCIAL;
    }

    public boolean requiereReplanificacion() {
        return !donacionesSinAsignarIds.isEmpty();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public LocalDate getFechaOperativa() { return fechaOperativa; }
    public void setFechaOperativa(LocalDate fechaOperativa) { this.fechaOperativa = fechaOperativa; }

    public EstadoPlanificacion getEstado() { return estado; }

    public List<String> getRutasGeneradasIds() { return rutasGeneradasIds; }

    public List<String> getDonacionesSinAsignarIds() { return donacionesSinAsignarIds; }

    public List<LotePlanificacion> getLotes() { return lotes; }

    public List<String> getDonacionesAPlanificarIds() { return donacionesAPlanificarIds; }
    public void setDonacionesAPlanificarIds(List<String> ids) { this.donacionesAPlanificarIds = ids; }

    public List<String> getCamionesDisponiblesIds() { return camionesDisponiblesIds; }
    public void setCamionesDisponiblesIds(List<String> ids) { this.camionesDisponiblesIds = ids; }
}