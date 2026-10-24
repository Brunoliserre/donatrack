package ar.edu.utn.frba.dds.logistica.repositories;

import ar.edu.utn.frba.dds.logistica.models.entities.choferes.Chofer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChoferRepository extends MongoRepository<Chofer, Long> {
    Optional<Chofer> findByEmail(String email);
    List<Chofer> findByCamionId(String camionId);
}
