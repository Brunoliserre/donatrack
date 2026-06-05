package ar.edu.utn.frba.dds.donaciones.models.entities.bienes;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import java.time.LocalDate;

public class BienUsable extends Bien{
    private Boolean usado;

    public BienUsable(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadDeBien unidad, Boolean usado){
        super(descripcion, foto, subcategoria ,cantidad, unidad);
        this.usado = usado;
    }

    @Override
    public boolean esUsable() {
        return this.getSubcategoria().esUsable();
    }

    @Override
    public boolean estaUsado(){
        return this.usado;
    }
}
