package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;

import java.util.HashSet;
import java.util.Set;

@Embeddable
public class MetricasDonante {

    @Column(name = "total_historico_donaciones")
    private int totalHistoricoDonaciones;

    @Column(name = "posicion_ranking_activos")
    private int posicionRankingActivos;

    @ElementCollection
    @CollectionTable(name = "Entidades_Ayudadas", joinColumns = @JoinColumn(name = "perfil_id"))
    @Column(name = "entidad")
    private Set<String> entidadesAyudadas;

    public MetricasDonante() {
        this.totalHistoricoDonaciones = 0;
        this.posicionRankingActivos = 0;
        this.entidadesAyudadas = new HashSet<>();
    }

    public void actualizarConDonacion(ResumenDonacion resumen) {
        totalHistoricoDonaciones++;

        String entidad = resumen.getNombreEntidadBeneficiariaDestinataria();
        // Una organización cuenta como ayudada cuando la donación le llegó, no solo por haber sido asignada.
        if (entidad != null && resumen.fueExitosa()) {
            entidadesAyudadas.add(entidad);
        }
    }

    public void actualizarPosicionRanking(int posicion) {
        this.posicionRankingActivos = posicion;
    }

    // Getters
    public int getTotalHistoricoDonaciones() { return totalHistoricoDonaciones; }
    public int getTotalOrganizacionesAyudadas() { return entidadesAyudadas.size(); }
    public int getPosicionRankingActivos() { return posicionRankingActivos; }

    public Set<String> getEntidadesAyudadas() { return entidadesAyudadas; }
}