package ar.edu.utn.frba.dds.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;

import java.util.ArrayList;
import java.util.List;

public class Matchmaking {
    private List<AlgoritmoMatchmaking> algoritmos = new ArrayList<>();

    public Matchmaking(List<AlgoritmoMatchmaking> algoritmos) {
        this.algoritmos = algoritmos;
    }

    public RankingNecesidades ejecutar(Donacion donacion, List<Necesidad> necesidades) {
        List<RankingNecesidades> rankings = algoritmos.stream()
                .map(algoritmo -> algoritmo.generarRanking(donacion, necesidades))
                .toList();
        return filtrarCoincidencias(rankings);
    }

    public RankingNecesidades filtrarCoincidencias(List<RankingNecesidades> rankings) {
        RankingNecesidades resultado = new RankingNecesidades();

        List<Necesidad> todasLasNecesidades = rankings.stream()
                .flatMap(r -> r.obtenerTop10().stream())
                .map(ResultadoMatch::getNecesidad)
                .distinct()
                .toList();

        todasLasNecesidades.stream()
                .filter(necesidad -> rankings.stream()
                        .allMatch(r -> r.obtenerTop10().stream()
                                .anyMatch(rm -> rm.getNecesidad() == necesidad)))
                .forEach(necesidad -> {
                    double scoreMáximo = rankings.stream()
                            .flatMap(r -> r.obtenerTop10().stream())
                            .filter(rm -> rm.getNecesidad() == necesidad)
                            .mapToDouble(ResultadoMatch::getScore)
                            .max()
                            .orElse(0);
                    resultado.agregarResultado(new ResultadoMatch(necesidad, scoreMáximo));
                });

        resultado.ordenarPorScore();
        return resultado;
    }
}
