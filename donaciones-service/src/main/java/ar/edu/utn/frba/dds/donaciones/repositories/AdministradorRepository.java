package ar.edu.utn.frba.dds.donaciones.repositories;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Administrador;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class AdministradorRepository {

    private final Map<Long, Administrador> store = new HashMap<>();
    private final AtomicLong counter = new AtomicLong(1);

    public Administrador guardar(Administrador administrador) {
        if (administrador.getId() == null) {
            administrador.setId(counter.getAndIncrement());
        }
        store.put(administrador.getId(), administrador);
        return administrador;
    }

    public Optional<Administrador> buscarPorId(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Administrador> listarTodos() {
        return new ArrayList<>(store.values());
    }

    public void eliminar(Long id) {
        store.remove(id);
    }
}
