package ar.edu.utn.frba.dds.donaciones.repositories;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class EntidadBeneficiariaRepository {

    private final Map<Long, EntidadBeneficiaria> store = new HashMap<>();
    private final AtomicLong counter = new AtomicLong(1);

    public EntidadBeneficiaria guardar(EntidadBeneficiaria entidad) {
        if (entidad.getId() == null) {
            entidad.setId(counter.getAndIncrement());
        }
        store.put(entidad.getId(), entidad);
        return entidad;
    }

    public Optional<EntidadBeneficiaria> buscarPorId(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<EntidadBeneficiaria> listarTodas() {
        return new ArrayList<>(store.values());
    }

    public void eliminar(Long id) {
        store.remove(id);
    }
}
