package ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ActividadMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.YearMonth;

@Entity
@Table(name = "Entradas_Ranking")
public class EntradaRankingMensual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "entrada_id")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "perfil_id")
    private PerfilIncentivosDonante perfil;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "ranking_id")
    private RankingMensualDonantes ranking;

    private int posicion;

    @Column(name = "misiones_cumplidas_periodo")
    private int misionesCumplidasEnPeriodo;

    @Column(name = "donaciones_periodo", columnDefinition = "int not null default 0")
    private int donacionesEnPeriodo;

    protected EntradaRankingMensual() {}

    public EntradaRankingMensual(PerfilIncentivosDonante perfil, YearMonth periodo) {
        this.perfil = perfil;
        this.posicion = 0;
        this.misionesCumplidasEnPeriodo = actividadDelPeriodo(perfil, periodo, ActividadMensual::getMisionesCumplidas);
        this.donacionesEnPeriodo = actividadDelPeriodo(perfil, periodo, ActividadMensual::getCantidadDonaciones);
    }

    private static int actividadDelPeriodo(PerfilIncentivosDonante perfil, YearMonth periodo,
                                           java.util.function.ToIntFunction<ActividadMensual> dato) {
        return perfil.getActividadesMensuales().stream()
                .filter(a -> YearMonth.from(a.getPeriodo()).equals(periodo))
                .mapToInt(dato)
                .sum();
    }

    public void actualizarPosicion(int posicion) {
        this.posicion = posicion;
    }

    void setRanking(RankingMensualDonantes ranking) { this.ranking = ranking; }

    /// Getters
    public PerfilIncentivosDonante getPerfil() { return perfil; }
    public int getPosicion() { return posicion; }
    public int getMisionesCumplidasEnPeriodo() { return misionesCumplidasEnPeriodo; }
    public int getDonacionesEnPeriodo() { return donacionesEnPeriodo; }
    public Long getId() { return id; }
}