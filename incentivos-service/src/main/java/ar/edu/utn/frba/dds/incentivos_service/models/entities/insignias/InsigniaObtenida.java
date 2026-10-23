package ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "Insignias_Obtenidas")
public class InsigniaObtenida {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "insignia_obtenida_id")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "insignia_id")
    private Insignia insignia;

    @Column(name = "fecha_obtencion")
    private LocalDate fechaObtencion;

    @Column(name = "visible_en_perfil")
    private boolean visibleEnPerfil;

    // Cuándo se difundió en la red social; null mientras esté pendiente (o si la publicación falló).
    @Column(name = "fecha_publicacion")
    private LocalDate fechaPublicacion;

    protected InsigniaObtenida() {}

    public InsigniaObtenida(Insignia insignia) {
        this(insignia, LocalDate.now());
    }

    public InsigniaObtenida(Insignia insignia, LocalDate fechaObtencion) {
        this.insignia = insignia;
        this.fechaObtencion = fechaObtencion;
        this.visibleEnPerfil = false; // el donante la configura como visible explícitamente
    }

    public boolean pendienteDePublicar() {
        return fechaPublicacion == null;
    }

    public void marcarPublicada(LocalDate fecha) {
        this.fechaPublicacion = fecha;
    }

    /** Lo que eligió o ya pasó con esta insignia y no sale de las donaciones: su visibilidad y su difusión. */
    public void conservarDe(InsigniaObtenida previa) {
        this.visibleEnPerfil = previa.visibleEnPerfil;
        this.fechaPublicacion = previa.fechaPublicacion;
    }

    public void hacerVisible() {
        this.visibleEnPerfil = true;
    }

    public void ocultar() {
        this.visibleEnPerfil = false;
    }

    // Getters
    public Insignia getInsignia() { return insignia; }
    public LocalDate getFechaObtencion() { return fechaObtencion; }
    public boolean isVisibleEnPerfil() { return visibleEnPerfil; }
    public LocalDate getFechaPublicacion() { return fechaPublicacion; }
    public Long getId() { return id; }
}
