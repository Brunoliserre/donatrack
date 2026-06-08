package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;

import java.time.LocalDate;
import java.util.List;

public class ProgresoMision {
    private Mision mision;
    private int progresoActual;
    private boolean desbloqueada;
    private boolean completada;
    private LocalDate fechaCumplimiento;

    public ProgresoMision(Mision mision, int progresoActual, boolean desbloqueada, boolean completada, LocalDate fechaCumplimiento){
        this.mision = mision;
        this.progresoActual = progresoActual;
        this.desbloqueada = desbloqueada;
        this.completada = completada;
        this.fechaCumplimiento = fechaCumplimiento;
    }

    public boolean actualizar(List<ResumenDonacion> historial) {
        if (!desbloqueada || completada) return false;

        this.progresoActual = mision.calcularProgreso(historial);

        if (progresoActual >= mision.getObjetivo()) {
            marcarCompletada();
            return true;   // recién completada
        }
        return false;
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
        return Math.max(0, mision.getObjetivo() - progresoActual);
    }

    private void marcarCompletada() {
        this.completada = true;
        this.fechaCumplimiento = LocalDate.now();
    }

    // Getters
    public boolean isCompletada() { return completada; }
    public boolean isDesbloqueada() { return desbloqueada; }
    public Mision getMision() { return mision; }
    public int getProgresoActual() { return progresoActual; }
    public LocalDate getFechaCumplimiento() { return fechaCumplimiento; }
}
