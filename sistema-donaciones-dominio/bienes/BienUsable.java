package bienes;
import categorias.Subcategoria;
import java.time.LocalDate;

public class BienUsable extends Bien{
    private Boolean usado;

    public BienUsable(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadDeBien unidad, Boolean usado){
        super(descripcion, foto,subcategoria ,cantidad, unidad);     
        this.usado = usado;
    }

    @Override
    public boolean esDonable(){ return true; }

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
