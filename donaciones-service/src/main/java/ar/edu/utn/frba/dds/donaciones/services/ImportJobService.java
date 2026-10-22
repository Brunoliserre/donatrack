package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.dto.EstadoImportJob;
import ar.edu.utn.frba.dds.donaciones.dto.ImportJobResponse;
import ar.edu.utn.frba.dds.donaciones.dto.ImportacionDonantesResponse;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ImportJobService {

    private static final Logger LOG = LoggerFactory.getLogger(ImportJobService.class);
    private static final String BOM = "\uFEFF";
    private static final Duration RETENCION = Duration.ofHours(24);

    private final AdministradorService administradorService;
    private final ExecutorService executor;
    private final Map<UUID, Job> jobs = new ConcurrentHashMap<>();

    public ImportJobService(AdministradorService administradorService,
                            @Qualifier("importTaskExecutor") ExecutorService executor) {
        this.administradorService = administradorService;
        this.executor = executor;
    }

    public ImportJobResponse iniciar(long adminId, byte[] contenido, String nombreArchivo) {
        if (contenido == null || contenido.length == 0) {
            throw new IllegalArgumentException("El archivo CSV está vacío.");
        }
        String archivo = nombreArchivo == null || nombreArchivo.isBlank() ? "donantes.csv" : nombreArchivo;
        Job job = new Job(UUID.randomUUID(), adminId, archivo, contarFilas(contenido));
        jobs.put(job.id(), job);

        try {
            executor.execute(() -> ejecutar(job, contenido));
        } catch (RejectedExecutionException e) {
            jobs.remove(job.id());
            throw new IllegalStateException("No se pudo iniciar la importación. Intentá nuevamente.", e);
        }

        return job.snapshot();
    }

    public Optional<ImportJobResponse> estado(UUID id, long adminId) {
        return jobs.values().stream()
                .filter(job -> job.id().equals(id) && job.adminId() == adminId)
                .findFirst()
                .map(Job::snapshot);
    }

    @Scheduled(fixedDelay = 3_600_000)
    public void limpiarJobsFinalizados() {
        Instant limite = Instant.now().minus(RETENCION);
        jobs.entrySet().removeIf(entry -> {
            Instant finalizadoEn = entry.getValue().finalizadoEn();
            return finalizadoEn != null && finalizadoEn.isBefore(limite);
        });
    }

    private void ejecutar(Job job, byte[] contenido) {
        job.iniciar();
        try {
            ImportacionDonantesResponse resultado = administradorService.importarDonantes(
                    new ByteArrayInputStream(contenido), job.nombreArchivo(), job::actualizarFilasLeidas);
            job.completar(resultado);
        } catch (Exception e) {
            LOG.error("Falló la importación {} del administrador {}", job.id(), job.adminId(), e);
            job.fallar(mensajeError(e));
        }
    }

    private String mensajeError(Exception e) {
        String mensaje = e.getMessage();
        if (mensaje != null && mensaje.contains("Error al leer el archivo CSV")) {
            return "No se pudo leer el archivo CSV. Verificá que esté codificado en UTF-8.";
        }
        return "No se pudo completar la importación. No se guardaron cambios.";
    }

    private int contarFilas(byte[] contenido) {
        List<String> lineas = new String(contenido, StandardCharsets.UTF_8)
                .lines()
                .map(linea -> linea.startsWith(BOM) ? linea.substring(BOM.length()) : linea)
                .filter(linea -> !linea.isBlank())
                .toList();
        if (lineas.isEmpty()) {
            return 0;
        }
        String primeraColumna = lineas.get(0).split(",", 2)[0].trim();
        int total = lineas.size();
        return primeraColumna.equalsIgnoreCase("TipoPersona") ? total - 1 : total;
    }

    private static final class Job {

        private final UUID id;
        private final long adminId;
        private final String nombreArchivo;
        private final int totalFilas;
        private EstadoImportJob estado = EstadoImportJob.EN_COLA;
        private int filasLeidas;
        private Instant finalizadoEn;
        private ImportacionDonantesResponse resultado;
        private String error;

        private Job(UUID id, long adminId, String nombreArchivo, int totalFilas) {
            this.id = id;
            this.adminId = adminId;
            this.nombreArchivo = nombreArchivo;
            this.totalFilas = totalFilas;
        }

        private UUID id() {
            return id;
        }

        private long adminId() {
            return adminId;
        }

        private String nombreArchivo() {
            return nombreArchivo;
        }

        private synchronized Instant finalizadoEn() {
            return finalizadoEn;
        }

        private synchronized void iniciar() {
            estado = EstadoImportJob.EN_PROCESO;
        }

        private synchronized void actualizarFilasLeidas(int filas) {
            if (filas > filasLeidas) {
                filasLeidas = filas;
            }
        }

        private synchronized void completar(ImportacionDonantesResponse resultado) {
            this.resultado = resultado;
            this.filasLeidas = resultado.procesados() + resultado.omitidos();
            this.estado = EstadoImportJob.COMPLETADA;
            this.finalizadoEn = Instant.now();
        }

        private synchronized void fallar(String mensaje) {
            this.error = mensaje;
            this.estado = EstadoImportJob.FALLIDA;
            this.finalizadoEn = Instant.now();
        }

        private synchronized ImportJobResponse snapshot() {
            return new ImportJobResponse(id, estado, nombreArchivo, totalFilas, filasLeidas, resultado, error);
        }
    }
}
