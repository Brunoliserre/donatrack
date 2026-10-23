package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.List;

@Entity
@DiscriminatorValue("HABIL_DONADOR")
public class MisionHabilDonador extends Mision {

    protected MisionHabilDonador() {}

    public MisionHabilDonador(String nombre, int objetivo, int ordenSecuencial, CategoriaDonante categoriaDonante, Insignia insigniaAsociada, Mision siguiente){
        super(nombre, objetivo, ordenSecuencial, categoriaDonante, insigniaAsociada, siguiente);
    }
    /** "Una donación que supere X bienes": con exactamente X todavía no se cumple. */
    @Override
    public int metaParaCumplir() {
        return getObjetivo() + 1;
    }

    @Override
    public int calcularProgreso(List<ResumenDonacion> resumenes) {
        return resumenes.stream()
                .mapToInt(ResumenDonacion::getCantidadBienes)
                .max()
                .orElse(0);
    }
}
