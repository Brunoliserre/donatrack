package necesidades;

import categorias.Subcategoria;

public class Extraordinaria extends Necesidad {

    public Extraordinaria(Subcategoria subcategoria, String descripcion, int cantidadRequerida) {
        super(subcategoria, descripcion, cantidadRequerida);
    }

    @Override
    public boolean estaSatisfecha() {
        return getCantidadRecibida() >= getCantidadRequerida();
    }

    private int getCantidadRecibida(){
        return getDonacionesRecibidas().stream().mapToInt(asignacion -> asignacion.getCantidad()).sum();
    }
}
