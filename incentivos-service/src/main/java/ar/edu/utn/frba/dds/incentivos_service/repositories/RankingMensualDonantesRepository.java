package ar.edu.utn.frba.dds.incentivos_service.repositories;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RankingMensualDonantesRepository extends JpaRepository<RankingMensualDonantes, Long> {
}
