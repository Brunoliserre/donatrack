package ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ActividadMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;

import java.time.YearMonth;

public class EntradaRankingMensual {
    private PerfilIncentivosDonante perfil;
    private int posicion;
    private int misionesCumplidasEnPeriodo;

    public EntradaRankingMensual(PerfilIncentivosDonante perfil, YearMonth periodo) {
        this.perfil = perfil;
        this.posicion = 0;
        this.misionesCumplidasEnPeriodo = calcularMisionesCumplidas(perfil, periodo);
    }

    private int calcularMisionesCumplidas(PerfilIncentivosDonante perfil, YearMonth periodo) {
        return perfil.getActividadesMensuales().stream()
                .filter(a -> YearMonth.from(a.getPeriodo()).equals(periodo))
                .mapToInt(ActividadMensual::getMisionesCumplidas)
                .sum();
    }

    public void actualizarPosicion(int posicion) {
        this.posicion = posicion;
    }

    /// Getters
    public PerfilIncentivosDonante getPerfil() { return perfil; }
    public int getPosicion() { return posicion; }
    public int getMisionesCumplidasEnPeriodo() { return misionesCumplidasEnPeriodo; }
}