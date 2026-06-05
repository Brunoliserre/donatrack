package matchmaking;

import java.util.Comparator;
import java.util.List;

public class RankingNecesidades {
    private List<ResultadoMatch> resultados;

    public void agregarResultado(ResultadoMatch resultado){
        resultados.add(resultado);
    }

    public void ordenarPorScore() {
        resultados.sort(Comparator.comparingDouble(ResultadoMatch::getScore).reversed());
        for (int i = 0; i < resultados.size(); i++) {
            resultados.get(i).setPosicion(i + 1);
        }
    }

    public List<ResultadoMatch> obtenerTop10() {
        return resultados.stream()
                .limit(10)
                .toList();
    }

    public List<ResultadoMatch> getResultados() {
        return resultados;
    }
}
