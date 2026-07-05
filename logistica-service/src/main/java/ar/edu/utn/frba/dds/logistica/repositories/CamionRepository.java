package ar.edu.utn.frba.dds.logistica.repositories;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class CamionRepository {

    private final Map<Long, Camion> store = new HashMap<>();
    private final AtomicLong counter = new AtomicLong(1);

    public Camion guardar(Camion camion) {
        if (camion.getId() == null) {
            camion.setId(counter.getAndIncrement());
        }
        store.put(camion.getId(), camion);
        return camion;
    }

    public Optional<Camion> buscarPorId(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Camion> listarTodos() {
        return new ArrayList<>(store.values());
    }

    public void eliminar(Long id) {
        store.remove(id);
    }

    public Optional<Camion> buscarPorPatente(String patente) {
        return store.values().stream()
                .filter(c -> c.getPatente().equalsIgnoreCase(patente))
                .findFirst();
    }

    public Optional<Camion> buscarPorIdentificadorDispositivo(String identificadorDispositivo) {
        return store.values().stream()
                .filter(c -> c.getDispositivoGPS() != null
                        && identificadorDispositivo.equals(c.getDispositivoGPS().getIdentificador()))
                .findFirst();
    }
}
