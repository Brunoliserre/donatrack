package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.dto.ReporteGpsRequestDTO;
import ar.edu.utn.frba.dds.logistica.dto.SeguimientoRutaResponseDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.DispositivoGPS;
import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.ReporteUbicacion;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.SeguimientoRuta;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import org.springframework.stereotype.Service;

@Service
public class GpsService {

    private final RutaRepository rutaRepository;

    public GpsService(RutaRepository rutaRepository) {
        this.rutaRepository = rutaRepository;
    }

    public SeguimientoRutaResponseDTO registrarReporte(ReporteGpsRequestDTO request) {
        ReporteUbicacion reporte = request.aReporte();
        validarReporte(reporte);

        RutaReparto ruta = request.getRutaId() != null
                ? buscarRuta(request.getRutaId())
                : buscarRutaActivaPorDispositivo(reporte.getIdentificadorDispositivo());

        validarDispositivo(ruta, reporte);

        if (ruta.getSeguimientoRuta() == null) {
            ruta.setSeguimientoRuta(new SeguimientoRuta());
        }

        ruta.getSeguimientoRuta().registrarReporte(reporte);
        rutaRepository.guardar(ruta);

        return SeguimientoRutaResponseDTO.desde(ruta);
    }

    public SeguimientoRutaResponseDTO obtenerSeguimiento(Long rutaId) {
        return SeguimientoRutaResponseDTO.desde(buscarRuta(rutaId));
    }

    private RutaReparto buscarRuta(Long rutaId) {
        return rutaRepository.buscarPorId(rutaId)
                .orElseThrow(() -> new IllegalArgumentException("Ruta no encontrada: " + rutaId));
    }

    private RutaReparto buscarRutaActivaPorDispositivo(String identificadorDispositivo) {
        return rutaRepository.listarTodos().stream()
                .filter(ruta -> ruta.getEstado() == EstadoRuta.INICIADA)
                .filter(ruta -> ruta.getCamion() != null)
                .filter(ruta -> ruta.getCamion().getDispositivoGPS() != null)
                .filter(ruta -> identificadorDispositivo.equals(ruta.getCamion().getDispositivoGPS().getIdentificador()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontro una ruta iniciada para el dispositivo GPS: " + identificadorDispositivo));
    }

    private void validarReporte(ReporteUbicacion reporte) {
        if (reporte.getIdentificadorDispositivo() == null || reporte.getIdentificadorDispositivo().isBlank()) {
            throw new IllegalArgumentException("El identificador del dispositivo GPS es obligatorio");
        }

        if (!reporte.tieneCoordenadasValidas()) {
            throw new IllegalArgumentException("El reporte GPS contiene coordenadas invalidas");
        }

        if (!reporte.esReciente()) {
            throw new IllegalArgumentException("El reporte GPS no es reciente");
        }
    }

    private void validarDispositivo(RutaReparto ruta, ReporteUbicacion reporte) {
        if (ruta.getCamion() == null || ruta.getCamion().getDispositivoGPS() == null) {
            return;
        }

        DispositivoGPS dispositivo = ruta.getCamion().getDispositivoGPS();

        if (!dispositivo.estaActivo()) {
            throw new IllegalArgumentException("El dispositivo GPS del camion no esta activo");
        }

        if (!dispositivo.correspondeA(reporte)) {
            throw new IllegalArgumentException("El reporte GPS no corresponde al camion de la ruta");
        }
    }
}
