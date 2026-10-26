package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CambioEstado;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.repositories.CargaDonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DonacionService {

    private final DonacionRepository donacionRepository;
    private final DonanteRepository donanteRepository;
    private final CargaDonacionRepository cargaDonacionRepository;
    private final NotificacionesClient notificacionesClient;
    private final CatalogoService catalogo;

    public DonacionService(DonacionRepository donacionRepository, DonanteRepository donanteRepository,
                           CargaDonacionRepository cargaDonacionRepository,
                           NotificacionesClient notificacionesClient, CatalogoService catalogo) {
        this.donacionRepository = donacionRepository;
        this.donanteRepository = donanteRepository;
        this.cargaDonacionRepository = cargaDonacionRepository;
        this.notificacionesClient = notificacionesClient;
        this.catalogo = catalogo;
    }

    @Transactional
    public List<Donacion> procesarCarga(Long donanteId, CargaDonacion carga) {
        // Cada bien usa la subcategoría del catálogo (la misma fila para el mismo nombre), no una copia nueva.
        carga.getBienes().forEach(bien -> bien.setSubcategoria(catalogo.resolver(bien.getSubcategoria())));
        Donante donante = donanteRepository.buscarPorId(donanteId)
                .orElseThrow(() -> new IllegalArgumentException("Donante no encontrado: " + donanteId));
        carga.setDonante(donante);
        donante.registrarActividad();
        donanteRepository.guardar(donante);
        // Se persiste la carga primero para que cada Bien quede con su carga_donacion_id.
        cargaDonacionRepository.guardar(carga);
        List<Donacion> donaciones = carga.segmentarDonaciones();
        donaciones.forEach(d -> d.setDonante(donante));
        donaciones.forEach(donacionRepository::guardar);
        return donaciones;
    }

    public List<Donacion> listarTodas() {
        return donacionRepository.listarTodas();
    }

    public List<Donacion> listarFiltradas(EstadosDonacion estado, String subcategoria, Long donanteId) {
        return donacionRepository.listarTodas().stream()
                .filter(d -> estado == null || d.getEstado().getTipo() == estado)
                .filter(d -> subcategoria == null || d.getSubcategoria().getNombre().equalsIgnoreCase(subcategoria))
                .filter(d -> donanteId == null || (d.getDonante() != null && donanteId.equals(d.getDonante().getId())))
                .toList();
    }

    public Donacion buscarPorId(Long id) {
        return donacionRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Donacion no encontrada: " + id));
    }

    public Donacion marcarListaParaEntregar(Long id) {
        Donacion donacion = buscarPorId(id);
        donacion.marcarListaParaEntregar();
        return donacionRepository.guardar(donacion);
    }

    public Donacion iniciarTraslado(Long id) {
        Donacion donacion = buscarPorId(id);
        donacion.marcarEnTraslado();
        return donacionRepository.guardar(donacion);
    }

    public Donacion confirmarEntrega(Long id) {
        Donacion donacion = buscarPorId(id);
        // Logística reintenta si no supo si la confirmación llegó: si ya estaba entregada, no se repite nada.
        if (donacion.getEstado() != null && donacion.getEstado().getTipo() == EstadosDonacion.ENTREGADA) return donacion;
        donacion.confirmarEntrega();
        notificacionesClient.notificarEntregaConfirmada(donacion);
        return donacionRepository.guardar(donacion);
    }

    public Donacion reportarEntregaFallida(Long id, String justificacion) {
        Donacion donacion = buscarPorId(id);
        donacion.registrarEntregaFallida(justificacion);
        return donacionRepository.guardar(donacion);
    }

    public Donacion marcarVencida(Long id, String justificacion) {
        Donacion donacion = buscarPorId(id);
        donacion.marcarVencida(justificacion);
        return donacionRepository.guardar(donacion);
    }

    public Donacion actualizar(Long id, Donacion datos) {
        Donacion existente = buscarPorId(id);
        if (datos.getDonante() != null && datos.getDonante().getId() != null) {
            Donante donante = donanteRepository.buscarPorId(datos.getDonante().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Donante no encontrado: " + datos.getDonante().getId()));
            existente.setDonante(donante);
        }
        return donacionRepository.guardar(existente);
    }

    public List<CambioEstado> obtenerHistorial(Long id) {
        return buscarPorId(id).getHistorialEstados();
    }
}
