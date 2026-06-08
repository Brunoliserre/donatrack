package ar.edu.utn.frba.dds.incentivos_service.dto;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ActividadMensual;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;

import java.util.List;

public record MetricasActividadResponse(
        CategoriaDonante categoriaActual,
        int totalDonacionesHistorico,
        int totalOrganizacionesAyudadas,
        int posicionRankingActivos,
        List<ActividadMensual> actividadesMensuales
) {
    public static MetricasActividadResponse desde(PerfilIncentivosDonante perfil) {
        return new MetricasActividadResponse(
                perfil.getCategoriaActual(),
                perfil.getMetricas().getTotalHistoricoDonaciones(),
                perfil.getMetricas().getTotalOrganizacionesAyudadas(),
                perfil.getMetricas().getPosicionRankingActivos(),
                perfil.getActividadesMensuales()
        );
    }
}
