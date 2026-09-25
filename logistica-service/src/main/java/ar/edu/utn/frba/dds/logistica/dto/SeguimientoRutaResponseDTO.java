package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;

public record SeguimientoRutaResponseDTO(
    String rutaId,
    String patenteCamion,
    ReporteUbicacionResponseDTO ubicacionActual,
    Double avance
) {
    public static SeguimientoRutaResponseDTO desde(RutaReparto ruta, Camion camion) {
        String patente = camion != null ? camion.getPatente() : null;
        ReporteUbicacionResponseDTO ubicacion = ruta.getSeguimientoRuta() != null
            ? ReporteUbicacionResponseDTO.desde(ruta.getSeguimientoRuta().obtenerUbicacionActual())
            : null;
        Double avance = ruta.getSeguimientoRuta() != null
            ? ruta.getSeguimientoRuta().calcularAvance(ruta)
            : 0.0;

        return new SeguimientoRutaResponseDTO(
            ruta.getId(),
            patente,
            ubicacion,
            avance
        );
    }
}