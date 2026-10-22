package ar.edu.utn.frba.dds.donaciones.repositories;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;

public interface DonantePorEmail {

    String getEmail();

    Donante getDonante();
}
