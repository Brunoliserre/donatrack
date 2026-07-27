package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.EntregaRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EntregaService {

    private final EntregaRepository entregaRepository;
    private final RutaRepository rutaRepository;

    public EntregaService(EntregaRepository entregaRepository, RutaRepository rutaRepository) {
        this.entregaRepository = entregaRepository;
        this.rutaRepository = rutaRepository;
    }

    public List<Entrega> listarTodas() {
        return entregaRepository.listarTodas();
    }

    public Entrega buscarPorId(Long id) {
        return entregaRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Entrega no encontrada: " + id));
    }

    public Entrega crear(Entrega entrega) {
        return entregaRepository.guardar(entrega);
    }

    public Entrega actualizar(Long id, Entrega datos) {
        buscarPorId(id);
        datos.setId(id);
        return entregaRepository.guardar(datos);
    }

    public void eliminar(Long id) {
        buscarPorId(id);
        entregaRepository.eliminar(id);
    }

    public Entrega confirmarRecepcion(Long entregaId) {
        Entrega entrega = buscarPorId(entregaId);
        RutaReparto ruta = rutaRepository.buscarRutaPorEntregaId(entregaId).orElse(null);
        entrega.confirmarRecepcion(ruta != null ? ruta.getCamion() : entrega.getCamionResponsable());
        return entregaRepository.guardar(entrega);
    }

    public Entrega informarNoRecibida(Long entregaId, String motivo) {
        Entrega entrega = buscarPorId(entregaId);
        entrega.informarNoRecibida(motivo);
        return entregaRepository.guardar(entrega);
    }

    public Entrega registrarNoSatisfactoria(Long entregaId, String motivo) {
        Entrega entrega = buscarPorId(entregaId);
        entrega.registrarNoSatisfactoria(motivo);
        return entregaRepository.guardar(entrega);
    }

    public Entrega volverAPendiente(Long entregaId) {
        Entrega entrega = buscarPorId(entregaId);
        entrega.volverAPendiente();
        return entregaRepository.guardar(entrega);
    }

    public List<Entrega> listarParaRevisionAdmin() {
        return entregaRepository.listarParaRevisionAdmin();
    }

    public Entrega revisarYReplanificar(Long entregaId, String dictamenAdmin) {
        Entrega entrega = buscarPorId(entregaId);
        if (entrega.getEstado() != ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega.NO_RECIBIDA
                && entrega.getEstado() != ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega.NO_SATISFACTORIA) {
            throw new IllegalStateException("La entrega " + entregaId + " no se encuentra en estado de revisión por administración.");
        }
        String motivoPrevio = entrega.getMotivoDeIncidencia() != null ? entrega.getMotivoDeIncidencia() : "";
        entrega.setMotivoDeIncidencia(motivoPrevio + " [Revisión Admin: " + dictamenAdmin + "]");
        entrega.volverAPendiente();
        return entregaRepository.guardar(entrega);
    }
}
