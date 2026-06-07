package ar.edu.utn.frba.dds.donaciones.repositories;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class DonanteRepository {

    private final Map<Long, Donante> store = new HashMap<>();
    private final AtomicLong counter = new AtomicLong(1);

    public Donante guardar(Donante donante) {
        if (donante.getId() == null) {
            donante.setId(counter.getAndIncrement());
        }
        store.put(donante.getId(), donante);
        return donante;
    }

    public Optional<Donante> buscarPorId(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Donante> listarTodos() {
        return new ArrayList<>(store.values());
    }

    public void eliminar(Long id) {
        store.remove(id);
    }
}
