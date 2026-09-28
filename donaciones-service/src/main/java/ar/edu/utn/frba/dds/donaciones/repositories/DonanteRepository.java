package ar.edu.utn.frba.dds.donaciones.repositories;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface DonanteRepository extends RepositorioBase<Donante, Long> {

    @Query("SELECT d FROM Donante d JOIN d.mediosContactos m WHERE m.tipo = 'EMAIL' AND m.detalle = :email")
    Optional<Donante> buscarPorEmail(String email);
}
