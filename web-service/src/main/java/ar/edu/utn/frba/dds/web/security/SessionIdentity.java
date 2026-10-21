package ar.edu.utn.frba.dds.web.security;

import java.util.Optional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SessionIdentity implements CurrentIdentity {
    @Override
    public Optional<WebIdentity> find() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof org.springframework.security.oauth2.core.oidc.user.OidcUser user) {
            return Optional.of(WebIdentity.from(user));
        }
        return Optional.empty();
    }
}
