package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.*;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.*;

public class CargaDonacion {

    private String descripcion;
    private List<BienPerecedero> bienesPerecederos = new ArrayList<>();
    private List<BienUsable> bienesUsables = new ArrayList<>();

    public CargaDonacion() {}

    public List<Donacion> segmentarDonaciones() {
        List<Bien> todosLosBienes = new ArrayList<>();
        todosLosBienes.addAll(bienesPerecederos);
        todosLosBienes.addAll(bienesUsables);

        List<Donacion> donacionesFinales = new ArrayList<>();
        Map<Subcategoria, List<Bien>> bienesAgrupadosPorSubcategoriaMap = agruparPorSubcategoria(todosLosBienes);

        bienesAgrupadosPorSubcategoriaMap.forEach((subCategoria, bienesDeSubcat) -> {
            if (subCategoria.esPerecedera()) {
                donacionesFinales.addAll(this.agruparDonacionesPerecederas(bienesDeSubcat));
            } else {
                List<Bien> usables = bienesDeSubcat.stream().filter(Bien::esUsable).toList();
                List<Bien> noUsables = bienesDeSubcat.stream().filter(b -> !b.esUsable()).toList();
                if (!usables.isEmpty()) donacionesFinales.addAll(this.agruparDonacionePorUso(usables));
                if (!noUsables.isEmpty()) donacionesFinales.add(crearDonacion(noUsables));
            }
        });

        return donacionesFinales;
    }

    private Map<Subcategoria, List<Bien>> agruparPorSubcategoria(List<Bien> bienes) {
        return bienes.stream().collect(Collectors.groupingBy(Bien::getSubcategoria));
    }

    private List<Donacion> agruparDonacionesPerecederas(List<Bien> bienesPerecederos) {
        Map<LocalDate, List<Bien>> bienesAgrupadosPorVencimientoMap =
                bienesPerecederos.stream().collect(Collectors.groupingBy(Bien::getFechaVencimiento));
        List<Donacion> donaciones = new ArrayList<>();
        bienesAgrupadosPorVencimientoMap.forEach((fecha, bienesAgrupados) ->
                donaciones.add(crearDonacion(bienesAgrupados)));
        return donaciones;
    }

    private List<Donacion> agruparDonacionePorUso(List<Bien> bienesUsables) {
        Map<Boolean, List<Bien>> bienesAgrupadosPorEstadDeUso =
                bienesUsables.stream().collect(Collectors.groupingBy(Bien::estaUsado));
        return bienesAgrupadosPorEstadDeUso.values().stream().map(this::crearDonacion).toList();
    }

    private Donacion crearDonacion(List<Bien> bienes) {
        return new Donacion(bienes);
    }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public List<BienPerecedero> getBienesPerecederos() { return bienesPerecederos; }
    public void setBienesPerecederos(List<BienPerecedero> bienesPerecederos) { this.bienesPerecederos = bienesPerecederos; }
    public List<BienUsable> getBienesUsables() { return bienesUsables; }
    public void setBienesUsables(List<BienUsable> bienesUsables) { this.bienesUsables = bienesUsables; }
}
