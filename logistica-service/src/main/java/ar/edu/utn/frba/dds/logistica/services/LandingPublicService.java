package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.dto.LandingPublicResponse;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import org.springframework.stereotype.Service;

import java.util.Objects;

/** Cuenta entidades beneficiarias distintas con al menos una entrega confirmada. */
@Service
public class LandingPublicService {

    private final RutaRepository rutaRepository;

    public LandingPublicService(RutaRepository rutaRepository) {
        this.rutaRepository = rutaRepository;
    }

    public LandingPublicResponse landing() {
        long entidades = rutaRepository.findAll().stream()
                .flatMap(ruta -> ruta.obtenerEntregas().stream())
                .filter(entrega -> entrega.getEstado() == EstadoEntrega.ENTREGADA)
                .map(Entrega::getEntidadBeneficiariaId)
                .filter(Objects::nonNull)
                .distinct()
                .count();

        return new LandingPublicResponse(entidades);
    }
}
