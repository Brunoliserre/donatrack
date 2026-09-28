package ar.edu.utn.frba.dds.incentivos_service.repositories;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.Mision;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MisionRepository extends JpaRepository<Mision, Long> {
}
