package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.models.entities.choferes.Chofer;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.ChoferRepository;
import ar.edu.utn.frba.dds.logistica.repositories.SecuenciaChoferes;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class ChoferService {

    private final ChoferRepository choferRepository;
    private final CamionRepository camionRepository;
    private final SecuenciaChoferes secuencia;

    public ChoferService(ChoferRepository choferRepository, CamionRepository camionRepository,
                         SecuenciaChoferes secuencia) {
        this.choferRepository = choferRepository;
        this.camionRepository = camionRepository;
        this.secuencia = secuencia;
    }

    public List<Chofer> listarTodos() {
        return choferRepository.findAll();
    }

    public Chofer buscarPorId(Long id) {
        return choferRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Chofer no encontrado: " + id));
    }

    /** Lo llama el auth-service al dar de alta la cuenta del chofer: el id que devuelve es su business_id. */
    public Chofer crear(String nombre, String email, String camionId) {
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("El nombre del chofer es obligatorio");
        if (email == null || email.isBlank()) throw new IllegalArgumentException("El email del chofer es obligatorio");
        String normalizado = email.trim().toLowerCase(Locale.ROOT);
        choferRepository.findByEmail(normalizado).ifPresent(c -> {
            throw new IllegalArgumentException("Ya existe un chofer con el email " + normalizado);
        });
        validarCamion(camionId);
        Chofer chofer = new Chofer();
        chofer.setId(secuencia.proximoId());
        chofer.setNombre(nombre.trim());
        chofer.setEmail(normalizado);
        chofer.setCamionId(vacioANull(camionId));
        return choferRepository.save(chofer);
    }

    /** El camión que maneja el chofer; vacío lo deja sin camión. */
    public Chofer asignarCamion(Long id, String camionId) {
        Chofer chofer = buscarPorId(id);
        validarCamion(camionId);
        chofer.setCamionId(vacioANull(camionId));
        return choferRepository.save(chofer);
    }

    /** Al eliminar un camión, sus choferes quedan sin camión: no ven ni inician rutas hasta que se les asigne otro. */
    public void liberarCamion(String camionId) {
        List<Chofer> choferes = choferRepository.findByCamionId(camionId);
        choferes.forEach(chofer -> chofer.setCamionId(null));
        choferRepository.saveAll(choferes);
    }

    private void validarCamion(String camionId) {
        if (camionId != null && !camionId.isBlank() && !camionRepository.existsById(camionId)) {
            throw new IllegalArgumentException("Camion no encontrado: " + camionId);
        }
    }

    private static String vacioANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor;
    }
}
