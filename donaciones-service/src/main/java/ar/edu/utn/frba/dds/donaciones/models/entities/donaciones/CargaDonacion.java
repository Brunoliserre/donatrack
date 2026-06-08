package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.*;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.*;

public class CargaDonacion {

    private String descripcion;
    private List<Bien> bienes = new ArrayList<>();
    private Donante donante;

    public CargaDonacion(String descripcion, List<Bien> bienes){
        this.descripcion = descripcion;
        this.bienes = bienes;
    }

    public List<Donacion> segmentarDonaciones(){

        List<Donacion> donacionesFinales = new ArrayList<>();

        Map<Subcategoria, List<Bien>> bienesAgrupadosPorSubcategoriaMap = agruparPorSubcategoria(this.bienes);

        bienesAgrupadosPorSubcategoriaMap.forEach((subCategoria, bienesDeSubcat) ->{
            if(subCategoria.esPerecedera()){
                donacionesFinales.addAll(this.agruparDonacionesPerecederas(bienesDeSubcat));
            }else{
                List<Bien> usables = bienesDeSubcat.stream().filter(Bien::esUsable).toList();
                List<Bien> noUsables = bienesDeSubcat.stream().filter(b -> !b.esUsable()).toList();

                if(!usables.isEmpty()) donacionesFinales.addAll(this.agruparDonacionePorUso(usables));
                if(!noUsables.isEmpty()) donacionesFinales.add(crearDonacion(noUsables));
            }
        });

        return donacionesFinales;
    }

    private Map<Subcategoria, List<Bien>> agruparPorSubcategoria(List<Bien> bienes){
        return bienes.stream().collect(Collectors.groupingBy(Bien::getSubcategoria));
    }


    private List<Donacion> agruparDonacionesPerecederas(List<Bien> bienesPerecederos){
        List<Donacion> donacionesAgrupadasPorVencimiento = new ArrayList<>();

        Map<LocalDate, List<Bien>> bienesAgrupadosPorVencimientoMap =
            bienesPerecederos.stream().collect(Collectors.groupingBy(Bien::getFechaDeVencimiento));

        bienesAgrupadosPorVencimientoMap.forEach((fecha, bienesAgrupados) -> {
            donacionesAgrupadasPorVencimiento.add(crearDonacion(bienesAgrupados));
        });

        return donacionesAgrupadasPorVencimiento;
    }

    private List<Donacion> agruparDonacionePorUso(List<Bien> bienesUsables){
        Map<Boolean, List<Bien>> bienesAgrupadosPorEstadDeUso =
                bienesUsables
                .stream()
                .collect(Collectors.groupingBy(Bien::estaUsado));

        return bienesAgrupadosPorEstadDeUso.values().stream().map(this::crearDonacion).toList();
    }


    private Donacion crearDonacion(List<Bien> bienes){
        Donacion nuevaDonacion = new Donacion(bienes);
        return nuevaDonacion;
    }

    public String getDescripcion() { return descripcion; }
    public List<Bien> getBienes() { return bienes; }
    public Donante getDonante() { return donante; }
    public void setDonante(Donante donante) { this.donante = donante; }
}
