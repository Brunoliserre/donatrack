package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EntidadBeneficiariaService {

    private final EntidadBeneficiariaRepository entidadRepository;
    private final CatalogoService catalogo;
    private final GeorefClient georef;

    public EntidadBeneficiariaService(EntidadBeneficiariaRepository entidadRepository, CatalogoService catalogo,
                                      GeorefClient georef) {
        this.entidadRepository = entidadRepository;
        this.catalogo = catalogo;
        this.georef = georef;
    }

    /** Ubica la dirección de la entidad para que logística pueda planificar sus entregas. */
    public boolean ubicar(EntidadBeneficiaria entidad) {
        var coordenadas = georef.geocodificar(entidad.getDireccion());
        coordenadas.ifPresent(c -> {
            entidad.setLatitud(c.latitud());
            entidad.setLongitud(c.longitud());
        });
        return coordenadas.isPresent();
    }

    @org.springframework.transaction.annotation.Transactional
    public EntidadBeneficiaria registrar(EntidadBeneficiaria entidad) {
        if (entidad.getNecesidades() != null) {
            entidad.getNecesidades().forEach(n -> n.setSubcategoria(catalogo.resolver(n.getSubcategoria())));
        }
        ubicar(entidad);
        return entidadRepository.guardar(entidad);
    }

    public List<EntidadBeneficiaria> listarTodas() {
        return entidadRepository.listarTodas();
    }

    public EntidadBeneficiaria buscarPorId(Long id) {
        return entidadRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("EntidadBeneficiaria no encontrada: " + id));
    }

    public EntidadBeneficiaria actualizar(Long id, EntidadBeneficiaria datos) {
        EntidadBeneficiaria existente = buscarPorId(id);
        existente.setRazonSocial(datos.getRazonSocial());
        boolean cambioDireccion = !java.util.Objects.equals(existente.getDireccion(), datos.getDireccion());
        existente.setDireccion(datos.getDireccion());
        if (cambioDireccion) {
            // La ubicación vieja ya no corresponde: sin una nueva, mejor sin ubicación que en otro lugar.
            existente.setLatitud(null);
            existente.setLongitud(null);
            ubicar(existente);
        }
        return entidadRepository.guardar(existente);
    }

    public void eliminar(Long id) {
        buscarPorId(id);
        entidadRepository.eliminar(id);
    }
}
