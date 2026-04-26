package ar.edu.utn.frba.dds.donaciones.models.entities.donaciones;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.*;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import java.time.LocalDate;
import java.util.*;

public class Donacion {
    private List<Bien> bienes = new ArrayList<>();
    private LocalDate fechaDeAsignacion;

    public Donacion(List<Bien> bienes){
        this.bienes = bienes;
        this.fechaDeAsignacion = null;
    }

    public void asignar(LocalDate fechaDeAsignacion){
        this.fechaDeAsignacion = fechaDeAsignacion;
    }

    public boolean estaAsignada(){
        return this.fechaDeAsignacion != null;
    }

    //PERECEDERO
    public boolean esPerecedera(){
        return this.getPrimerBien().esPerecedero();
    }

    public LocalDate fechaDeVencimiento(){
        return getPrimerBien().getFechaVencimiento(); //ver caso de error
    }


    //USO
    public boolean requiereEstadoDeUso(){
        return getPrimerBien().esUsable();
    }

    public Boolean tieneBienesUsados(){
        return getPrimerBien().esUsado();
    }

    //getters

    public LocalDate getFechaDeAsignacion(){
        return this.fechaDeAsignacion;
    }

    public Bien getPrimerBien(){
        return this.bienes.get(0);
    }

    public List<Bien> getBienes(){
        return this.bienes;
    }

    public Subcategoria getSubcategoria(){
        return getPrimerBien().getSubcategoria();
    }

    public int getCantidad(){
        return this.bienes.stream().mapToInt(bien -> bien.getCantidad()).sum();
    }
}  
