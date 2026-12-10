package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadRecurrente;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class NecesidadService {

    private final NecesidadRepository necesidadRepository;
    private final EntidadBeneficiariaRepository entidadRepository;
    private final CatalogoService catalogo;

    public NecesidadService(NecesidadRepository necesidadRepository, EntidadBeneficiariaRepository entidadRepository,
                            CatalogoService catalogo) {
        this.necesidadRepository = necesidadRepository;
        this.entidadRepository = entidadRepository;
        this.catalogo = catalogo;
    }

    @org.springframework.transaction.annotation.Transactional
    public Necesidad registrar(Long entidadId, Necesidad necesidad) {
        validarFechaInicioPeriodo(necesidad);
        necesidad.setSubcategoria(catalogo.resolverValidandoCategoria(necesidad.getSubcategoria()));
        EntidadBeneficiaria entidad = entidadRepository.buscarPorId(entidadId)
                .orElseThrow(() -> new IllegalArgumentException("EntidadBeneficiaria no encontrada: " + entidadId));
        necesidad.setEntidadBeneficiaria(entidad);
        entidad.registrarNecesidad(necesidad);
        return necesidadRepository.guardar(necesidad);
    }

    public List<Necesidad> listarTodas() {
        return necesidadRepository.listarTodas();
    }

    public List<Necesidad> listarPorEntidad(Long entidadId) {
        EntidadBeneficiaria entidad = entidadRepository.buscarPorId(entidadId)
                .orElseThrow(() -> new IllegalArgumentException("EntidadBeneficiaria no encontrada: " + entidadId));
        return entidad.getNecesidades();
    }

    public Necesidad buscarPorId(Long id) {
        return necesidadRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Necesidad no encontrada: " + id));
    }

    @org.springframework.transaction.annotation.Transactional
    public Necesidad actualizar(Long id, Necesidad datos) {
        validarFechaInicioPeriodo(datos);
        Necesidad existente = buscarPorId(id);
        existente.setDescripcion(datos.getDescripcion());
        existente.setCantidadRequerida(datos.getCantidadRequerida());
        existente.setSubcategoria(catalogo.resolverValidandoCategoria(datos.getSubcategoria()));
        return necesidadRepository.guardar(existente);
    }

    public void eliminar(Long id) {
        buscarPorId(id);
        necesidadRepository.eliminar(id);
    }

    private void validarFechaInicioPeriodo(Necesidad necesidad) {
        if (necesidad instanceof NecesidadRecurrente recurrente
                && recurrente.getFechaInicioPeriodo() != null
                && recurrente.getFechaInicioPeriodo().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha de inicio del período no puede ser anterior a hoy.");
        }
    }
}
