package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.validaciones.ValidadorCamion;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;

import java.util.List;

@Service
public class CamionService {

    private static final SecureRandom ALEATORIO = new SecureRandom();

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
        validarQueNoSeRepita(camion, null);
        return camionRepository.save(camion);
    }

    public Camion actualizar(String id, Camion datos) {
        ValidadorCamion.validarActualizacion(datos);
        Camion existente = buscarPorId(id);
        validarQueNoSeRepita(datos, id);
        existente.setPatente(datos.getPatente());
        existente.setCapacidadVolumen(datos.getCapacidadVolumen());
        existente.setAltura(datos.getAltura());
        existente.setCapacidadCarga(datos.getCapacidadCarga());
        if (datos.getDispositivoGPS() != null) {
            datos.getDispositivoGPS().conservarClaveDe(existente.getDispositivoGPS());
        }
        existente.setDispositivoGPS(datos.getDispositivoGPS());
        return camionRepository.save(existente);
    }

    /**
     * Genera una clave nueva para el GPS del camión y la devuelve: es la única vez que se puede ver (se guarda solo
     * su hash). La clave anterior deja de valer.
     */
    public String generarClaveGps(String id) {
        Camion camion = buscarPorId(id);
        if (camion.getDispositivoGPS() == null) {
            throw new IllegalArgumentException("El camión " + camion.getPatente() + " no tiene dispositivo GPS");
        }
        byte[] aleatorio = new byte[32];
        ALEATORIO.nextBytes(aleatorio);
        String clave = Base64.getUrlEncoder().withoutPadding().encodeToString(aleatorio);
        camion.getDispositivoGPS().asignarClave(clave);
        camionRepository.save(camion);
        return clave;
    }

    /**
     * La patente y el GPS identifican a un único camión: con el GPS repetido, los reportes de un dispositivo no
     * sabrían a qué camión pertenecen. {@code idPropio} es el camión que se edita (puede conservar los suyos).
     */
    private void validarQueNoSeRepita(Camion camion, String idPropio) {
        camionRepository.findByPatente(camion.getPatente())
                .filter(otro -> !otro.getId().equals(idPropio))
                .ifPresent(otro -> {
                    throw new IllegalArgumentException("Ya existe un camion con patente: " + camion.getPatente());
                });
        if (camion.getDispositivoGPS() == null) return;
        String identificador = camion.getDispositivoGPS().getIdentificador();
        camionRepository.findByDispositivoGPS_Identificador(identificador)
                .filter(otro -> !otro.getId().equals(idPropio))
                .ifPresent(otro -> {
                    throw new IllegalArgumentException(
                            "El GPS " + identificador + " ya está asignado al camión " + otro.getPatente());
                });
    }

    public void eliminar(String id) {
        buscarPorId(id);
        camionRepository.deleteById(id);
    }
}
