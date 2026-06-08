package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;

import java.util.List;

public class MisionDonacionesExitosas extends Mision {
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
