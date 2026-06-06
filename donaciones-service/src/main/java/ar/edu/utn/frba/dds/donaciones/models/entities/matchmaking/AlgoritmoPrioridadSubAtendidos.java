package ar.edu.utn.frba.dds.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;

import java.util.List;

public class AlgoritmoPrioridadSubAtendidos implements AlgoritmoMatchmaking {
    private double factorSuavizado;

    public AlgoritmoPrioridadSubAtendidos(double factorSuavizado) {
        this.factorSuavizado = factorSuavizado;
    }

    @Override
    public RankingNecesidades generarRanking(Donacion donacion, List<Necesidad> necesidades) {
        RankingNecesidades ranking = new RankingNecesidades();
        for (Necesidad necesidad : necesidades) {
            ranking.agregarResultado(new ResultadoMatch(necesidad, calcularScore(donacion, necesidad)));
        }
        ranking.ordenarPorScore();
        return ranking;
    }

    @Override
    public double calcularScore(Donacion donacion, Necesidad necesidad) {
        int cantDonacionesTrimestre = necesidad.getEntidadBeneficiaria()
                .cantidadDonacionesUltimoTrimestre();
        return 1.0 / (1.0 + factorSuavizado * cantDonacionesTrimestre);
    }
}
