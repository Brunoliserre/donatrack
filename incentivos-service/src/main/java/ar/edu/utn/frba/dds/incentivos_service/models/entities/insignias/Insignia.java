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

    // GeneradorImagen/Publicador son estrategias sin estado propio (Strategy pattern):
    // no se persisten, se reconstruyen siempre con la implementacion por defecto al
    // leer la fila. Si en el futuro hay mas de una implementacion, esto necesita un
    // discriminador (igual que el patron State en Donacion).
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
        String imagenGenerada = generadorImagen.generar(textoDescriptivo, imagenBase);
        publicador.publicar(textoDescriptivo, imagenGenerada, nombreUsuario);
        this.fechaPublicacion = LocalDate.now();
    }

    // Getters
    public String getNombre() { return nombre; }
    public String getTextoDescriptivo() { return textoDescriptivo; }

    public LocalDate getFechaPublicacion() { return fechaPublicacion; }
    public Long getId() { return id; }
}
