package ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias;
import java.time.LocalDate;

public class InsigniaObtenida {
    private Insignia insignia;
    private LocalDate fechaObtencion;
    private boolean visibleEnPerfil;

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
}
