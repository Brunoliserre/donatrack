package ar.edu.utn.frba.dds.logistica.dto;

import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.ReporteUbicacion;

import java.time.LocalDateTime;

public record ReporteUbicacionResponseDTO(
        String identificadorDispositivo,
        Double latitud,
        Double longitud,
        Double velocidadKmH,
        LocalDateTime fechaHora
) {
    public static ReporteUbicacionResponseDTO desde(ReporteUbicacion reporte) {
        if (reporte == null) {
            return null;
        }

        return new ReporteUbicacionResponseDTO(
                reporte.getIdentificadorDispositivo(),
                reporte.getLatitud(),
                reporte.getLongitud(),
                reporte.getVelocidadKmH(),
                reporte.getFechaHora()
        );
    }
}
