package ar.edu.utn.frba.dds.incentivos_service.repositories;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PerfilIncentivosDonanteRepository extends JpaRepository<PerfilIncentivosDonante, Long> {
    Optional<PerfilIncentivosDonante> findByDonanteId(Long donanteId);
}
