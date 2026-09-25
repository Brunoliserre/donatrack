package ar.edu.utn.frba.dds.logistica.repositories;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CamionRepository extends MongoRepository<Camion, String> {
    Optional<Camion> findByPatente(String patente);
    Optional<Camion> findByDispositivoGPS_Identificador(String identificador);
}