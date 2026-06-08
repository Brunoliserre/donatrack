package ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias;

import java.time.LocalDate;
        
public class Insignia {
    private String nombre;
    private String textoDescriptivo;
    private String imagenBase;
    private LocalDate fechaPublicacion;

    private GeneradorImagen generadorImagen;
    private Publicador publicador;

    public Insignia(String nombre, String textoDescriptivo, String imagenBase, GeneradorImagen generadorImagen, Publicador publicador) {
        this.nombre = nombre;
        this.textoDescriptivo = textoDescriptivo;
        this.imagenBase = imagenBase;
        this.generadorImagen = generadorImagen;
        this.publicador = publicador;
    }

    public void publicar(String nombreUsuario) {
        String imagenGenerada = generadorImagen.generar(textoDescriptivo, imagenBase);
        publicador.publicar(textoDescriptivo, imagenGenerada, nombreUsuario);
        this.fechaPublicacion = LocalDate.now();
    }

    // Getters
    public String getNombre() { return nombre; }
    public String getTextoDescriptivo() { return textoDescriptivo; }

    public LocalDate getFechaPublicacion() { return fechaPublicacion; }
}
