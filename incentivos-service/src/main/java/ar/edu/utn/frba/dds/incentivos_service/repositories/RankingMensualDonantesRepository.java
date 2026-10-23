package ar.edu.utn.frba.dds.incentivos_service.repositories;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.rankings.RankingMensualDonantes;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface RankingMensualDonantesRepository extends JpaRepository<RankingMensualDonantes, Long> {
    Optional<RankingMensualDonantes> findByPeriodo(LocalDate periodo);

    /** El último mes cerrado. */
    Optional<RankingMensualDonantes> findFirstByOrderByPeriodoDesc();
}
