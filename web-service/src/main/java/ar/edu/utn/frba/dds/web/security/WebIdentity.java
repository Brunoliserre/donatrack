package ar.edu.utn.frba.dds.web.security;

import java.io.Serializable;

/** Identidad de presentación, independiente del proveedor de autenticación. */
public final class WebIdentity implements Serializable {
    private final String subject;
    private final String nombre;
    private final Role role;
    private final Long businessId;

    public WebIdentity(String subject, String nombre, Role role, Long businessId) {
        this.subject = subject;
        this.nombre = nombre;
        this.role = role;
        this.businessId = businessId;
    }

    public enum Role { ADMIN, DONANTE, ENTIDAD, CHOFER }

    public static WebIdentity from(org.springframework.security.oauth2.core.oidc.user.OidcUser user) {
        try {
            String role = user.getIdToken().getClaimAsString("role");
            Object claim = user.getIdToken().getClaim("business_id");
            long id = Long.parseLong(String.valueOf(claim));
            if (id <= 0) throw new IllegalArgumentException("Perfil inválido");
            return new WebIdentity(user.getSubject(), user.getIdToken().getClaimAsString("name"),
                    Role.valueOf(role), id);
        } catch (RuntimeException exception) {
            throw new org.springframework.security.oauth2.core.OAuth2AuthenticationException(
                    new org.springframework.security.oauth2.core.OAuth2Error("invalid_profile"), exception);
        }
    }

    public String home() {
        return switch (role) {
            case ADMIN -> "/admin/estado-donaciones";
            case DONANTE -> "/donante/donaciones";
            case ENTIDAD -> "/entidad/necesidades";
            case CHOFER -> "/chofer/rutas";
        };
    }

    public String subject() { return subject; }
    public String nombre() { return nombre; }
    public Role role() { return role; }
    public Long businessId() { return businessId; }
}
