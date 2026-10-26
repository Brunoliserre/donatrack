package ar.edu.utn.frba.dds.donaciones.dto;

import java.time.LocalDate;
import java.util.List;

/** Agregados públicos para la landing: números, entregas recientes y el mapa de entregas, sin datos personales. */
public record LandingPublicResponse(
        long donacionesEntregadas,
        long bienesDistribuidos,
        long donantesRegistrados,
        boolean fechasIncompletas,
        List<EntregaReciente> recientes,
        List<PuntoMapa> mapa) {

    public LandingPublicResponse {
        recientes = recientes == null ? List.of() : List.copyOf(recientes);
        mapa = mapa == null ? List.of() : List.copyOf(mapa);
    }

    // TODO: revisar si exponer el nombre de la entidad destino en un endpoint público.
    public record EntregaReciente(String descripcion, String categoria, String destino, LocalDate fecha) {
    }
    
    public record PuntoMapa(String entidad, String direccion, double latitud, double longitud,
                            long donaciones, long bienes, List<String> categorias, LocalDate ultimaEntrega) {
        public PuntoMapa {
            categorias = categorias == null ? List.of() : List.copyOf(categorias);
        }
    }
}
