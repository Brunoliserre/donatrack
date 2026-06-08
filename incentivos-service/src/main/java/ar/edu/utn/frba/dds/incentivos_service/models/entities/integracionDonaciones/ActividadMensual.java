package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import java.time.LocalDate;

public class ActividadMensual {

    private LocalDate periodo;
    private int cantidadDonaciones;
    private int misionesCumplidas;

    public ActividadMensual(LocalDate periodo) {
        this.periodo = periodo;
        this.cantidadDonaciones = 0;
        this.misionesCumplidas = 0;
    }

    public void registrarDonacion() {
        this.cantidadDonaciones++;
    }

    public void registrarMisionCumplida() {
        this.misionesCumplidas++;
    }

    // Getters
    public LocalDate getPeriodo() { return periodo; }
    public int getCantidadDonaciones() { return cantidadDonaciones; }
    public int getMisionesCumplidas() { return misionesCumplidas; }
}