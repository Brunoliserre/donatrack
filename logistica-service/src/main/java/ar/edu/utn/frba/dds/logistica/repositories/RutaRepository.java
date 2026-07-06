package ar.edu.utn.frba.dds.logistica.repositories;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class RutaRepository {

    private final Map<Long, RutaReparto> store = new HashMap<>();
    private final AtomicLong contadorRutas = new AtomicLong(1);
    private final EntregaRepository entregaRepository;

    public RutaRepository(EntregaRepository entregaRepository) {
        this.entregaRepository = entregaRepository;
    }

    public RutaReparto guardar(RutaReparto ruta) {
        if (ruta.getId() == null) {
            ruta.setId(contadorRutas.getAndIncrement());
        }

        ruta.obtenerEntregas().forEach(entregaRepository::guardar);
        store.put(ruta.getId(), ruta);
        return ruta;
    }

    public Optional<RutaReparto> buscarPorId(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<RutaReparto> listarTodos() {
        return new ArrayList<>(store.values());
    }

    public void eliminar(Long id) {
        store.remove(id);
    }

    public Optional<RutaReparto> buscarRutaPorEntregaId(Long entregaId) {
        return store.values().stream()
                .filter(ruta -> ruta.buscarEntrega(entregaId).isPresent())
                .findFirst();
    }

    public Optional<Entrega> buscarEntregaPorId(Long entregaId) {
        Optional<Entrega> entregaEnRuta = buscarRutaPorEntregaId(entregaId)
                .flatMap(ruta -> ruta.buscarEntrega(entregaId));

        return entregaEnRuta.isPresent()
                ? entregaEnRuta
                : entregaRepository.buscarPorId(entregaId);
    }
}
