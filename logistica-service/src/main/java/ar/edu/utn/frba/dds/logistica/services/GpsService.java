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

    public SeguimientoRutaResponseDTO registrarReporte(ReporteGpsRequestDTO request) {
        ReporteUbicacion reporte = request.aReporte();
        ValidadorGps.validarReporte(reporte);

        RutaReparto ruta = request.getRutaId() != null
            ? buscarRuta(request.getRutaId())
            : buscarRutaActivaPorDispositivo(reporte.getIdentificadorDispositivo());

        Camion camion = ruta.getCamionId() != null ? buscarCamion(ruta.getCamionId()) : null;
        if (camion != null) {
            ValidadorGps.validarDispositivo(camion.getDispositivoGPS(), reporte);
        }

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

    private RutaReparto buscarRutaActivaPorDispositivo(String identificadorDispositivo) {
        return rutaRepository.findAll().stream()
            .filter(ruta -> ruta.getEstado() == EstadoRuta.INICIADA)
            .filter(ruta -> ruta.getCamionId() != null)
            .filter(ruta -> {
                Camion camion = buscarCamion(ruta.getCamionId());
                return camion.getDispositivoGPS() != null
                    && identificadorDispositivo.equals(camion.getDispositivoGPS().getIdentificador());
            })
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(
                "No se encontro una ruta iniciada para el dispositivo GPS: " + identificadorDispositivo));
    }
}