package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;

import java.util.List;

public class MisionHabilDonador extends Mision {
    public MisionHabilDonador(String nombre, int objetivo, int ordenSecuencial, CategoriaDonante categoriaDonante, Insignia insigniaAsociada, Mision siguiente){
        super(nombre, objetivo, ordenSecuencial, categoriaDonante, insigniaAsociada, siguiente);
    }
    @Override
    public int calcularProgreso(List<ResumenDonacion> resumenes) {
        boolean lograda = resumenes.stream()
                .anyMatch(r -> r.getCantidadBienes() > this.getObjetivo());
        return lograda ? 1 : 0;
    }
}
