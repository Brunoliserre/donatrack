package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.ProgresoMision;

import java.time.LocalDate;

public record MisionCompletadaResponse(
        String nombre,
        CategoriaDonante categoriaDonante,
        int objetivo,
        LocalDate fechaCumplimiento,
        String insigniaOtorgada
) {
    public static MisionCompletadaResponse desde(ProgresoMision progreso) {
        return new MisionCompletadaResponse(
                progreso.getMision().getNombre(),
                progreso.getMision().getCategoriaDonante(),
                progreso.getMision().getObjetivo(),
                progreso.getFechaCumplimiento(),
                progreso.getMision().getInsigniaAsociada().getNombre()
        );
    }
}
