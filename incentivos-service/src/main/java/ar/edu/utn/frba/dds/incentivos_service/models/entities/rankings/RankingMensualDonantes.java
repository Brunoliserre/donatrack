package ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RankingMensualDonantes {

    private LocalDate periodo;
    private List<EntradaRankingMensual> entradas;

    public RankingMensualDonantes(LocalDate periodo) {
        this.periodo = periodo;
        this.entradas = new ArrayList<>();
    }

    public void agregarEntrada(EntradaRankingMensual entrada) {
        entradas.add(entrada);
    }

    public void cerrarPeriodo() {
        entradas.sort(Comparator.comparingInt(EntradaRankingMensual::getMisionesCumplidasEnPeriodo).reversed());

        for (int i = 0; i < entradas.size(); i++) {
            entradas.get(i).actualizarPosicion(i + 1);
        }

        entradas.forEach(e ->
                e.getPerfil().getMetricas().actualizarPosicionRanking(e.getPosicion())
        );
    }

    public List<EntradaRankingMensual> obtenerTop3() {
        return entradas.stream()
                .filter(e -> e.getPosicion() <= 3)
                .toList();
    }

    // Getters
    public LocalDate getPeriodo() { return periodo; }
}