package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.dto.LandingPublicResponse;
import ar.edu.utn.frba.dds.donaciones.dto.LandingPublicResponse.EntregaReciente;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CambioEstado;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Arma la vista pública de la landing con agregados y, como máximo, cuatro entregas recientes. */
@Service
public class LandingPublicService {

    private static final int MAXIMO_RECIENTES = 4;

    private final DonacionRepository donacionRepository;
    private final DonanteService donanteService;

    public LandingPublicService(DonacionRepository donacionRepository, DonanteService donanteService) {
        this.donacionRepository = donacionRepository;
        this.donanteService = donanteService;
    }

    @Transactional(readOnly = true)
    public LandingPublicResponse landing() {
        LocalDate hoy = LocalDate.now();
        LocalDate desde = hoy.minusMonths(1);
        List<Donacion> entregadas = donacionRepository.findByEstadoActualTipo(EstadosDonacion.ENTREGADA);

        List<EntregaReciente> recientes = entregadas.stream()
                .map(donacion -> new EntregaConFecha(donacion, fechaDeEntrega(donacion)))
                .filter(entrega -> entrega.fecha() != null
                        && !entrega.fecha().isBefore(desde)
                        && !entrega.fecha().isAfter(hoy))
                .sorted(Comparator.comparing(EntregaConFecha::fecha).reversed())
                .limit(MAXIMO_RECIENTES)
                .map(entrega -> new EntregaReciente(
                        descripcion(entrega.donacion()),
                        categoria(entrega.donacion()),
                        entrega.donacion().getEntidadBeneficiariaDestino(),
                        entrega.fecha()))
                .toList();

        return new LandingPublicResponse(
                entregadas.size(),
                entregadas.stream().mapToLong(Donacion::getCantidad).sum(),
                donanteService.contar(),
                entregadas.stream().anyMatch(donacion -> fechaDeEntrega(donacion) == null),
                recientes);
    }

    private static LocalDate fechaDeEntrega(Donacion donacion) {
        return donacion.getHistorialEstados().stream()
                .filter(cambio -> EstadosDonacion.ENTREGADA.equals(cambio.getEstadoNuevo()))
                .map(CambioEstado::getFecha)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    private static String descripcion(Donacion donacion) {
        return donacion.getBienes().isEmpty() ? "Donación #" + donacion.getId()
                : donacion.getPrimerBien().getDescripcion();
    }

    private static String categoria(Donacion donacion) {
        if (donacion.getBienes().isEmpty() || donacion.getSubcategoria() == null
                || donacion.getSubcategoria().getCategoria() == null) {
            return "Donación";
        }
        return donacion.getSubcategoria().getCategoria().getNombre();
    }

    private record EntregaConFecha(Donacion donacion, LocalDate fecha) {
    }
}
