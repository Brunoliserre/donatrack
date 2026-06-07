package ar.edu.utn.frba.dds.donaciones.repositories;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class NecesidadRepository {

    private final Map<Long, Necesidad> store = new HashMap<>();
    private final AtomicLong counter = new AtomicLong(1);

    public Necesidad guardar(Necesidad necesidad) {
        if (necesidad.getId() == null) {
            necesidad.setId(counter.getAndIncrement());
        }
        store.put(necesidad.getId(), necesidad);
        return necesidad;
    }

    public Optional<Necesidad> buscarPorId(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Necesidad> listarTodas() {
        return new ArrayList<>(store.values());
    }

    public void eliminar(Long id) {
        store.remove(id);
    }
}
