package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.List;

@Entity
@DiscriminatorValue("DONACIONES_EXITOSAS")
public class MisionDonacionesExitosas extends Mision {

    protected MisionDonacionesExitosas() {}

    public MisionDonacionesExitosas(String nombre, int objetivo, int ordenSecuencial, CategoriaDonante categoriaDonante, Insignia insigniaAsociada, Mision siguiente){
        super(nombre, objetivo, ordenSecuencial, categoriaDonante, insigniaAsociada, siguiente);
    }

    @Override
    public int calcularProgreso(List<ResumenDonacion> resumenes) {
        long exitosas = resumenes.stream()
                .filter(ResumenDonacion::fueExitosa)
                .count();
        return (int) Math.min(exitosas, this.getObjetivo());
    }
}
