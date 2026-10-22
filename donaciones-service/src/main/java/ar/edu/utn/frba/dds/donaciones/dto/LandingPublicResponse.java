package ar.edu.utn.frba.dds.donaciones.dto;

import java.time.LocalDate;
import java.util.List;

/** Agregados públicos para la landing: números y entregas recientes, sin datos personales. */
public record LandingPublicResponse(
        long donacionesEntregadas,
        long bienesDistribuidos,
        long donantesRegistrados,
        boolean fechasIncompletas,
        List<EntregaReciente> recientes) {

    public LandingPublicResponse {
        recientes = recientes == null ? List.of() : List.copyOf(recientes);
    }

    // TODO: revisar si exponer el nombre de la entidad destino en un endpoint público.
    public record EntregaReciente(String descripcion, String categoria, String destino, LocalDate fecha) {
    }
}
