package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import org.springframework.stereotype.Service;

import java.util.Comparator;

/**
 * Arma el perfil de incentivos de un donante "al vuelo": pide su historial
 * de donaciones al Servicio de Donaciones via {@link DonacionesClient} y lo
 * reproduce sobre un perfil nuevo. Al no haber persistencia en esta entrega,
 * cada consulta recalcula metricas, misiones e insignias desde cero, en lugar
 * de mantener un estado acumulado en memoria que podria perderse o desincronizarse.
 */
@Service
public class IncentivosService {

    private final DonacionesClient donacionesClient;
    private final CatalogoMisiones catalogoMisiones;

    public IncentivosService(DonacionesClient donacionesClient, CatalogoMisiones catalogoMisiones) {
        this.donacionesClient = donacionesClient;
        this.catalogoMisiones = catalogoMisiones;
    }

    public PerfilIncentivosDonante obtenerPerfil(Long donanteId) {
        PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(
                "donante-" + donanteId,
                catalogoMisiones.crearProgresoInicial()
        );

        donacionesClient.obtenerDonacionesDeDonante(donanteId).stream()
                .map(ResumenDonacion::crearDesde)
                .filter(resumen -> resumen.getFecha() != null)
                .sorted(Comparator.comparing(ResumenDonacion::getFecha))
                .forEach(perfil::actualizarConDonacion);

        return perfil;
    }
}
