package necesidades;

import java.util.List;

public interface TipoNecesidad {
    public boolean estaSatisfecha(Integer cantidadRequerida, List<Asignacion> donacionesRecibidas);
}
