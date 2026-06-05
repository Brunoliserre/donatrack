package bienes;

import categorias.Subcategoria;
import java.time.LocalDate;

public class BienPerecedero extends Bien{

    private LocalDate fechaDeVencimiento;

    public BienPerecedero(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadDeBien unidad, LocalDate fechaDeVencimiento){
        super(descripcion, foto,subcategoria ,cantidad, unidad);     
        this.fechaDeVencimiento = fechaDeVencimiento;
    }

    @Override
    public boolean esDonable(){
        return !estaVencido();
    }

    //PERECEDERO
    public boolean estaVencido(){
        return fechaDeVencimiento.isBefore(LocalDate.now());
    }

    @Override
    public boolean esPerecedero(){
        return true;
    }

    public LocalDate getFechaVencimiento(){
        return fechaDeVencimiento;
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
