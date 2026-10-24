package ar.edu.utn.frba.dds.logistica.models.entities.rutas;

public enum EstadoRuta {
    PLANIFICADA,
    INICIADA,
    /** Todas sus entregas quedaron resueltas (entregadas o informadas como no recibidas). */
    FINALIZADA
}
