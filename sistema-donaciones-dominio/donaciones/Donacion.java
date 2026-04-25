package donaciones;
import bienes.*;
import categorias.Subcategoria;
import java.time.LocalDate;
import java.util.*;

public class Donacion {
    private List<Bien> bienes = new ArrayList<>();
    private boolean estaAsignada;

    public Donacion(List<Bien> bienes){
        this.bienes = bienes;
        this.estaAsignada = false;
    }


    
    public void asignar(){
        this.estaAsignada = true;
    }

    //PERECEDERO
    public boolean esPerecedera(){
        return getPrimerBien().esPerecedero();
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
    public Bien getPrimerBien(){
        return this.bienes.get(0);
    }

    public List<Bien> getBienes(){
        return this.bienes;
    }

    public Subcategoria getSubcategoria(){
        return getPrimerBien().getSubcategoria();
    }

    public Integer getCantidad(){
        return this.bienes.stream().mapToInt(bien -> bien.getCantidad()).sum();
    }
}  
