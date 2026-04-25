package necesidades;
import categorias.Subcategoria;
import donaciones.Donacion;
import java.util.List;

public class NecesidadExtraordinaria extends Necesidad {

    public NecesidadExtraordinaria(Subcategoria subcategoria, String descripcion, int cantidadRequerida) {
        super(subcategoria, descripcion, cantidadRequerida);
    }

    @Override
    public boolean estaSatisfecha(int cantidadRequerida, List<Donacion> donacionesRecibidas) {
        return getCantidadRecibida() >= getCantidadRequerida();
    }

    private int getCantidadRecibida(){
        return getDonacionesRecibidas().stream().mapToInt(asignacion -> asignacion.getCantidad()).sum();
    }
}
