package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient.InfoNotificacionDonacion;
import ar.edu.utn.frba.dds.logistica.integraciones.NotificacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.validaciones.ValidadorEntrega;
import ar.edu.utn.frba.dds.logistica.validaciones.ValidadorRuta;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RutaService {

    private final RutaRepository rutaRepository;
    private final DonacionesClient donacionesClient;
    private final NotificacionesClient notificacionesClient;

    public RutaService(RutaRepository rutaRepository,
                       DonacionesClient donacionesClient,
                       NotificacionesClient notificacionesClient) {
        this.rutaRepository = rutaRepository;
        this.donacionesClient = donacionesClient;
        this.notificacionesClient = notificacionesClient;
    }

    public RutaReparto crear(RutaReparto ruta) {
        exigirUnicaRutaPorCamionYFecha(ruta);
        return rutaRepository.save(ruta);
    }

    public List<RutaReparto> listarTodas() {
        return rutaRepository.findAll();
    }

    public RutaReparto buscarPorId(String id) {
        return rutaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ruta no encontrada: " + id));
    }

    public RutaReparto actualizar(String id, RutaReparto datos) {
        buscarPorId(id);
        datos.setId(id);
        exigirUnicaRutaPorCamionYFecha(datos);
        return rutaRepository.save(datos);
    }

    public void eliminar(String id) {
        RutaReparto ruta = buscarPorId(id);
        ValidadorRuta.validarEliminacion(ruta);
        rutaRepository.deleteById(id);
    }

    public RutaReparto iniciarRuta(String id, String identificadorChofer) {
        RutaReparto ruta = buscarPorId(id);
        ValidadorRuta.validarInicioRuta(ruta, identificadorChofer);
        exigirCamionLibre(ruta);
        ruta.iniciarPorChofer(identificadorChofer);
        ruta.obtenerEntregas().forEach(entrega -> entrega.marcarEnTraslado(ruta.getCamionId()));
        RutaReparto guardada = rutaRepository.save(ruta);

        guardada.obtenerEntregas().forEach(entrega -> {
            donacionesClient.marcarEnTraslado(entrega.getCodigoEntrega());
            notificarInicioRutaParaEntrega(entrega);
        });

        return guardada;
    }

    /** Un camión hace un recorrido por vez: con una ruta en curso no se puede iniciar otra. */
    private void exigirCamionLibre(RutaReparto ruta) {
        boolean ocupado = rutaRepository.findAll().stream()
                .anyMatch(otra -> otra.getEstado() == EstadoRuta.INICIADA && !otra.getId().equals(ruta.getId())
                        && ruta.getCamionId().equals(otra.getCamionId()));
        if (ocupado) {
            throw new IllegalStateException("El camión ya tiene una ruta en curso: hay que terminarla antes de iniciar otra");
        }
    }

    private void exigirUnicaRutaPorCamionYFecha(RutaReparto ruta) {
        if (ruta.getCamionId() == null || ruta.getFechaOperativa() == null) return;
        boolean yaTieneRuta = rutaRepository.findByFechaOperativaAndCamionId(
                ruta.getFechaOperativa(), ruta.getCamionId()).stream()
            .anyMatch(otra -> !java.util.Objects.equals(otra.getId(), ruta.getId()));
        if (yaTieneRuta) {
            throw new IllegalStateException("El camión ya tiene una ruta para la fecha operativa indicada");
        }
    }

    /** La entrega con ese id, sin modificar nada (para comprobar de quién es antes de actuar sobre ella). */
    public Entrega buscarEntrega(String entregaId) {
        return buscarEntregaEnRuta(buscarRutaPorEntrega(entregaId), entregaId);
    }

    public Entrega confirmarRecepcion(String entregaId) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = buscarEntregaEnRuta(ruta, entregaId);
        entrega.confirmarRecepcion(ruta.getCamionId());
        ruta.finalizarSiCorresponde();
        rutaRepository.save(ruta);

        donacionesClient.confirmarEntrega(entrega.getCodigoEntrega());

        entrega.confirmarEnDonaciones();
        ruta.finalizarSiCorresponde();
        rutaRepository.save(ruta);

        String comprobante = entrega.generarComprobante();
        notificarEntregaExitosaParaEntrega(entrega, comprobante);

        return entrega;
    }

    public Entrega informarNoRecibida(String entregaId, String motivo) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = buscarEntregaEnRuta(ruta, entregaId);
        entrega.informarNoRecibida(motivo);
        ruta.finalizarSiCorresponde();
        rutaRepository.save(ruta);

        donacionesClient.reportarEntregaFallida(entrega.getCodigoEntrega(), motivo);
        notificarEntregaFallidaParaEntrega(entrega, motivo);

        return entrega;
    }

    public Entrega registrarNoSatisfactoria(String entregaId, String motivo) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = buscarEntregaEnRuta(ruta, entregaId);
        entrega.registrarNoSatisfactoria(motivo);
        ruta.finalizarSiCorresponde();
        rutaRepository.save(ruta);

        donacionesClient.reportarEntregaFallida(entrega.getCodigoEntrega(), motivo);
        notificarEntregaFallidaParaEntrega(entrega, motivo);

        return entrega;
    }

    public Entrega volverAPendiente(String entregaId) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = buscarEntregaEnRuta(ruta, entregaId);
        entrega.volverAPendiente();
        rutaRepository.save(ruta);
        return entrega;
    }

    private void notificarInicioRutaParaEntrega(Entrega entrega) {
        InfoNotificacionDonacion info = donacionesClient.obtenerInfoNotificacion(entrega.getCodigoEntrega());
        if (info == null) return;
        if (info.primerDetalle() != null) {
            notificacionesClient.notificarInicioRuta(info.primerDetalle(), info.primerTipo(), info.usuarioId());
        }
        if (info.entidadPrimerDetalle() != null) {
            notificacionesClient.notificarInicioRutaEntidad(
                    info.entidadPrimerDetalle(), info.entidadPrimerTipo(), info.entidadUsuarioId());
        }
    }

    private void notificarEntregaExitosaParaEntrega(Entrega entrega, String comprobante) {
        InfoNotificacionDonacion info = donacionesClient.obtenerInfoNotificacion(entrega.getCodigoEntrega());
        if (info == null || info.primerDetalle() == null) return;
        notificacionesClient.notificarEntregaExitosa(info.primerDetalle(), info.primerTipo(), comprobante, info.usuarioId());
    }

    private void notificarEntregaFallidaParaEntrega(Entrega entrega, String motivo) {
        InfoNotificacionDonacion info = donacionesClient.obtenerInfoNotificacion(entrega.getCodigoEntrega());
        if (info == null || info.primerDetalle() == null) return;
        notificacionesClient.notificarEntregaFallida(info.primerDetalle(), info.primerTipo(), motivo, info.usuarioId());
    }

    private RutaReparto buscarRutaPorEntrega(String entregaId) {
        return rutaRepository.findAll().stream()
            .filter(r -> r.buscarEntrega(entregaId).isPresent())
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No se encontro ruta para la entrega: " + entregaId));
    }

    private Entrega buscarEntregaEnRuta(RutaReparto ruta, String entregaId) {
        return ruta.buscarEntrega(entregaId)
            .orElseThrow(() -> new IllegalArgumentException("Entrega no encontrada: " + entregaId));
    }

    public List<Entrega> listarEntregasParaRevisionAdmin() {
        return rutaRepository.findAll().stream()
            .flatMap(ruta -> ruta.obtenerEntregas().stream())
            .filter(e -> e.getEstado() == EstadoEntrega.NO_RECIBIDA
                || e.getEstado() == EstadoEntrega.NO_SATISFACTORIA)
            .toList();
    }

    public Entrega revisarYReplanificar(String entregaId, String dictamenAdmin) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = buscarEntregaEnRuta(ruta, entregaId);
        ValidadorEntrega.validarRevisionAdmin(entrega);
        if (entrega.getEstado() != EstadoEntrega.NO_RECIBIDA
            && entrega.getEstado() != EstadoEntrega.NO_SATISFACTORIA) {
            throw new IllegalStateException("La entrega " + entregaId + " no se encuentra en estado de revisión.");
        }

        String motivoPrevio = entrega.getMotivoDeIncidencia() != null ? entrega.getMotivoDeIncidencia() : "";
        entrega.setMotivoDeIncidencia(motivoPrevio + " [Revisión Admin: " + dictamenAdmin + "]");
        entrega.volverAPendiente();
        rutaRepository.save(ruta);
        return entrega;
    }
}
