package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;

public class NecesidadExtraordinaria extends Necesidad {

    public NecesidadExtraordinaria() {}

    public NecesidadExtraordinaria(Subcategoria subcategoria, String descripcion, int cantidadRequerida) {
        super(subcategoria, descripcion, cantidadRequerida);
    }

    @Override
    public boolean estaSatisfecha() {
        return getCantidadRecibida() >= getCantidadRequerida();
    }

    private int getCantidadRecibida() {
        return getAsignaciones().stream()
                .mapToInt(a -> a.getDonacion().getCantidad())
                .sum();
    }
}
