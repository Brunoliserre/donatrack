package ar.edu.utn.frba.dds.logistica.config;

import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Autorización por propiedad sobre rutas y entregas. Una ruta lleva entregas de muchas personas, así que no se
 * niega la ruta entera: se devuelve una copia recortada a las entregas del solicitante. Un administrador ve todo;
 * una entidad, las entregas que son para ella; un donante, las de sus donaciones (se le pregunta a donaciones
 * cuáles son, y si no se puede averiguar se niega: nunca se muestra de más).
 */
@Component
public class AccesoPropio {
    private final DonacionesClient donaciones;

    public AccesoPropio(DonacionesClient donaciones) {
        this.donaciones = donaciones;
    }

    /** Las rutas recortadas a lo que el solicitante puede ver; las que quedan vacías se descartan. */
    public List<RutaReparto> visibles(List<RutaReparto> rutas, Authentication auth) {
        if (tieneRol(auth, "ADMIN")) return rutas;
        Predicate<Entrega> visible = entregasVisibles(auth);
        return rutas.stream().map(r -> r.soloEntregas(visible)).filter(r -> !r.getDestinos().isEmpty()).toList();
    }

    /** La ruta recortada; si no tiene ninguna entrega del solicitante, se le niega. */
    public RutaReparto visible(RutaReparto ruta, Authentication auth) {
        if (tieneRol(auth, "ADMIN")) return ruta;
        RutaReparto recortada = ruta.soloEntregas(entregasVisibles(auth));
        if (recortada.getDestinos().isEmpty()) {
            throw new AccessDeniedException("La ruta no tiene entregas del solicitante");
        }
        return recortada;
    }

    /** Para actuar sobre una entrega (confirmar la recepción): tiene que ser para la entidad que llama. */
    public void exigirEntrega(Entrega entrega, Authentication auth) {
        if (tieneRol(auth, "ADMIN")) return;
        if (!tieneRol(auth, "ENTIDAD") || !entregaEsDeLaEntidad(entrega, auth)) {
            throw new AccessDeniedException("La entrega no es del solicitante");
        }
    }

    private Predicate<Entrega> entregasVisibles(Authentication auth) {
        Long yo = businessId(auth);
        if (yo == null) return entrega -> false;
        if (tieneRol(auth, "ENTIDAD")) return entrega -> entregaEsDeLaEntidad(entrega, auth);
        if (tieneRol(auth, "DONANTE")) {
            Set<String> mias = idsDeMisDonaciones(yo);
            return entrega -> mias.contains(donacionDe(entrega));
        }
        return entrega -> false;
    }

    private Set<String> idsDeMisDonaciones(long donanteId) {
        try {
            return donaciones.idsDeDonacionesDelDonante(donanteId);
        } catch (RestClientException e) {
            // Fallar cerrado: sin saber cuáles son sus donaciones no se puede decidir qué mostrarle.
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo determinar las donaciones del donante", e);
        }
    }

    /** La entrega referencia su donación por donacionId; si falta, por el código de entrega (que es el mismo id). */
    private static String donacionDe(Entrega entrega) {
        return entrega.getDonacionId() != null ? entrega.getDonacionId() : entrega.getCodigoEntrega();
    }

    private static boolean entregaEsDeLaEntidad(Entrega entrega, Authentication auth) {
        Long yo = businessId(auth);
        if (yo == null || entrega == null || entrega.getEntidadBeneficiariaId() == null) return false;
        try {
            return yo == Long.parseLong(entrega.getEntidadBeneficiariaId().trim());
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean tieneRol(Authentication auth, String rol) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> ("ROLE_" + rol).equals(a.getAuthority()));
    }

    /** El id del perfil de negocio del solicitante; null si el token no lo trae o no es numérico. */
    private static Long businessId(Authentication auth) {
        if (!(auth instanceof JwtAuthenticationToken jwt)) return null;
        try {
            return Long.parseLong(jwt.getToken().getClaimAsString("business_id"));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
