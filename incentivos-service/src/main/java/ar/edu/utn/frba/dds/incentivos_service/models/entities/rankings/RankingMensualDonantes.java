package ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Entity
@Table(name = "Rankings_Mensuales")
public class RankingMensualDonantes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ranking_id")
    private Long id;

    private LocalDate periodo;

    @OneToMany(mappedBy = "ranking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EntradaRankingMensual> entradas;

    protected RankingMensualDonantes() {}

    public RankingMensualDonantes(LocalDate periodo) {
        this.periodo = periodo;
        this.entradas = new ArrayList<>();
    }

    public void agregarEntrada(EntradaRankingMensual entrada) {
        entrada.setRanking(this);
        entradas.add(entrada);
    }

    /**
     * Asigna las posiciones: más misiones cumplidas en el período primero, a igualdad más donaciones y, si todavía
     * empatan, el donante de menor id, para que el orden sea siempre el mismo. No toca los perfiles: sirve también
     * para mostrar el mes en curso sin cerrarlo.
     */
    public void posicionar() {
        entradas.sort(Comparator.comparingInt(EntradaRankingMensual::getMisionesCumplidasEnPeriodo).reversed()
                .thenComparing(Comparator.comparingInt(EntradaRankingMensual::getDonacionesEnPeriodo).reversed())
                .thenComparing(e -> e.getPerfil().getDonanteId(), Comparator.nullsLast(Comparator.naturalOrder())));

        for (int i = 0; i < entradas.size(); i++) {
            entradas.get(i).actualizarPosicion(i + 1);
        }
    }

    public void cerrarPeriodo() {
        posicionar();

        entradas.forEach(e ->
                e.getPerfil().getMetricas().actualizarPosicionRanking(e.getPosicion())
        );
    }

    public List<EntradaRankingMensual> obtenerTop3() {
        return entradas.stream()
                .filter(e -> e.getPosicion() >= 1 && e.getPosicion() <= 3)
                .sorted(Comparator.comparingInt(EntradaRankingMensual::getPosicion))
                .toList();
    }

    // Getters
    public LocalDate getPeriodo() { return periodo; }
    public List<EntradaRankingMensual> getEntradas() { return List.copyOf(entradas); }
    public Long getId() { return id; }
}