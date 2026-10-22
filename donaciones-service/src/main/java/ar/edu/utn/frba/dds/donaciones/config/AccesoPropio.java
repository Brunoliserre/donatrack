package ar.edu.utn.frba.dds.donaciones.config;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Autorización por propiedad sobre recursos que se identifican por su propio id (no por el del dueño): para saber
 * de quién es una donación o una necesidad hay que cargarla. Administradores y servicios ven todo; un donante, solo
 * sus donaciones; una entidad, las donaciones que le asignaron y sus propias necesidades.
 * Complementa a Propiedad, que resuelve los casos en que el id del dueño ya viene en la ruta.
 */
@Component
public class AccesoPropio {

    public void exigirDonacion(Donacion donacion, Authentication auth) {
        if (!puedeVer(donacion, auth)) throw new AccessDeniedException("La donación no es del solicitante");
    }

    public void exigirNecesidad(Necesidad necesidad, Authentication auth) {
        if (!puedeModificar(necesidad, auth)) throw new AccessDeniedException("La necesidad no es del solicitante");
    }

    /** Solo las donaciones que el solicitante puede ver; el filtro por query param no alcanza para acotar. */
    public List<Donacion> visibles(List<Donacion> donaciones, Authentication auth) {
        return donaciones.stream().filter(d -> puedeVer(d, auth)).toList();
    }

    boolean puedeVer(Donacion donacion, Authentication auth) {
        if (auth == null || donacion == null) return false;
        if (tieneRol(auth, "ADMIN") || tieneRol(auth, "SERVICE")) return true;
        Long yo = businessId(auth);
        if (yo == null) return false;
        if (tieneRol(auth, "DONANTE")) {
            return donacion.getDonante() != null && yo.equals(donacion.getDonante().getId());
        }
        if (tieneRol(auth, "ENTIDAD")) {
            var asignacion = donacion.getAsignacion();
            EntidadBeneficiaria destino = asignacion == null || asignacion.getNecesidad() == null
                    ? null : asignacion.getNecesidad().getEntidadBeneficiaria();
            return destino != null && yo.equals(destino.getId());
        }
        return false;
    }

    boolean puedeModificar(Necesidad necesidad, Authentication auth) {
        if (auth == null || necesidad == null) return false;
        if (tieneRol(auth, "ADMIN")) return true;
        Long yo = businessId(auth);
        if (yo == null || !tieneRol(auth, "ENTIDAD")) return false;
        EntidadBeneficiaria duena = necesidad.getEntidadBeneficiaria();
        return duena != null && yo.equals(duena.getId());
    }

    private static boolean tieneRol(Authentication auth, String rol) {
        return auth.getAuthorities().stream().anyMatch(a -> ("ROLE_" + rol).equals(a.getAuthority()));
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
