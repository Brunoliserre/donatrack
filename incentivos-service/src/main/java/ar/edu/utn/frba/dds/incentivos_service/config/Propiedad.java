package ar.edu.utn.frba.dds.incentivos_service.config;

import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

/**
 * Autorización por propiedad: el id que viene en la ruta tiene que ser el business_id del token
 * (el id del perfil de quien llama). El rol por sí solo no alcanza para ver datos ajenos.
 */
final class Propiedad {
    private Propiedad() { }

    /** Un administrador accede siempre; quien tiene el rol indicado, solo si el id de la ruta es el suyo. */
    static AuthorizationManager<RequestAuthorizationContext> adminOPropio(String rol, String variable) {
        return (authentication, context) -> {
            Authentication auth = authentication.get();
            if (auth == null || !auth.isAuthenticated()) return new AuthorizationDecision(false);
            if (tieneRol(auth, "ADMIN")) return new AuthorizationDecision(true);
            return new AuthorizationDecision(tieneRol(auth, rol) && mismoId(auth, context.getVariables().get(variable)));
        };
    }

    /** Solo un administrador y solo si el id de la ruta es el suyo (la acción queda atribuida a quien la hace). */
    static AuthorizationManager<RequestAuthorizationContext> adminPropio(String variable) {
        return (authentication, context) -> {
            Authentication auth = authentication.get();
            return new AuthorizationDecision(auth != null && auth.isAuthenticated() && tieneRol(auth, "ADMIN")
                    && mismoId(auth, context.getVariables().get(variable)));
        };
    }

    private static boolean tieneRol(Authentication auth, String rol) {
        return auth.getAuthorities().stream().anyMatch(a -> ("ROLE_" + rol).equals(a.getAuthority()));
    }

    /** Compara como números: sin business_id, o con un id que no es numérico, se deniega. */
    private static boolean mismoId(Authentication auth, String valorDeLaRuta) {
        if (!(auth instanceof JwtAuthenticationToken jwt)) return false;
        try {
            return Long.parseLong(jwt.getToken().getClaimAsString("business_id")) == Long.parseLong(valorDeLaRuta);
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
