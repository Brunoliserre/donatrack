package ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Implementacion minima sin integracion externa: registra la difusion en el log.
 * Sirve como publicador por defecto mientras no haya integracion con redes
 * sociales reales.
 */
public class PublicadorSimple implements Publicador {

    private static final Logger log = LoggerFactory.getLogger(PublicadorSimple.class);

    @Override
    public void publicar(String texto, String imagen, String nombreUsuario) {
        log.info("[Difusión Social] Usuario: {} | Imagen: {} | Texto: {}", nombreUsuario, imagen, texto);
    }
}
