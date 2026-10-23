package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Entity
@Table(name = "Progresos_Misiones")
public class ProgresoMision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "progreso_id")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "mision_id")
    private Mision mision;

    @Column(name = "progreso_actual")
    private int progresoActual;

    private boolean desbloqueada;
    private boolean completada;

    @Column(name = "fecha_cumplimiento")
    private LocalDate fechaCumplimiento;

    protected ProgresoMision() {}

    public ProgresoMision(Mision mision, int progresoActual, boolean desbloqueada, boolean completada, LocalDate fechaCumplimiento){
        this.mision = mision;
        this.progresoActual = progresoActual;
        this.desbloqueada = desbloqueada;
        this.completada = completada;
        this.fechaCumplimiento = fechaCumplimiento;
    }

    public boolean actualizar(List<ResumenDonacion> historial) {
        return actualizar(historial, LocalDate.now());
    }

    /** Recalcula con el historial hasta la donación de {@code fecha}; si se completa, queda cumplida en esa fecha. */
    public boolean actualizar(List<ResumenDonacion> historial, LocalDate fecha) {
        if (!desbloqueada || completada) return false;

        this.progresoActual = mision.calcularProgreso(historial, YearMonth.from(fecha));

        if (progresoActual >= mision.metaParaCumplir()) {
            marcarCompletada(fecha);
            return true;   // recién completada
        }
        return false;
    }

    /**
     * El progreso visto hoy, sin completar nada: solo cambia en las misiones que dependen del tiempo (una racha
     * cortada vuelve a 0 aunque no haya donaciones nuevas). Las misiones se completan con donaciones, no con esto.
     */
    public void refrescar(List<ResumenDonacion> historial, YearMonth hoy) {
        if (!desbloqueada || completada) return;
        this.progresoActual = Math.min(mision.calcularProgreso(historial, hoy), mision.metaParaCumplir());
    }

    public void desbloquear() {
        this.desbloqueada = true;
    }

    public void reiniciar() {
        if (!completada) {
            this.progresoActual = 0;
        }
    }

    public int distanciaRestante() {
        return Math.max(0, mision.metaParaCumplir() - progresoActual);
    }

    private void marcarCompletada(LocalDate fecha) {
        this.completada = true;
        this.fechaCumplimiento = fecha;
    }

    // Getters
    public boolean isCompletada() { return completada; }
    public boolean isDesbloqueada() { return desbloqueada; }
    public Mision getMision() { return mision; }
    public int getProgresoActual() { return progresoActual; }
    public LocalDate getFechaCumplimiento() { return fechaCumplimiento; }
    public Long getId() { return id; }
}
