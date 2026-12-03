package ar.edu.utn.frba.dds.donaciones.models.entities.necesidades;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("EXTRAORDINARIA")
public class NecesidadExtraordinaria extends Necesidad {

    public NecesidadExtraordinaria() {}

    public NecesidadExtraordinaria(Subcategoria subcategoria, String descripcion, int cantidadRequerida) {
        super(subcategoria, descripcion, cantidadRequerida);
    }

    @Override
    public boolean fueSatisfecha() {
        return cantidadRecibida() >= getCantidadRequerida();
    }

    @Override
    public int cantidadRecibida() {
        return getAsignaciones().stream()
                .filter(this::cuentaParaCobertura)
                .mapToInt(a -> a.getDonacion().getCantidad())
                .sum();
    }
}
