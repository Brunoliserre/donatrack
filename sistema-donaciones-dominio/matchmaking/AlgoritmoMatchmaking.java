package matchmaking;

import donaciones.Donacion;
import necesidades.Necesidad;
import java.util.List;

public interface AlgoritmoMatchmaking {
    RankingNecesidades generarRanking(Donacion donacion, List<Necesidad> necesidades);
    double calcularScore(Donacion donacion, Necesidad necesidad);
}
