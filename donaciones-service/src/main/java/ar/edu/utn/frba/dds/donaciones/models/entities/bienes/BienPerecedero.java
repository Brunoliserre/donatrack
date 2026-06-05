package ar.edu.utn.frba.dds.donaciones.models.entities.bienes;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import java.time.LocalDate;

public class BienPerecedero extends Bien{

    private LocalDate fechaDeVencimiento;

    public BienPerecedero(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadDeBien unidad, LocalDate fechaDeVencimiento){
        super(descripcion, foto,subcategoria ,cantidad, unidad);     
        this.fechaDeVencimiento = fechaDeVencimiento;
    }

    @Override
    public boolean esPerecedero(){
        return true;
    }

    @Override
    public LocalDate getFechaVencimiento(){
        return fechaDeVencimiento;
    }

}
