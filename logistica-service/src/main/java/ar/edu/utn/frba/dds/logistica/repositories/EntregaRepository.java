package ar.edu.utn.frba.dds.logistica.repositories;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class EntregaRepository {

    private final Map<Long, Entrega> store = new HashMap<>();
    private final AtomicLong counter = new AtomicLong(1);

    public Entrega guardar(Entrega entrega) {
        if (entrega.getId() == null) {
            entrega.setId(counter.getAndIncrement());
        }
        store.put(entrega.getId(), entrega);
        return entrega;
    }

    public Optional<Entrega> buscarPorId(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Entrega> listarTodas() {
        return new ArrayList<>(store.values());
    }

    public List<Entrega> listarParaRevisionAdmin() {
        return store.values().stream()
                .filter(e -> e.getEstado() == ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega.NO_RECIBIDA
                        || e.getEstado() == ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega.NO_SATISFACTORIA)
                .toList();
    }

    public void eliminar(Long id) {
        store.remove(id);
    }
}
