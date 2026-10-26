package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.dto.LandingPublicResponse;
import ar.edu.utn.frba.dds.donaciones.dto.LandingPublicResponse.EntregaReciente;
import ar.edu.utn.frba.dds.donaciones.dto.LandingPublicResponse.PuntoMapa;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CambioEstado;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Arma la vista pública de la landing con agregados, como máximo cuatro entregas recientes y el mapa de las entidades
 * que confirmaron la recepción de alguna donación.
 */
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
                recientes,
                mapa(entregadas));
    }

    /**
     * Un punto por entidad que recibió donaciones (no uno por donación: varias entregas al mismo lugar se taparían
     * entre sí). Las entidades sin coordenadas quedan afuera; las que recibieron algo hace menos tiempo van primero.
     */
    private static List<PuntoMapa> mapa(List<Donacion> entregadas) {
        Map<Long, List<Donacion>> porEntidad = entregadas.stream()
                .filter(donacion -> ubicada(donacion.getEntidadDestino()))
                .collect(Collectors.groupingBy(donacion -> donacion.getEntidadDestino().id(),
                        LinkedHashMap::new, Collectors.toList()));

        return porEntidad.values().stream()
                .map(LandingPublicService::punto)
                .sorted(Comparator.comparing(PuntoMapa::ultimaEntrega,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private static boolean ubicada(Donacion.EntidadDestino entidad) {
        return entidad != null && entidad.id() != null && entidad.latitud() != null && entidad.longitud() != null;
    }

    private static PuntoMapa punto(List<Donacion> donaciones) {
        Donacion.EntidadDestino entidad = donaciones.get(0).getEntidadDestino();
        TreeSet<String> categorias = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        donaciones.forEach(donacion -> categorias.add(categoria(donacion)));
        LocalDate ultima = donaciones.stream()
                .map(LandingPublicService::fechaDeEntrega)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
        return new PuntoMapa(
                entidad.razonSocial(),
                entidad.direccion(),
                entidad.latitud(),
                entidad.longitud(),
                donaciones.size(),
                donaciones.stream().mapToLong(Donacion::getCantidad).sum(),
                List.copyOf(categorias),
                ultima);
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
