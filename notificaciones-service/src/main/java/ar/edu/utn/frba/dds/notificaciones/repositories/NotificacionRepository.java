package ar.edu.utn.frba.dds.notificaciones.repositories;

import ar.edu.utn.frba.dds.notificaciones.models.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
}
