package ar.edu.utn.frba.dds.web.services;

import ar.edu.utn.frba.dds.web.clients.DonacionesClient;
import ar.edu.utn.frba.dds.web.clients.LogisticaClient;
import ar.edu.utn.frba.dds.web.viewmodels.CamionView;
import ar.edu.utn.frba.dds.web.viewmodels.EntregaView;
import ar.edu.utn.frba.dds.web.viewmodels.AssignedDonation;
import ar.edu.utn.frba.dds.web.clients.ApiException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class SeguimientoService {
    private final DonacionesClient donaciones;
    private final LogisticaClient logistica;

    public SeguimientoService(DonacionesClient donaciones, LogisticaClient logistica) {
        this.donaciones = donaciones;
        this.logistica = logistica;
    }

    public List<EntregaView> paraDonante(long id) {
        Set<String> propias = donaciones.donaciones(id, null, null).stream()
                .filter(d -> d.donante() != null && Long.valueOf(id).equals(d.donante().id()))
                .map(d -> String.valueOf(d.id())).collect(Collectors.toSet());
        return entregas().stream().filter(e -> propias.contains(e.entrega().donacionId())).toList();
    }

    public List<EntregaView> paraEntidad(long id) {
        return entregas().stream()
                .filter(e -> String.valueOf(id).equals(e.entrega().entidadBeneficiariaId())).toList();
    }

    public List<AssignedDonation> donacionesEntidad(long id) {
        // La pertenencia se determina por ID de entidad en logística, nunca por el nombre.
        return paraEntidad(id).stream().map(envio -> {
            String estado = envio.entrega().estado();
            if ("NO_RECIBIDA".equals(estado) || "NO_SATISFACTORIA".equals(estado)) {
                return new AssignedDonation(envio, null, null);
            }
            String donacionId = envio.entrega().donacionId();
            try {
                if (donacionId == null) return new AssignedDonation(envio, null, "Entrega sin referencia de donación.");
                return new AssignedDonation(envio, donaciones.donacion(Long.parseLong(donacionId)), null);
            } catch (NumberFormatException exception) {
                return new AssignedDonation(envio, null, "Referencia de donación no compatible con la API.");
            } catch (ApiException exception) {
                if (exception.status() == 403) {
                    return new AssignedDonation(envio, null, null);
                }
                return new AssignedDonation(envio, null, exception.getMessage());
            }
        }).toList();
    }

    public void recepcion(long entidadId, String ruta, String entrega, boolean recibida, String motivo) {
        boolean propia = paraEntidad(entidadId).stream().anyMatch(e -> e.rutaId().equals(ruta)
                && entrega.equals(e.entrega().id()));
        if (!propia) {
            throw new AccessDeniedException("La entrega no pertenece a esta entidad.");
        }
        logistica.recepcion(ruta, entrega, recibida, motivo);
    }

    public List<ar.edu.utn.frba.dds.web.dto.LogisticaDtos.Foto> cargarFotos(long entidadId, String ruta,
            String entrega, List<MultipartFile> fotos) {
        EntregaView propia = entregaPropia(entidadId, ruta, entrega);
        return logistica.cargarFotos(ruta, entrega, fotos);
    }

    public void publicarFoto(long entidadId, String ruta, String entrega, String fotoId, boolean publicada) {
        EntregaView propia = entregaPropia(entidadId, ruta, entrega);
        if (!"ENTREGADA".equals(propia.entrega().estado())) {
            throw new AccessDeniedException("Solo se pueden gestionar fotos de entregas confirmadas.");
        }
        logistica.publicarFoto(ruta, entrega, fotoId, publicada);
    }

    public List<CamionView> camionesDeDonante(long id) {
        return camiones(paraDonante(id));
    }

    public List<CamionView> camionesDeEntidad(long id) {
        return camiones(paraEntidad(id));
    }

    /**
     * Un camión por cada ruta iniciada que todavía lleva alguna entrega pendiente de la persona. Cada ruta se
     * consulta por separado: si una falla, queda con su mensaje y no afecta a las demás ni a la página.
     */
    public List<CamionView> camiones(List<EntregaView> entregas) {
        Map<String, int[]> porCamion = new HashMap<>();   // camión -> {entregas de la persona, completadas}
        Map<String, int[]> porRutaCuentas = new HashMap<>();   // ruta -> lo mismo, para rutas sin camión conocido
        Map<String, String> rutasActivas = new LinkedHashMap<>();   // ruta -> id interno de su camión
        for (EntregaView e : entregas) {
            boolean terminada = finalizada(e.entrega().estado());
            if (e.camionId() != null) contar(porCamion, e.camionId(), terminada);
            if (e.rutaId() != null) contar(porRutaCuentas, e.rutaId(), terminada);
            if ("INICIADA".equals(e.estadoRuta()) && e.rutaId() != null && !terminada) {
                rutasActivas.putIfAbsent(e.rutaId(), e.camionId());
            }
        }
        // Un camión físico está en un solo lugar: sus rutas se unen. Las rutas sin camión conocido quedan aparte.
        Map<String, CamionView> grupos = new LinkedHashMap<>();
        Map<String, int[]> cuentasDelGrupo = new HashMap<>();
        rutasActivas.forEach((ruta, camionId) -> {
            String clave = camionId != null ? "camion:" + camionId : "ruta:" + ruta;
            grupos.merge(clave, camion(ruta, camionId), CamionView::unidoCon);
            cuentasDelGrupo.putIfAbsent(clave, camionId != null ? porCamion.get(camionId) : porRutaCuentas.get(ruta));
        });
        grupos.replaceAll((clave, vista) -> vista.conCuentas(cuentasDelGrupo.get(clave)[0], cuentasDelGrupo.get(clave)[1]));
        return List.copyOf(grupos.values());
    }

    /** Las entregas en camino: las que se siguen en el mapa. El resto (entregadas, pendientes…) va en otra tabla. */
    public List<EntregaView> enTraslado(List<EntregaView> entregas) {
        return entregas.stream().filter(e -> "EN_TRASLADO".equals(e.entrega().estado())).toList();
    }

    public List<EntregaView> otras(List<EntregaView> entregas) {
        return entregas.stream().filter(e -> !"EN_TRASLADO".equals(e.entrega().estado())).toList();
    }

    private static void contar(Map<String, int[]> cuentas, String clave, boolean terminada) {
        int[] c = cuentas.computeIfAbsent(clave, k -> new int[2]);
        c[0]++;
        if (terminada) c[1]++;
    }

    /**
     * Para que la plantilla encuentre el camión de cada entrega: por su ruta si está activa y, si no (una ruta cuyas
     * entregas ya terminaron), por el id de su camión, así una entrega entregada no parece de otro camión.
     */
    public Map<String, CamionView> porRuta(List<EntregaView> entregas, List<CamionView> camiones) {
        Map<String, CamionView> porRuta = new LinkedHashMap<>();
        Map<String, CamionView> porCamion = new HashMap<>();
        for (CamionView camion : camiones) {
            camion.rutaIds().forEach(ruta -> porRuta.putIfAbsent(ruta, camion));
            if (camion.camionId() != null) porCamion.putIfAbsent(camion.camionId(), camion);
        }
        for (EntregaView e : entregas) {
            if (e.rutaId() != null && e.camionId() != null && porCamion.containsKey(e.camionId())) {
                porRuta.putIfAbsent(e.rutaId(), porCamion.get(e.camionId()));
            }
        }
        return porRuta;
    }

    private CamionView camion(String rutaId, String camionId) {
        try {
            return CamionView.de(rutaId, camionId, logistica.seguimiento(rutaId));
        } catch (ApiException exception) {
            return CamionView.conError(rutaId, camionId, exception.getMessage());
        }
    }

    private static boolean finalizada(String estadoEntrega) {
        return "ENTREGADA".equals(estadoEntrega) || "NO_RECIBIDA".equals(estadoEntrega)
                || "NO_SATISFACTORIA".equals(estadoEntrega);
    }

    private EntregaView entregaPropia(long entidadId, String ruta, String entrega) {
        return paraEntidad(entidadId).stream().filter(e -> ruta.equals(e.rutaId()) && entrega.equals(e.entrega().id()))
                .findFirst().orElseThrow(() -> new AccessDeniedException("La entrega no pertenece a esta entidad."));
    }

    private List<EntregaView> entregas() {
        return logistica.rutas().stream().flatMap(r -> r.destinos().stream()
                .flatMap(d -> d.entregas().stream())
                .map(e -> new EntregaView(r.id(), r.camionId(), r.estado(), e))).toList();
    }
}
