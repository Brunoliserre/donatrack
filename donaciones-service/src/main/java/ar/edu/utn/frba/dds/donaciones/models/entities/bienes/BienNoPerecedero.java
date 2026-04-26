package ar.edu.utn.frba.dds.donaciones.models.entities.bienes;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import java.time.LocalDate;

public class BienNoPerecedero extends Bien{
    private Boolean usado;

    public BienNoPerecedero(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadDeBien unidad, Boolean usado){
        super(descripcion, foto,subcategoria ,cantidad, unidad);     
        this.usado = usado;
    }

    // PERECEDERO
    @Override
    public LocalDate getFechaVencimiento(){
        throw new IllegalStateException("el bien es no perecedero");
    }

    @Override
    public boolean esPerecedero(){
        return false;
    }


    //USO
    @Override
    public boolean esUsable() {
        return this.getSubcategoria().esUsable();
    }

    @Override
    public Boolean esUsado(){
        if(esUsable()){
            return this.usado;
        }
        throw new Error("el bien no es usable");
    }


    
    
}
