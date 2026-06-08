package ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones;

import java.util.HashSet;
import java.util.Set;

public class MetricasDonante {

    private int totalHistoricoDonaciones;
    private int posicionRankingActivos;
    private Set<String> entidadesAyudadas;

    public MetricasDonante() {
        this.totalHistoricoDonaciones = 0;
        this.posicionRankingActivos = 0;
        this.entidadesAyudadas = new HashSet<>();
    }

    public void actualizarConDonacion(ResumenDonacion resumen) {
        totalHistoricoDonaciones++;

        String entidad = resumen.getNombreEntidadBeneficiariaDestinataria();
        if (entidad != null) {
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