package ar.edu.utn.frba.dds.logistica.repositories;

import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RutaRepository extends MongoRepository<RutaReparto, String> {
    List<RutaReparto> findByEstado(String estado);
    List<RutaReparto> findByCamionId(String camionId);
}