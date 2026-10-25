package ar.edu.utn.frba.dds.logistica.controllers;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.FotoEntrega;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.EvidenciaFotosService;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/public")
public class GaleriaPublicaController {
    private final RutaRepository rutas;
    private final EvidenciaFotosService evidencias;
    public GaleriaPublicaController(RutaRepository rutas, EvidenciaFotosService evidencias) { this.rutas = rutas; this.evidencias = evidencias; }
    @GetMapping("/galeria") public List<ItemGaleria> galeria(@RequestParam(defaultValue = "12") int limit) {
        int limitado = Math.max(1, Math.min(limit, 24));
        return rutas.findAll().stream().flatMap(r -> r.obtenerEntregas().stream()).filter(e -> e.getEstado() == EstadoEntrega.ENTREGADA)
                .flatMap(e -> e.getFotos().stream().filter(FotoEntrega::isPublicada).map(f -> new ItemGaleria(f.getId(), e.getEntidadBeneficiariaNombre(), e.getFechaHoraEntrega()))).limit(limitado).toList();
    }
    @GetMapping("/fotos/{fotoId}") public ResponseEntity<byte[]> foto(@PathVariable String fotoId) throws IOException {
        var foto = evidencias.fotoPublica(fotoId);
        try (var contenido = foto.contenido()) { return ResponseEntity.ok().contentType(MediaType.parseMediaType(foto.contentType())).cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic()).body(contenido.readAllBytes()); }
    }
    public record ItemGaleria(String fotoId, String entidad, LocalDateTime fechaEntrega) { }
}
