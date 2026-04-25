package necesidades;

import java.util.List;

public class Extraordinaria implements TipoNecesidad {
    @Override
    public boolean estaSatisfecha(Integer cantidadRequerida, List<Asignacion> donacionesRecibidas) {
        return getCantidadRecibida(donacionesRecibidas) >= cantidadRequerida;
    }

    private Integer getCantidadRecibida(List<Asignacion> donacionesRecibidas){
        return donacionesRecibidas.stream().mapToInt(donacion -> donacion.getCantidad()).sum();
    }
}
