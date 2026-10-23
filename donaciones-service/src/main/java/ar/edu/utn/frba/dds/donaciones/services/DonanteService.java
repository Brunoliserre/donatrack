package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.dto.DonanteSelectorPage;
import ar.edu.utn.frba.dds.donaciones.dto.DonanteSelectorDto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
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

    public DonanteSelectorPage buscarParaSelector(String texto, int pagina, int tamano) {
        String busqueda = texto == null ? "" : texto.trim();
        if (busqueda.length() < 3) {
            return new DonanteSelectorPage(List.of(), false);
        }
        var pageable = PageRequest.of(Math.max(0, pagina), Math.min(Math.max(1, tamano), 20));
        String documento = busqueda.replaceAll("[.\\-\\s]", "");
        var resultado = !documento.isEmpty() && documento.chars().allMatch(Character::isDigit)
                ? buscarPorDocumento(documento, pageable)
                : busqueda.contains("@")
                        ? donanteRepository.buscarParaSelectorPorEmail(busqueda, TipoContacto.EMAIL, pageable)
                        : donanteRepository.buscarParaSelectorPorNombre(busqueda, pageable);
        return new DonanteSelectorPage(resultado.getContent(), resultado.hasNext());
    }

    private Slice<DonanteSelectorDto> buscarPorDocumento(String documento, PageRequest pageable) {
        try {
            return donanteRepository.buscarParaSelectorPorDocumento(Long.parseLong(documento), pageable);
        } catch (NumberFormatException exception) {
            return donanteRepository.buscarParaSelectorPorNombre(documento, pageable);
        }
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
