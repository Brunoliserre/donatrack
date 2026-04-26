package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import java.util.List;

public class NecesidadExtraordinaria extends Necesidad {

    public NecesidadExtraordinaria(Subcategoria subcategoria, String descripcion, int cantidadRequerida) {
        super(subcategoria, descripcion, cantidadRequerida);
    }

    @Override
    public boolean estaSatisfecha() {
        //return getCantidadRecibida() >= getCantidadRequerida();
        int totalRecibido = getDonacionesRecibidas().stream()
                .mapToInt(Donacion::getCantidad)
                .sum();
        return totalRecibido >= getCantidadRequerida();
    }

    private int getCantidadRecibida(){
        return getDonacionesRecibidas().stream().mapToInt(Donacion::getCantidad).sum();
    }
}
