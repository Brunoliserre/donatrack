package ar.edu.utn.frba.dds.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;

import java.util.List;

public interface AlgoritmoMatchmaking {
    RankingNecesidades generarRanking(Donacion donacion, List<Necesidad> necesidades);
    double calcularScore(Donacion donacion, Necesidad necesidad);
}
