package ar.edu.utn.frba.dds.web.services;

import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.clients.LogisticaClient;
import ar.edu.utn.frba.dds.web.viewmodels.EntregaView;
import ar.edu.utn.frba.dds.web.viewmodels.AssignedDonation;
import ar.edu.utn.frba.dds.web.clients.ApiException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class SeguimientoService {
    private final DonacionesClient donaciones;
    private final LogisticaClient logistica;

    public SeguimientoService(DonacionesClient donaciones, LogisticaClient logistica) {
        this.donaciones = donaciones;
        this.logistica = logistica;
    }

    public List<EntregaView> paraDonante(long id) {
        Set<String> propias = donaciones.donaciones(id, null, null).stream()
                .filter(d -> d.donante() != null && Long.valueOf(id).equals(d.donante().id()))
                .map(d -> String.valueOf(d.id())).collect(Collectors.toSet());
        return entregas().stream().filter(e -> propias.contains(e.entrega().donacionId())).toList();
    }

    public List<EntregaView> paraEntidad(long id) {
        return entregas().stream()
                .filter(e -> String.valueOf(id).equals(e.entrega().entidadBeneficiariaId())).toList();
    }

    public List<AssignedDonation> donacionesEntidad(long id) {
        // La pertenencia se determina por ID de entidad en logística, nunca por el nombre.
        return paraEntidad(id).stream().map(envio -> {
            String donacionId = envio.entrega().donacionId();
            try {
                if (donacionId == null) return new AssignedDonation(envio, null, "Entrega sin referencia de donación.");
                return new AssignedDonation(envio, donaciones.donacion(Long.parseLong(donacionId)), null);
            } catch (NumberFormatException exception) {
                return new AssignedDonation(envio, null, "Referencia de donación no compatible con la API.");
            } catch (ApiException exception) {
                return new AssignedDonation(envio, null, exception.getMessage());
            }
        }).toList();
    }

    public void recepcion(long entidadId, String ruta, String entrega, boolean recibida, String motivo) {
        boolean propia = paraEntidad(entidadId).stream().anyMatch(e -> e.rutaId().equals(ruta)
                && entrega.equals(e.entrega().id()));
        if (!propia) {
            throw new AccessDeniedException("La entrega no pertenece a esta entidad.");
        }
        logistica.recepcion(ruta, entrega, recibida, motivo);
    }

    private List<EntregaView> entregas() {
        return logistica.rutas().stream().flatMap(r -> r.destinos().stream()
                .flatMap(d -> d.entregas().stream())
                .map(e -> new EntregaView(r.id(), r.camionId(), r.estado(), e))).toList();
    }
}
