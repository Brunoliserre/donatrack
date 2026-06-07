package ar.edu.utn.frba.dds.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;

import java.util.List;

public class AlgoritmoCompatibilidadSemantica implements AlgoritmoMatchmaking {

    private final double pesoTextual;
    private final double pesoVolumen;
    private final double pesoTipo;

    public AlgoritmoCompatibilidadSemantica(double pesoTextual, double pesoVolumen, double pesoTipo) {
        this.pesoTextual = pesoTextual;
        this.pesoVolumen = pesoVolumen;
        this.pesoTipo = pesoTipo;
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
        double x1 = calcularSimilitudTextual(donacion, necesidad);
        double x2 = calcularCoberturaVolumen(donacion, necesidad);
        double x3 = calcularTipoNecesidad(necesidad);

        return pesoTextual * (x1 * x1) + pesoVolumen * x2 + pesoTipo * x3;
    }

    // χ1: similitud textual via Levenshtein entre descripcion del bien y descripcion de la necesidad
    private double calcularSimilitudTextual(Donacion donacion, Necesidad necesidad) {
        String nombre = donacion.getPrimerBien().getDescripcion().toLowerCase();
        String desc = necesidad.getDescripcion().toLowerCase();
        if (nombre.isEmpty() && desc.isEmpty()) return 1.0;
        int distancia = levenshtein(nombre, desc);
        int maxLen = Math.max(nombre.length(), desc.length());
        return 1.0 - ((double) distancia / maxLen);
    }

    // χ2: cobertura de volumen — penaliza tanto el exceso como el déficit
    private double calcularCoberturaVolumen(Donacion donacion, Necesidad necesidad) {
        if (necesidad.getCantidadRequerida() == 0) return 1.0;
        double ratio = (double) donacion.getCantidad() / necesidad.getCantidadRequerida();
        return ratio <= 1.0 ? ratio : 1.0 / ratio;
    }

    // χ3: tipo de necesidad
    private double calcularTipoNecesidad(Necesidad necesidad) {
        return (necesidad instanceof NecesidadExtraordinaria) ? 1.0 : 0.5;
    }

    private int levenshtein(String a, String b) {
        int m = a.length(), n = b.length();
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1], Math.min(dp[i - 1][j], dp[i][j - 1]));
                }
            }
        }
        return dp[m][n];
    }
}
