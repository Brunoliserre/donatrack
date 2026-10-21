package ar.edu.utn.frba.dds.web.services;

import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Donacion;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class DonacionesViewService {
    private final DonacionesClient client;

    public DonacionesViewService(DonacionesClient client) { this.client = client; }

    public Donacion propia(long donacionId, long donanteId) {
        var donacion = client.donacion(donacionId);
        if (donacion == null || donacion.donante() == null
                || !Objects.equals(donacion.donante().id(), donanteId)) {
            throw new AccessDeniedException("Esta donación no pertenece al donante actual.");
        }
        return donacion;
    }
}
