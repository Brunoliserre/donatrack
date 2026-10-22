package ar.edu.utn.frba.dds.logistica.models.entities.rutas;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entidades.EntidadBeneficiaria;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class DestinoRuta {

    private int orden;
    private List<Entrega> entregas = new ArrayList<>();

    /** Copia de este destino con solo las entregas que cumplen el filtro; el original no se modifica. */
    public DestinoRuta soloEntregas(Predicate<Entrega> visible) {
        DestinoRuta copia = new DestinoRuta();
        copia.orden = orden;
        entregas.stream().filter(visible).forEach(copia.entregas::add);
        return copia;
    }

    public boolean aceptaEntrega(Entrega entrega) {
        return entrega != null;
    }

    public void agregarEntrega(Entrega entrega) {
        if (aceptaEntrega(entrega)) {
            entregas.add(entrega);
        }
    }

    public String direccionDestino() {
        return entregas.isEmpty() ? null : entregas.get(0).getDireccionDestino();
    }

    public String entidadBeneficiariaId() {
        return entregas.isEmpty() ? null : entregas.get(0).getEntidadBeneficiariaId();
    }

    public String entidadBeneficiariaNombre() {
        return entregas.isEmpty() ? null : entregas.get(0).getEntidadBeneficiariaNombre();
    }
    public List<Entrega> getEntregas(){
        return this.entregas;
    }

    public int getOrden() {
        return orden;
    }

    public void setOrden(int orden) {
        this.orden = orden;
    }
}
