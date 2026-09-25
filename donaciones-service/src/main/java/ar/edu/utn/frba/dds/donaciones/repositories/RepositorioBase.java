package ar.edu.utn.frba.dds.donaciones.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;
import java.util.Optional;

/**
 * Mantiene los nombres en espanol que ya usaban los repositorios en memoria
 * (guardar/buscarPorId/listarTodos/eliminar), para no tener que tocar los
 * Services que ya los llaman asi.
 */
@NoRepositoryBean
public interface RepositorioBase<T, ID> extends JpaRepository<T, ID> {

    default T guardar(T entidad) { return save(entidad); }

    default Optional<T> buscarPorId(ID id) { return findById(id); }

    default List<T> listarTodos() { return findAll(); }

    // Alias: algunos Services ya llamaban "listarTodas" (Donacion, Necesidad, EntidadBeneficiaria).
    default List<T> listarTodas() { return findAll(); }

    default void eliminar(ID id) { deleteById(id); }
}
