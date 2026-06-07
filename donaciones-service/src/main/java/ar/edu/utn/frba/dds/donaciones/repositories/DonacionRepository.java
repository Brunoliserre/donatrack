package ar.edu.utn.frba.dds.donaciones.repositories;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class DonacionRepository {

    private final Map<Long, Donacion> store = new HashMap<>();
    private final AtomicLong counter = new AtomicLong(1);

    public Donacion guardar(Donacion donacion) {
        if (donacion.getId() == null) {
            donacion.setId(counter.getAndIncrement());
        }
        store.put(donacion.getId(), donacion);
        return donacion;
    }

    public Optional<Donacion> buscarPorId(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Donacion> listarTodas() {
        return new ArrayList<>(store.values());
    }
}
