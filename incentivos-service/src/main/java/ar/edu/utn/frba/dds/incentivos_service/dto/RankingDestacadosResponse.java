package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.EntradaRankingMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;

import java.time.YearMonth;
import java.util.List;

/**
 * Los tres primeros del último ranking cerrado, para mostrarlos en público: nombre de usuario y categoría (que el
 * enunciado pide visible junto al nombre) y las insignias que cada uno eligió mostrar; sin ids ni datos de contacto.
 * {@code periodo} es null si todavía no se cerró ningún mes.
 */
public record RankingDestacadosResponse(String periodo, List<Destacado> destacados) {

    public record Destacado(int posicion, String nombreUsuario, CategoriaDonante categoria, int misionesCumplidas,
                            List<String> insigniasVisibles) {
        static Destacado desde(EntradaRankingMensual entrada) {
            var perfil = entrada.getPerfil();
            return new Destacado(entrada.getPosicion(), perfil.getNombreUsuario(), perfil.getCategoriaActual(),
                    entrada.getMisionesCumplidasEnPeriodo(), perfil.getInsigniasObtenidas().stream()
                            .filter(InsigniaObtenida::isVisibleEnPerfil)
                            .map(obtenida -> obtenida.getInsignia().getNombre())
                            .toList());
        }
    }

    public static RankingDestacadosResponse de(RankingMensualDonantes ranking) {
        return new RankingDestacadosResponse(YearMonth.from(ranking.getPeriodo()).toString(),
                ranking.obtenerTop3().stream().map(Destacado::desde).toList());
    }

    public static RankingDestacadosResponse vacio() {
        return new RankingDestacadosResponse(null, List.of());
    }
}
