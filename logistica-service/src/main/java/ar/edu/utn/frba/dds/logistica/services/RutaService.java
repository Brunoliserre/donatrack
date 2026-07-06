package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RutaService {

    private final RutaRepository rutaRepository;

    public RutaService(RutaRepository rutaRepository) {
        this.rutaRepository = rutaRepository;
    }

    public RutaReparto crear(RutaReparto ruta) {
        return rutaRepository.guardar(ruta);
    }

    public List<RutaReparto> listarTodas() {
        return rutaRepository.listarTodos();
    }

    public RutaReparto buscarPorId(Long id) {
        return rutaRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Ruta no encontrada: " + id));
    }

    public RutaReparto actualizar(Long id, RutaReparto datos) {
        buscarPorId(id);
        datos.setId(id);
        return rutaRepository.guardar(datos);
    }

    public void eliminar(Long id) {
        buscarPorId(id);
        rutaRepository.eliminar(id);
    }

    public RutaReparto iniciarRuta(Long id, String identificadorChofer) {
        RutaReparto ruta = buscarPorId(id);
        ruta.iniciarPorChofer(identificadorChofer);
        ruta.obtenerEntregas().forEach(entrega -> entrega.marcarEnTraslado(ruta.getCamion()));
        return rutaRepository.guardar(ruta);
    }

    public Entrega confirmarRecepcion(Long entregaId) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = buscarEntrega(entregaId);
        entrega.confirmarRecepcion(ruta.getCamion());
        rutaRepository.guardar(ruta);
        return entrega;
    }

    public Entrega informarNoRecibida(Long entregaId, String motivo) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = buscarEntrega(entregaId);
        entrega.informarNoRecibida(motivo);
        rutaRepository.guardar(ruta);
        return entrega;
    }

    public Entrega registrarNoSatisfactoria(Long entregaId, String motivo) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = buscarEntrega(entregaId);
        entrega.registrarNoSatisfactoria(motivo);
        rutaRepository.guardar(ruta);
        return entrega;
    }

    public Entrega volverAPendiente(Long entregaId) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = buscarEntrega(entregaId);
        entrega.volverAPendiente();
        rutaRepository.guardar(ruta);
        return entrega;
    }

    private RutaReparto buscarRutaPorEntrega(Long entregaId) {
        return rutaRepository.buscarRutaPorEntregaId(entregaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontro ruta para la entrega: " + entregaId));
    }

    private Entrega buscarEntrega(Long entregaId) {
        return rutaRepository.buscarEntregaPorId(entregaId)
                .orElseThrow(() -> new IllegalArgumentException("Entrega no encontrada: " + entregaId));
    }
}
