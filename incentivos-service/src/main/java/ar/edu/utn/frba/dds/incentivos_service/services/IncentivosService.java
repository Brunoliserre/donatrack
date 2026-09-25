package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;

/**
 * Arma el perfil de incentivos de un donante pidiendo su historial de donaciones
 * al Servicio de Donaciones via {@link DonacionesClient} y reproduciendolo sobre
 * un perfil nuevo. El perfil recalculado se guarda (upsert por donanteId) para que
 * quede persistido en la base; sigue siendo un recalculo completo en cada consulta,
 * no una actualizacion incremental por evento - eso queda pendiente de revisar mas
 * adelante, igual que la persistencia del ranking de matchmaking en donaciones-service.
 */
@Service
public class IncentivosService {

    private final DonacionesClient donacionesClient;
    private final CatalogoMisiones catalogoMisiones;
    private final PerfilIncentivosDonanteRepository perfilRepository;

    public IncentivosService(DonacionesClient donacionesClient, CatalogoMisiones catalogoMisiones,
                             PerfilIncentivosDonanteRepository perfilRepository) {
        this.donacionesClient = donacionesClient;
        this.catalogoMisiones = catalogoMisiones;
        this.perfilRepository = perfilRepository;
    }

    @Transactional
    public PerfilIncentivosDonante obtenerPerfil(Long donanteId) {
        PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(
                donanteId,
                "donante-" + donanteId,
                catalogoMisiones.crearProgresoInicial()
        );

        donacionesClient.obtenerDonacionesDeDonante(donanteId).stream()
                .map(ResumenDonacion::crearDesde)
                .filter(resumen -> resumen.getFecha() != null)
                .sorted(Comparator.comparing(ResumenDonacion::getFecha))
                .forEach(perfil::actualizarConDonacion);

        perfilRepository.findByDonanteId(donanteId).ifPresent(existente -> perfil.setId(existente.getId()));
        return perfilRepository.save(perfil);
    }
}
