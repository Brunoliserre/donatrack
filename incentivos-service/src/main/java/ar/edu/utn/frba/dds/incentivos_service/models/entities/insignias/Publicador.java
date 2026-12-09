package ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias;

public interface Publicador {
    void publicar(String texto, String imagen, String nombreUsuario);

    default void publicar(String tituloInsignia, String descripcionInsignia, String texto, String imagen, String nombreUsuario) {
        publicar(texto, imagen, nombreUsuario);
    }
}
