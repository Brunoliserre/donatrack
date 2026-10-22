package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class DonanteService {

    private final DonanteRepository donanteRepository;
    private final NotificacionesClient notificacionesClient;

    public DonanteService(DonanteRepository donanteRepository, NotificacionesClient notificacionesClient) {
        this.donanteRepository = donanteRepository;
        this.notificacionesClient = notificacionesClient;
    }

    public Donante registrar(Donante donante) {
        return donanteRepository.guardar(donante);
    }

    public List<Donante> listarTodos() {
        return donanteRepository.listarTodos();
    }

    public long contar() {
        return donanteRepository.count();
    }

    public Donante buscarPorId(Long id) {
        return donanteRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Donante no encontrado: " + id));
    }

    public Donante actualizar(Long id, Donante datos) {
        Donante existente = buscarPorId(id);
        existente.setNombreRazonSocial(datos.getNombreRazonSocial());
        existente.setDocumento(datos.getDocumento());
        existente.setTipoDocumento(datos.getTipoDocumento());
        existente.setFechaNacimiento(datos.getFechaNacimiento());
        existente.setDireccion(datos.getDireccion());
        existente.setGenero(datos.getGenero());
        existente.setTipoJuridico(datos.getTipoJuridico());
        existente.setRubro(datos.getRubro());
        return donanteRepository.guardar(existente);
    }

    public void eliminar(Long id) {
        buscarPorId(id);
        donanteRepository.eliminar(id);
    }

    public void notificarDonantesInactivos() {
        donanteRepository.listarTodos().stream()
                .filter(Donante::necesitaNotificacionInactividad)
                .forEach(donante -> {
                    notificacionesClient.notificarInactividad(donante);
                    donante.setFechaUltimaNotificacionInactividad(LocalDate.now());
                    donanteRepository.guardar(donante);
                });
    }
}
