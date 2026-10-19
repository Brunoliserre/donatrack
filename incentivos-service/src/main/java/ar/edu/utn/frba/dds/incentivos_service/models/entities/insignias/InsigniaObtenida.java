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

    protected InsigniaObtenida() {}

    public InsigniaObtenida(Insignia insignia) {
        this.insignia = insignia;
        this.fechaObtencion = LocalDate.now();
        this.visibleEnPerfil = false; // el donante la configura como visible explícitamente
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
    public Long getId() { return id; }
}
