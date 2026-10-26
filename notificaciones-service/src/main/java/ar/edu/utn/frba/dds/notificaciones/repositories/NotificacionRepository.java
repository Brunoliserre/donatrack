package ar.edu.utn.frba.dds.notificaciones.repositories;

import ar.edu.utn.frba.dds.notificaciones.models.Notificacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    List<Notificacion> findTop30ByUsuarioIdOrderByIdDesc(String usuarioId);

    List<Notificacion> findByUsuarioIdAndLeidaFalse(String usuarioId);
}
