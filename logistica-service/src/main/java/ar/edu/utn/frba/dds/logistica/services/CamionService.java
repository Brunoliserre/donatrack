package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CamionService {

    private final CamionRepository camionRepository;

    public CamionService(CamionRepository camionRepository) {
        this.camionRepository = camionRepository;
    }

    public List<Camion> listarTodos() {
        return camionRepository.listarTodos();
    }

    public Camion buscarPorId(Long id) {
        return camionRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Camion no encontrado: " + id));
    }

    public Camion crear(Camion camion) {
        camionRepository.buscarPorPatente(camion.getPatente())
                .ifPresent(c -> {
                    throw new IllegalArgumentException(
                            "Ya existe un camion con patente: " + camion.getPatente());
                });
        return camionRepository.guardar(camion);
    }

    public Camion actualizar(Long id, Camion datos) {
        Camion existente = buscarPorId(id);
        existente.setPatente(datos.getPatente());
        existente.setCapacidadVolumen(datos.getCapacidadVolumen());
        existente.setAltura(datos.getAltura());
        existente.setCapacidadCarga(datos.getCapacidadCarga());
        existente.setDispositivoGPS(datos.getDispositivoGPS());
        return camionRepository.guardar(existente);
    }

    public void eliminar(Long id) {
        buscarPorId(id);
        camionRepository.eliminar(id);
    }
}
