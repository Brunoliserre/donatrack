package necesidades;
import categorias.Subcategoria;
import donaciones.Donacion;
import entidades.EntidadBeneficiaria;

import java.util.List;

public class NecesidadExtraordinaria extends Necesidad {

    public NecesidadExtraordinaria(Subcategoria subcategoria, String descripcion, int cantidadRequerida, EntidadBeneficiaria entidadBeneficiaria) {
        super(subcategoria, descripcion, cantidadRequerida, entidadBeneficiaria);
    }

    @Override
    public boolean estaSatisfecha() {
        return getCantidadRecibida() >= getCantidadRequerida();
    }

    private int getCantidadRecibida(){
        return getAsignaciones().stream()
                .mapToInt(asignacion -> asignacion.getDonacion().getCantidad()).sum();
    }
}
