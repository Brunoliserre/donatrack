package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Administrador;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.repositories.AdministradorRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdministradorService {

    private final AdministradorRepository administradorRepository;
    private final DonanteRepository donanteRepository;
    private final DonacionService donacionService;
    private final ImportadorDonantesCSV importadorDonantesCSV;

    public AdministradorService(AdministradorRepository administradorRepository,
                                DonanteRepository donanteRepository,
                                DonacionService donacionService) {
        this.administradorRepository = administradorRepository;
        this.donanteRepository = donanteRepository;
        this.donacionService = donacionService;
        this.importadorDonantesCSV = new ImportadorDonantesCSV();
    }

    public Administrador registrar(Administrador administrador) {
        return administradorRepository.guardar(administrador);
    }

    public List<Administrador> listarTodos() {
        return administradorRepository.listarTodos();
    }

    public Administrador buscarPorId(Long id) {
        return administradorRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Administrador no encontrado: " + id));
    }

    public Administrador actualizar(Long id, Administrador datos) {
        Administrador existente = buscarPorId(id);
        existente.setNombreUsuario(datos.getNombreUsuario());
        return administradorRepository.guardar(existente);
    }

    public void eliminar(Long id) {
        buscarPorId(id);
        administradorRepository.eliminar(id);
    }

    public void registrarDonante(Donante donante) {
        donanteRepository.guardar(donante);
    }

    public List<Donacion> registrarCargaDonacion(Long donanteId, CargaDonacion carga) {
        return donacionService.procesarCarga(donanteId, carga);
    }

    public List<Donante> importarDonantes(String rutaArchivo) {
        importadorDonantesCSV.importar(rutaArchivo);
        List<Donante> importados = importadorDonantesCSV.getDonantes();
        importados.forEach(donanteRepository::guardar);
        return importados;
    }

    public Donacion marcarDonacionVencida(Long donacionId, String justificacion) {
        return donacionService.marcarVencida(donacionId, justificacion);
    }
}
