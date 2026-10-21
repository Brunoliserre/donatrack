package ar.edu.utn.frba.dds.web.viewmodels;

import ar.edu.utn.frba.dds.web.dto.LogisticaDtos.Entrega;

public final class EntregaView {
    private final String rutaId;
    private final String camionId;
    private final String estadoRuta;
    private final Entrega entrega;

    public EntregaView(String rutaId, String camionId, String estadoRuta, Entrega entrega) {
        this.rutaId = rutaId;
        this.camionId = camionId;
        this.estadoRuta = estadoRuta;
        this.entrega = entrega;
    }

    public String rutaId() { return rutaId; }
    public String camionId() { return camionId; }
    public String estadoRuta() { return estadoRuta; }
    public Entrega entrega() { return entrega; }
}
