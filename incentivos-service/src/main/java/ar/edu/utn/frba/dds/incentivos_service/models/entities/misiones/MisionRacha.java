package ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@DiscriminatorValue("RACHA")
public class MisionRacha extends Mision {

    protected MisionRacha() {}

    public MisionRacha(String nombre, int objetivo, int ordenSecuencial, CategoriaDonante categoriaDonante, Insignia insigniaAsociada, Mision siguiente){
        super(nombre, objetivo, ordenSecuencial, categoriaDonante, insigniaAsociada, siguiente);
    }

    @Override
    public int calcularProgreso(List<ResumenDonacion> resumenes){
        return calcularProgreso(resumenes, YearMonth.now());
    }

    /**
     * Meses consecutivos con donación que terminan en {@code referencia} o en el mes anterior: si pasa un mes
     * completo sin donar, la racha se pierde. Las donaciones sin fecha no cuentan para la racha.
     */
    @Override
    public int calcularProgreso(List<ResumenDonacion> resumenes, YearMonth referencia){
        if(resumenes == null || resumenes.isEmpty()){
            return 0;
        }
        Set<YearMonth> mesesConDonacion = resumenes.stream()
                .filter(r -> r.getFecha() != null)
                .map(r -> YearMonth.from(r.getFecha()))
                .collect(Collectors.toSet());

        YearMonth mesActual = referencia;

        YearMonth mesDonacion;

        if (mesesConDonacion.contains(mesActual)) {
            mesDonacion = mesActual;
        } else if (mesesConDonacion.contains(mesActual.minusMonths(1))) {
            mesDonacion = mesActual.minusMonths(1);
        } else {
            return 0;
        }

        int racha = 0;
        YearMonth m = mesDonacion;
        while (mesesConDonacion.contains(m)) {
            racha++;
            m = m.minusMonths(1);
        }
        return Math.min(racha, this.getObjetivo());
    }
}