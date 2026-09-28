package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.*;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.*;

@Entity
@Table(name = "Cargas_Donaciones")
public class CargaDonacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "carga_donacion_id")
    private Long id;

    @Column(name = "descripcion_general")
    private String descripcion;

    // Unidireccional: Bien no tiene un campo Java de vuelta a CargaDonacion,
    // pero la tabla Bienes si tiene la FK carga_donacion_id (asi lo define el DER).
    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "carga_donacion_id")
    private List<Bien> bienes = new ArrayList<>();

    @ManyToOne
    @JoinColumn(name = "donante_id")
    private Donante donante;

    protected CargaDonacion() {}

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
    public Long getId() { return id; }
}
