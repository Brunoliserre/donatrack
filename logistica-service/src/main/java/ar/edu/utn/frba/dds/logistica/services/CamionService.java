package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.validaciones.ValidadorCamion;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CamionService {

    private final CamionRepository camionRepository;

    public CamionService(CamionRepository camionRepository) {
        this.camionRepository = camionRepository;
    }

    public List<Camion> listarTodos() {
        return camionRepository.findAll();
    }

    public Camion buscarPorId(String id) {
        return camionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Camion no encontrado: " + id));
    }

    public Camion crear(Camion camion) {
        ValidadorCamion.validarCreacion(camion);
        camionRepository.findByPatente(camion.getPatente())
                .ifPresent(c -> {
                    throw new IllegalArgumentException(
                            "Ya existe un camion con patente: " + camion.getPatente());
                });
        return camionRepository.save(camion);
    }

    public Camion actualizar(String id, Camion datos) {
        ValidadorCamion.validarActualizacion(datos);
        Camion existente = buscarPorId(id);
        existente.setPatente(datos.getPatente());
        existente.setCapacidadVolumen(datos.getCapacidadVolumen());
        existente.setAltura(datos.getAltura());
        existente.setCapacidadCarga(datos.getCapacidadCarga());
        existente.setDispositivoGPS(datos.getDispositivoGPS());
        return camionRepository.save(existente);
    }

    public void eliminar(String id) {
        buscarPorId(id);
        camionRepository.deleteById(id);
    }
}
