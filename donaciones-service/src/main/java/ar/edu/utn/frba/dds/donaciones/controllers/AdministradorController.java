package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.dto.CargaDonacionRequest;
import ar.edu.utn.frba.dds.donaciones.dto.ImportJobResponse;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Administrador;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.services.AdministradorService;
import ar.edu.utn.frba.dds.donaciones.services.ImportJobService;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/administradores")
public class AdministradorController {

    private final AdministradorService administradorService;
    private final ImportJobService importJobService;

    public AdministradorController(AdministradorService administradorService,
                                   ImportJobService importJobService) {
        this.administradorService = administradorService;
        this.importJobService = importJobService;
    }

    @GetMapping
    public List<Administrador> listar() {
        return administradorService.listarTodos();
    }

    @GetMapping("/{id}")
    public Administrador obtener(@PathVariable Long id) {
        return administradorService.buscarPorId(id);
    }

    @PostMapping
    public Administrador registrar(@RequestBody Administrador administrador) {
        return administradorService.registrar(administrador);
    }

    @PutMapping("/{id}")
    public Administrador actualizar(@PathVariable Long id, @RequestBody Administrador administrador) {
        return administradorService.actualizar(id, administrador);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        administradorService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/registrar-donante")
    public Donante registrarDonante(@PathVariable Long id, @RequestBody Donante donante) {
        administradorService.registrarDonante(donante);
        return donante;
    }

    @PostMapping("/{id}/carga-donacion/{donanteId}")
    public List<Donacion> registrarCargaDonacion(@PathVariable Long id,
                                                  @PathVariable Long donanteId,
                                                  @RequestBody CargaDonacionRequest carga) {
        return administradorService.registrarCargaDonacion(donanteId, carga.aCargaDonacion());
    }

    @PostMapping(value = "/{id}/importar-donantes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportJobResponse> importarDonantes(@PathVariable Long id,
                                                              @RequestPart(value = "archivo", required = false)
                                                              MultipartFile archivo) throws IOException {
        validarArchivo(archivo);
        ImportJobResponse job;
        try {
            job = importJobService.iniciar(id, archivo.getBytes(), nombreArchivo(archivo));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage(), e);
        }
        return ResponseEntity.accepted()
                .location(URI.create("/administradores/" + id + "/importar-donantes/" + job.id()))
                .body(job);
    }

    @GetMapping("/{id}/importar-donantes/{jobId}")
    public ImportJobResponse estadoImportacion(@PathVariable Long id, @PathVariable UUID jobId) {
        return importJobService.estado(jobId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Void> archivoDemasiadoGrande() {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).build();
    }

    private void validarArchivo(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccioná un archivo CSV.");
        }
        if (!nombreArchivo(archivo).toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo debe tener extensión .csv.");
        }
    }

    private String nombreArchivo(MultipartFile archivo) {
        String original = archivo.getOriginalFilename();
        if (!StringUtils.hasText(original)) {
            return "donantes.csv";
        }
        String limpio = StringUtils.cleanPath(original);
        return StringUtils.hasText(limpio) ? limpio : "donantes.csv";
    }

    @PostMapping("/{id}/marcar-vencida/{donacionId}")
    public Donacion marcarDonacionVencida(@PathVariable Long id,
                                           @PathVariable Long donacionId,
                                           @RequestBody Map<String, String> body) {
        return administradorService.marcarDonacionVencida(donacionId, body.getOrDefault("justificacion", ""));
    }
}
