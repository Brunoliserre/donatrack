package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.dto.MetricasGlobalesResponse;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.MetricasGlobales;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Métricas agregadas de todos los donantes con perfil. Salen de los perfiles guardados, que se actualizan cada vez
 * que se consulta un perfil o se arma un ranking: no dispara un recálculo de todos (eso sería una llamada a
 * donaciones por donante en cada consulta).
 */
@Service
public class MetricasGlobalesService {

    private final PerfilIncentivosDonanteRepository perfilRepository;

    public MetricasGlobalesService(PerfilIncentivosDonanteRepository perfilRepository) {
        this.perfilRepository = perfilRepository;
    }

    @Transactional(readOnly = true)
    public MetricasGlobalesResponse obtener() {
        return MetricasGlobalesResponse.desde(new MetricasGlobales(perfilRepository.findAll()));
    }
}
