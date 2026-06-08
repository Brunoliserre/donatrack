package ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias;

/**
 * Implementacion minima sin integracion externa: no publica en ninguna red.
 * Sirve como publicador por defecto mientras no haya integracion con redes
 * sociales reales (fuera del alcance de esta entrega).
 */
public class PublicadorSimple implements Publicador {
    @Override
    public void publicar(String texto, String imagen, String nombreUsuario) {
    }
}
