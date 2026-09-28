package ar.edu.utn.frba.dds.donaciones.models.entities.bienes;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.time.LocalDate;

@Entity
@DiscriminatorValue("PERECEDERO")
public class BienPerecedero extends Bien{

    private LocalDate fechaVencimiento;

    public BienPerecedero() {}

    public BienPerecedero(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadMedida unidad, LocalDate fechaVencimiento){
        super(descripcion, foto,subcategoria ,cantidad, unidad);     
        this.fechaVencimiento = fechaVencimiento;
    }

    @Override
    public boolean esDonable() {
        return !estaVencido();
    }

    public boolean estaVencido() {
        return fechaVencimiento.isBefore(LocalDate.now());
    }

    @Override
    public boolean esPerecedero() {
        return true;
    }

    @Override
    public LocalDate getFechaDeVencimiento() {
        return fechaVencimiento;
    }

    @Override
    public boolean esUsable() {
        return false;
    }

    @Override
    public Boolean estaUsado() {
        throw new IllegalStateException("el bien no requiere estado de uso");
    }

    public void setFechaDeVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
}
