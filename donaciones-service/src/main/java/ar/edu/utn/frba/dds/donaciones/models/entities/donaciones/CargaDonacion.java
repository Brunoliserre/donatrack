package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.*;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.*;


public class CargaDonacion {

    private Donante donante;
    private String descripcion;
    private List<Bien> bienes = new ArrayList<>();

    public CargaDonacion(String descripcion, List<Bien> bienes){
        this.descripcion = descripcion;
        this.bienes = bienes;
    }

    
    public List<Donacion> segmentar(){
        List<Donacion> donacionesFinales = new ArrayList<>();

        Map<Subcategoria, List<Bien>> bienesAgrupadosPorSubcategoriaMap = agruparPorSubcategoria(this.bienes);

        bienesAgrupadosPorSubcategoriaMap.forEach((subCategoria, bienesDeSubcat) ->{
            if(subCategoria.esPerecedera()){
                donacionesFinales.addAll(this.agruparDonacionePerecederas(bienesDeSubcat));
            }else{
                donacionesFinales.addAll(this.agruparDonacionePorUso(bienesDeSubcat));
            }
        });

        return donacionesFinales;
    }

    public Map<Subcategoria, List<Bien>> agruparPorSubcategoria(List<Bien> bienes){
        Map<Subcategoria, List<Bien>> bienesAgrupadosPorSubcategoriaMap = 
            bienes.stream().collect(Collectors.groupingBy(bien -> bien.getSubcategoria())); 

        return bienesAgrupadosPorSubcategoriaMap;
    }


    public List<Donacion> agruparDonacionePerecederas(List<Bien> bienesPerecederos){
        List<Donacion> donacionesAgrupadasPorVencimiento = new ArrayList<>();

        Map<LocalDate, List<Bien>> bienesAgrupadosPorVencimientoMap = 
            bienesPerecederos.stream().collect(Collectors.groupingBy(bien -> bien.getFechaVencimiento()));

        bienesAgrupadosPorVencimientoMap.forEach((fecha, bienesAgrupados) -> {
            donacionesAgrupadasPorVencimiento.add(crearDonacion(bienesAgrupados));
        });

        return donacionesAgrupadasPorVencimiento;
    }

    public List<Donacion> agruparDonacionePorUso(List<Bien> bienesNoPerecederos){
        if(!bienesNoPerecederos.get(0).esUsable()){
            return List.of(crearDonacion(bienesNoPerecederos));
        }
        Map<Boolean, List<Bien>> bienesAgrupadosPorEstadDeUso = bienesNoPerecederos.stream().collect(Collectors.groupingBy(bien -> bien.esUsado()));

        return bienesAgrupadosPorEstadDeUso.values().stream().map(grupoBienes -> crearDonacion(grupoBienes)).toList();
    }


    private Donacion crearDonacion(List<Bien> bienes){
        Donacion nuevaDonacion = new Donacion(bienes);
        return nuevaDonacion;
    }

    public Donante getDonante() {
        return donante;
    }
}



    //criterios de segmentacion:
    // perecedera --> fechas de fechaDeVencimiento

    // no perecedera --> usable 
                             //--> usado / no usado
    //               --> no usable
