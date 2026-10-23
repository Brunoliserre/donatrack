package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.ProgresoMision;

import java.time.LocalDate;

/**
 * Una misión del catálogo vista por un donante: si ya la cumplió, si es la que tiene en curso o si todavía está
 * bloqueada, con su progreso y cuánto le falta. {@code meta} es el valor a alcanzar (en "Hábil donador", uno más que
 * el objetivo, porque hay que superarlo).
 */
public record MisionEstadoResponse(
        int orden,
        String nombre,
        String tipo,
        CategoriaDonante categoriaDonante,
        String estado,
        int progreso,
        int objetivo,
        int meta,
        int distanciaRestante,
        LocalDate fechaCumplimiento,
        String insignia,
        String descripcion
) {
    public static final String COMPLETADA = "COMPLETADA";
    public static final String EN_CURSO = "EN_CURSO";
    public static final String BLOQUEADA = "BLOQUEADA";

    public static MisionEstadoResponse desde(ProgresoMision progreso) {
        var mision = progreso.getMision();
        var insignia = mision.getInsigniaAsociada();
        String estado = progreso.isCompletada() ? COMPLETADA : progreso.isDesbloqueada() ? EN_CURSO : BLOQUEADA;
        int meta = mision.metaParaCumplir();
        int avance = progreso.isCompletada() ? meta : Math.min(progreso.getProgresoActual(), meta);
        return new MisionEstadoResponse(
                mision.getOrdenSecuencial(),
                mision.getNombre(),
                mision.getTipo(),
                mision.getCategoriaDonante(),
                estado,
                avance,
                mision.getObjetivo(),
                meta,
                progreso.isCompletada() ? 0 : progreso.distanciaRestante(),
                progreso.getFechaCumplimiento(),
                insignia != null ? insignia.getNombre() : null,
                insignia != null ? insignia.getTextoDescriptivo() : null
        );
    }
}
