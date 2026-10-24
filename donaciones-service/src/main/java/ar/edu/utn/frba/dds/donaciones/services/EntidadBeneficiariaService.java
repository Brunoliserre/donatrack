package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EntidadBeneficiariaService {

    private final EntidadBeneficiariaRepository entidadRepository;
    private final CatalogoService catalogo;

    public EntidadBeneficiariaService(EntidadBeneficiariaRepository entidadRepository, CatalogoService catalogo) {
        this.entidadRepository = entidadRepository;
        this.catalogo = catalogo;
    }

    @org.springframework.transaction.annotation.Transactional
    public EntidadBeneficiaria registrar(EntidadBeneficiaria entidad) {
        if (entidad.getNecesidades() != null) {
            entidad.getNecesidades().forEach(n -> n.setSubcategoria(catalogo.resolver(n.getSubcategoria())));
        }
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
        existente.setDireccion(datos.getDireccion());
        return entidadRepository.guardar(existente);
    }

    public void eliminar(Long id) {
        buscarPorId(id);
        entidadRepository.eliminar(id);
    }
}
