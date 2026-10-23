package ar.edu.utn.frba.dds.logistica.dto;

import java.time.LocalDateTime;

/**
 * Dónde está el camión de una ruta, para quien espera una entrega. Es más angosta que la respuesta interna del
 * GPS: no incluye el identificador del dispositivo, que a una persona no le sirve ni debería conocer.
 */
public record UbicacionCamionResponseDTO(
        String rutaId,
        String patenteCamion,
        Ubicacion ubicacion,
        Double avance
) {
    /** Última posición reportada. Es null mientras el camión no reportó ninguna. */
    public record Ubicacion(Double latitud, Double longitud, Double velocidadKmH, LocalDateTime fechaHora) {
    }

    public static UbicacionCamionResponseDTO desde(SeguimientoRutaResponseDTO seguimiento) {
        ReporteUbicacionResponseDTO reporte = seguimiento.ubicacionActual();
        Ubicacion ubicacion = reporte == null ? null
                : new Ubicacion(reporte.latitud(), reporte.longitud(), reporte.velocidadKmH(), reporte.fechaHora());
        return new UbicacionCamionResponseDTO(seguimiento.rutaId(), seguimiento.patenteCamion(), ubicacion,
                seguimiento.avance());
    }
}
