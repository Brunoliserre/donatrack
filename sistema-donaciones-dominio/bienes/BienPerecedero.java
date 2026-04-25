package bienes;

import categorias.*;
import java.time.LocalDate;

public class BienPerecedero extends Bien{

    private LocalDate fechaDeVencimiento;

    public BienPerecedero(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadDeBien unidad, LocalDate fechaDeVencimiento){
        super(descripcion, foto,subcategoria ,cantidad, unidad);     
        this.fechaDeVencimiento = fechaDeVencimiento;
    }




    //PERECEDERO
    @Override
    public LocalDate getFechaVencimiento(){
        return this.fechaDeVencimiento;
    }

    @Override
    public boolean esPerecedero(){
        return true;
    }



    // USO
    @Override
    public boolean esUsable() {
        return false;
    }

    @Override
    public Boolean esUsado(){
        throw new IllegalStateException("el bien no requiere estado de uso");
    }
    
}
