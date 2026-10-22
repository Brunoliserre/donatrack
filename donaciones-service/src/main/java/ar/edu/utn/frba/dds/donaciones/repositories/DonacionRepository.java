package ar.edu.utn.frba.dds.donaciones.repositories;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;

import java.util.List;

public interface DonacionRepository extends RepositorioBase<Donacion, Long> {

    List<Donacion> findByEstadoActualTipo(EstadosDonacion estado);
}
