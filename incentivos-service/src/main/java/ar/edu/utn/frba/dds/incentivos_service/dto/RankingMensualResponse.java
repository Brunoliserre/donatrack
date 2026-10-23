package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.EntradaRankingMensual;

import java.time.YearMonth;
import java.util.List;

/**
 * El ranking de un mes. {@code cerrado} es false para el mes en curso (se calcula en el momento y todavía puede
 * cambiar) y true para los meses ya cerrados por el cierre mensual. El nombre y el tipo del donante no se
 * publican acá: incentivos solo conoce su id y los resuelve quien consulta (el padrón está en donaciones).
 */
public record RankingMensualResponse(String periodo, boolean cerrado, List<Entrada> entradas) {

    public record Entrada(int posicion, Long donanteId, int misionesCumplidas, int donaciones) {
        static Entrada desde(EntradaRankingMensual entrada) {
            return new Entrada(entrada.getPosicion(), entrada.getPerfil().getDonanteId(),
                    entrada.getMisionesCumplidasEnPeriodo(), entrada.getDonacionesEnPeriodo());
        }
    }

    public static RankingMensualResponse de(YearMonth periodo, boolean cerrado, List<EntradaRankingMensual> entradas) {
        // Leídas de la base, las entradas no vienen en ningún orden garantizado: se ordenan por posición.
        return new RankingMensualResponse(periodo.toString(), cerrado, entradas.stream()
                .sorted(java.util.Comparator.comparingInt(EntradaRankingMensual::getPosicion))
                .map(Entrada::desde).toList());
    }
}
