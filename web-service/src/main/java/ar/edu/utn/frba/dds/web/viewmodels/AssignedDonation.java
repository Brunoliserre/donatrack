package ar.edu.utn.frba.dds.web.viewmodels;

import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Donacion;

public final class AssignedDonation {
    private final EntregaView envio;
    private final Donacion donacion;
    private final String error;

    public AssignedDonation(EntregaView envio, Donacion donacion, String error) {
        this.envio = envio;
        this.donacion = donacion;
        this.error = error;
    }

    public EntregaView envio() { return envio; }
    public Donacion donacion() { return donacion; }
    public String error() { return error; }
}
