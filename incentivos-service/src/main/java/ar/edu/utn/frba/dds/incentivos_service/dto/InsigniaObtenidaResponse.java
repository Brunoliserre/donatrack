package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;

import java.time.LocalDate;

/** {@code insigniaId} es el id de la insignia del catálogo: es el que se usa para mostrarla u ocultarla. */
public record InsigniaObtenidaResponse(
        Long insigniaId,
        String nombre,
        String textoDescriptivo,
        LocalDate fechaObtencion,
        boolean visibleEnPerfil,
        LocalDate fechaPublicacion,
        String textoPublicacion,
        String imagenUrl
) {
    private static final String IMAGEN_DEFAULT_URL = "/images/insignia-default.svg";

    public static InsigniaObtenidaResponse desde(InsigniaObtenida obtenida) {
        return desde(obtenida, null);
    }

    public static InsigniaObtenidaResponse desde(InsigniaObtenida obtenida, String nombreUsuario) {
        Insignia insignia = obtenida.getInsignia();
        LocalDate fechaPub = obtenida.getFechaPublicacion();
        String textoPub = fechaPub != null ? insignia.textoPublicacion(nombreUsuario) : null;
        return new InsigniaObtenidaResponse(
                insignia.getId(),
                insignia.getNombre(),
                insignia.getTextoDescriptivo(),
                obtenida.getFechaObtencion(),
                obtenida.isVisibleEnPerfil(),
                fechaPub,
                textoPub,
                resolverImagenUrl(insignia.getImagenBase())
        );
    }

    private static String resolverImagenUrl(String imagenBase) {
        if (imagenBase == null || imagenBase.isBlank() || "insignia-default.png".equals(imagenBase)) {
            return IMAGEN_DEFAULT_URL;
        }
        if (imagenBase.startsWith("/") || imagenBase.startsWith("http://") || imagenBase.startsWith("https://")) {
            return imagenBase;
        }
        return "/images/" + imagenBase;
    }
}
