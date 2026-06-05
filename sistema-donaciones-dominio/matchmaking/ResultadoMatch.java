package matchmaking;

import necesidades.Necesidad;

public class ResultadoMatch {
    private Necesidad necesidad;
    private double score;
    private int posicion;

    public ResultadoMatch(Necesidad necesidad, Double score) {
        this.necesidad = necesidad;
        this.score = score;
    }

    public Necesidad getNecesidad() {
        return necesidad;
    }

    public double getScore() {
        return score;
    }

    public int getPosicion() {
        return posicion;
    }

    public void setPosicion(int posicion) {
        this.posicion = posicion;
    }
}
