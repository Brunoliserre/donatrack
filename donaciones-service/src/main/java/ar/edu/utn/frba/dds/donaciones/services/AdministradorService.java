package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.dto.ImportacionDonantesResponse;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Administrador;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.repositories.AdministradorRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.List;
import java.util.function.IntConsumer;

@Service
public class AdministradorService {

    private final AdministradorRepository administradorRepository;
    private final DonanteRepository donanteRepository;
    private final DonacionService donacionService;
    private final ImportadorDonantesCSV importadorDonantesCSV;

    private final NotificacionesClient notificaciones;
    private final CuentasClient cuentas;

    public AdministradorService(AdministradorRepository administradorRepository,
                                DonanteRepository donanteRepository,
                                DonacionService donacionService,
                                ImportadorDonantesCSV importadorDonantesCSV,
                                NotificacionesClient notificaciones,
                                CuentasClient cuentas) {
        this.notificaciones = notificaciones;
        this.cuentas = cuentas;
        this.administradorRepository = administradorRepository;
        this.donanteRepository = donanteRepository;
        this.donacionService = donacionService;
        this.importadorDonantesCSV = importadorDonantesCSV;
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

    /**
     * Alta en el depósito de alguien sin cuenta: se guarda, el auth-service le crea la cuenta y se le manda el correo
     * de bienvenida con el link de primer ingreso. Sin correo, no hay cuenta ni bienvenida.
     */
    public void registrarDonante(Donante donante) {
        donanteRepository.guardar(donante);
        String email = donante.obtenerEmail();
        if (email == null) return;
        notificaciones.enviarBienvenida(donante, cuentas.invitar(donante, email));
    }

    public List<Donacion> registrarCargaDonacion(Long donanteId, CargaDonacion carga) {
        return donacionService.procesarCarga(donanteId, carga);
    }

    @Transactional
    public ImportacionDonantesResponse importarDonantes(InputStream entrada, String nombreArchivo,
                                                        IntConsumer progreso) {
        var resumen = importadorDonantesCSV.importar(entrada, nombreArchivo, progreso);
        return new ImportacionDonantesResponse(resumen.procesados(), resumen.creados(),
                resumen.actualizados(), resumen.omitidos(), resumen.errores());
    }

    public Donacion marcarDonacionVencida(Long donacionId, String justificacion) {
        return donacionService.marcarVencida(donacionId, justificacion);
    }
}
