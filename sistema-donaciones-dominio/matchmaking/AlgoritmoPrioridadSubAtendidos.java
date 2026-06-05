package matchmaking;

import donaciones.Donacion;
import entidades.EntidadBeneficiaria;
import necesidades.Necesidad;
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
            double score = calcularScore(donacion, necesidad);
            ranking.agregarResultado(new ResultadoMatch(necesidad, score));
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