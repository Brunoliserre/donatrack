package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.dto.ReporteGpsRequestDTO;
import ar.edu.utn.frba.dds.logistica.dto.SeguimientoRutaResponseDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.ReporteUbicacion;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.SeguimientoRuta;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.validaciones.DispositivoNoAutorizadoException;
import ar.edu.utn.frba.dds.logistica.validaciones.ValidadorGps;
import org.springframework.stereotype.Service;

@Service
public class GpsService {

    private final RutaRepository rutaRepository;
    private final CamionRepository camionRepository;

    public GpsService(RutaRepository rutaRepository, CamionRepository camionRepository) {
        this.rutaRepository = rutaRepository;
        this.camionRepository = camionRepository;
    }

    /**
     * Registra la posición que manda el GPS de un camión. Primero se autentica el dispositivo con su clave (401 si no
     * existe o la clave no coincide, sin decir cuál de las dos); después, la ruta tiene que ser de ese camión.
     */
    public SeguimientoRutaResponseDTO registrarReporte(ReporteGpsRequestDTO request, String clave) {
        ReporteUbicacion reporte = request.aReporte();
        ValidadorGps.validarReporte(reporte);
        Camion camion = autenticar(reporte.getIdentificadorDispositivo(), clave);

        RutaReparto ruta = request.getRutaId() != null
            ? buscarRuta(request.getRutaId())
            : buscarRutaActivaDelCamion(camion.getId(), reporte.getIdentificadorDispositivo());
        if (!camion.getId().equals(ruta.getCamionId())) {
            throw new IllegalArgumentException("El reporte GPS no corresponde al camion de la ruta");
        }
        if (ruta.getEstado() != EstadoRuta.INICIADA) {
            throw new IllegalArgumentException("La ruta no está en curso: solo se registran posiciones de rutas iniciadas");
        }
        ValidadorGps.validarDispositivo(camion.getDispositivoGPS(), reporte);

        if (ruta.getSeguimientoRuta() == null) {
            ruta.setSeguimientoRuta(new SeguimientoRuta());
        }

        ruta.getSeguimientoRuta().registrarReporte(reporte);
        rutaRepository.save(ruta);

        return SeguimientoRutaResponseDTO.desde(ruta, camion);
    }

    public SeguimientoRutaResponseDTO obtenerSeguimiento(String rutaId) {
        RutaReparto ruta = buscarRuta(rutaId);
        Camion camion = ruta.getCamionId() != null ? buscarCamion(ruta.getCamionId()) : null;
        return SeguimientoRutaResponseDTO.desde(ruta, camion);
    }

    private RutaReparto buscarRuta(String rutaId) {
        return rutaRepository.findById(rutaId)
            .orElseThrow(() -> new IllegalArgumentException("Ruta no encontrada: " + rutaId));
    }

    private Camion buscarCamion(String camionId) {
        return camionRepository.findById(camionId)
            .orElseThrow(() -> new IllegalArgumentException("Camion no encontrado: " + camionId));
    }

    private Camion autenticar(String identificadorDispositivo, String clave) {
        return camionRepository.findByDispositivoGPS_Identificador(identificadorDispositivo)
            .filter(camion -> camion.getDispositivoGPS().claveValida(clave))
            .orElseThrow(DispositivoNoAutorizadoException::new);
    }

    private RutaReparto buscarRutaActivaDelCamion(String camionId, String identificadorDispositivo) {
        return rutaRepository.findAll().stream()
            .filter(ruta -> ruta.getEstado() == EstadoRuta.INICIADA)
            .filter(ruta -> camionId.equals(ruta.getCamionId()))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(
                "No se encontro una ruta iniciada para el dispositivo GPS: " + identificadorDispositivo));
    }
}