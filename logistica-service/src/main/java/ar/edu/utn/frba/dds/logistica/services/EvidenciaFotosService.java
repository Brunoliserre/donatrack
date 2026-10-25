package ar.edu.utn.frba.dds.logistica.services;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.FotoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.storage.AlmacenFotos;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EvidenciaFotosService {
    private static final int MAX_FOTOS = 5;
    private static final long MAX_TAMANIO = 5 * 1024 * 1024;
    private static final Set<String> TIPOS_PERMITIDOS = Set.of("image/jpeg", "image/png", "image/webp");
    private final RutaRepository rutas;
    private final AlmacenFotos almacen;

    public EvidenciaFotosService(RutaRepository rutas, AlmacenFotos almacen) { this.rutas = rutas; this.almacen = almacen; }

    public List<FotoEntrega> cargar(String entregaId, List<MultipartFile> archivos) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = ruta.buscarEntrega(entregaId).orElseThrow();
        if (entrega.getEstado() != EstadoEntrega.EN_TRASLADO) throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se pueden cargar fotos durante el traslado");
        if (archivos == null || archivos.isEmpty() || archivos.stream().anyMatch(MultipartFile::isEmpty)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe adjuntar al menos una imagen");
        if (entrega.getFotos().size() + archivos.size() > MAX_FOTOS) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Una entrega admite como máximo " + MAX_FOTOS + " fotos");
        for (MultipartFile archivo : archivos) {
            validar(archivo);
            String id = UUID.randomUUID().toString();
            String key = "evidencias/" + entregaId + "/" + id + extension(archivo.getContentType());
            try (InputStream contenido = archivo.getInputStream()) { almacen.guardar(key, contenido, archivo.getSize(), archivo.getContentType()); }
            catch (IOException e) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo almacenar la foto", e); }
            entrega.agregarFoto(new FotoEntrega(id, key, archivo.getContentType(), archivo.getSize()));
        }
        rutas.save(ruta);
        return entrega.getFotos();
    }

    public void publicar(String entregaId, String fotoId, boolean publicada) {
        RutaReparto ruta = buscarRutaPorEntrega(entregaId);
        Entrega entrega = ruta.buscarEntrega(entregaId).orElseThrow();
        if (entrega.getEstado() != EstadoEntrega.ENTREGADA) throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se publican fotos de entregas confirmadas");
        entrega.getFotos().stream().filter(f -> fotoId.equals(f.getId())).findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto no encontrada")).setPublicada(publicada);
        rutas.save(ruta);
    }

    public FotoConContenido fotoPublica(String fotoId) {
        for (RutaReparto ruta : rutas.findAll()) for (Entrega entrega : ruta.obtenerEntregas()) for (FotoEntrega foto : entrega.getFotos()) {
            if (entrega.getEstado() == EstadoEntrega.ENTREGADA && foto.isPublicada() && fotoId.equals(foto.getId())) try {
                return new FotoConContenido(foto.getContentType(), almacen.descargar(foto.getStorageKey()));
            } catch (IOException e) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo recuperar la foto", e); }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto no encontrada");
    }

    private RutaReparto buscarRutaPorEntrega(String entregaId) { return rutas.findAll().stream().filter(r -> r.buscarEntrega(entregaId).isPresent()).findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entrega no encontrada")); }
    private static void validar(MultipartFile archivo) { if (archivo.getSize() > MAX_TAMANIO || !TIPOS_PERMITIDOS.contains(archivo.getContentType())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La imagen debe ser JPEG, PNG o WebP y pesar hasta 5 MB"); }
    private static String extension(String contentType) { return switch (contentType) { case "image/jpeg" -> ".jpg"; case "image/png" -> ".png"; default -> ".webp"; }; }
    public record FotoConContenido(String contentType, InputStream contenido) { }
}
