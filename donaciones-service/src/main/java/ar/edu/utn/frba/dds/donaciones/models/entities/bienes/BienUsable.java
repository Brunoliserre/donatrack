package ar.edu.utn.frba.dds.donaciones.models.entities.bienes;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.time.LocalDate;

@Entity
@DiscriminatorValue("USABLE")
public class BienUsable extends Bien{
    private Boolean usado;

    public BienUsable() {}

    public BienUsable(String descripcion, String foto, Subcategoria subcategoria, int cantidad, UnidadMedida unidad, Boolean usado){
        super(descripcion, foto, subcategoria ,cantidad, unidad);
        this.usado = usado;
    }

    @Override
    public boolean esDonable() {
        return true;
    }

    @Override
    @JsonIgnore
    public LocalDate getFechaDeVencimiento() {
        throw new IllegalStateException("el bien es no perecedero");
    }

    @Override
    public boolean esPerecedero() {
        return false;
    }

    @Override
    public boolean esUsable() {
        return this.getSubcategoria().esUsable();
    }

    @Override
    public Boolean estaUsado() {
        if (esUsable()) {
            return this.usado;
        }
        throw new IllegalStateException("el bien no es usable");
    }

    public void setUsado(Boolean usado) { this.usado = usado; }
}
