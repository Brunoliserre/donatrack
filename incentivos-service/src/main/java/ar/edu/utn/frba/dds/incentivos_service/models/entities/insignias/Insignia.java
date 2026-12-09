package ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.time.LocalDate;

@Entity
@Table(name = "Insignias")
public class Insignia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "insignia_id")
    private Long id;

    private String nombre;

    @Column(name = "texto_descriptivo")
    private String textoDescriptivo;

    @Column(name = "imagen_base")
    private String imagenBase;

    @Column(name = "fecha_publicacion")
    private LocalDate fechaPublicacion;

    @Transient
    private GeneradorImagen generadorImagen;

    @Transient
    private Publicador publicador;

    protected Insignia() {}

    public Insignia(String nombre, String textoDescriptivo, String imagenBase, GeneradorImagen generadorImagen, Publicador publicador) {
        this.nombre = nombre;
        this.textoDescriptivo = textoDescriptivo;
        this.imagenBase = imagenBase;
        this.generadorImagen = generadorImagen;
        this.publicador = publicador;
    }

    @PostLoad
    private void reconstruirEstrategias() {
        this.generadorImagen = new GeneradorImagenSimple();
        this.publicador = new PublicadorSimple();
    }

    public void publicar(String nombreUsuario) {
        if (generadorImagen == null) generadorImagen = new GeneradorImagenSimple();
        if (publicador == null) publicador = new PublicadorSimple();
        String imagenGenerada = generadorImagen.generar(textoDescriptivo, imagenBase);
        publicador.publicar(nombre, textoDescriptivo, textoPublicacion(nombreUsuario), imagenGenerada, nombreUsuario);
        this.fechaPublicacion = LocalDate.now();
    }

    public String textoPublicacion(String nombreUsuario) {
        String quien = (nombreUsuario != null && !nombreUsuario.isBlank()) ? nombreUsuario : "Un donante";
        return "¡" + quien + " obtuvo la insignia \"" + nombre + "\" en DonaTrack! " + textoDescriptivo;
    }

    // Getters
    public String getNombre() { return nombre; }
    public String getTextoDescriptivo() { return textoDescriptivo; }
    public String getImagenBase() { return imagenBase; }

    public LocalDate getFechaPublicacion() { return fechaPublicacion; }
    public Long getId() { return id; }
}
