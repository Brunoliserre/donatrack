//package matchmaking;
//
//import donaciones.Donacion;
//import necesidades.Necesidad;
//
//import java.util.List;
//
//public class AlgoritmoCompatibilidadSemantica implements AlgoritmoMatchmaking{
//    private double pesoTextual;
//    private double pesoVolumen;
//    private double pesoTipo;
//
//    public AlgoritmoCompatibilidadSemantica(double pesoTextual, double pesoVolumen, double pesoTipo) {
//        this.pesoTextual = pesoTextual;
//        this.pesoVolumen = pesoVolumen;
//        this.pesoTipo = pesoTipo;
//    }
//
//    @Override
//    public RankingNecesidades generarRanking(Donacion donacion, List<Necesidad> necesidades) {
//        RankingNecesidades ranking = new RankingNecesidades();
//        for (Necesidad necesidad : necesidades) {
//            double score = calcularScore(donacion, necesidad);
//            ranking.agregarResultado(new ResultadoMatch(necesidad, score));
//        }
//        ranking.ordenarPorScore();
//        return ranking;
//    }
//
//    public double calcularScore(Donacion donacion, Necesidad necesidad) {
//
//    }
//
//}
