package ar.edu.utn.frba.dds.web.viewmodels;

/** Una fila del ranking mensual ya con el nombre y el tipo del donante (incentivos solo conoce su id). */
public record RankingFila(int posicion, String nombre, String tipo, int misiones, int donaciones) {

    /** La medalla del podio; vacía del cuarto puesto en adelante, donde se muestra el número. */
    public String medalla() {
        return switch (posicion) { case 1 -> "🥇"; case 2 -> "🥈"; case 3 -> "🥉"; default -> ""; };
    }
}
