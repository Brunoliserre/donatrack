package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.List;

@Entity
@DiscriminatorValue("COMPLETITUD")
public class MisionCompletitud extends Mision {

    protected MisionCompletitud() {}

    public MisionCompletitud(String nombre, int objetivo, int ordenSecuencial, CategoriaDonante categoriaDonante, Insignia insigniaAsociada, Mision siguiente){
        super(nombre, objetivo, ordenSecuencial, categoriaDonante, insigniaAsociada, siguiente);
    }

    @Override
    public int calcularProgreso(List<ResumenDonacion> resumenes) {
        long distintas = resumenes.stream().map(ResumenDonacion::getCategoriaDonada).distinct().count();

        return (int) Math.min(distintas, this.getObjetivo());
    }
}
