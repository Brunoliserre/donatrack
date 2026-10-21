package ar.edu.utn.frba.dds.web.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenDecoderFactory;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.*;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

/** Mantiene el ID token actual para RP-Initiated Logout después de renovar access/refresh tokens. */
@Component
public class RefreshIdentityUpdater {
    private final OidcIdTokenDecoderFactory decoders = new OidcIdTokenDecoderFactory();
    private final HttpServletRequest request;
    private final HttpServletResponse response;
    public RefreshIdentityUpdater(HttpServletRequest request, HttpServletResponse response) {
        this.request = request; this.response = response;
    }
    public void update(ClientRegistration registration, OAuth2AccessTokenResponse tokens) {
        Object raw = tokens.getAdditionalParameters().get("id_token");
        if (!(raw instanceof String encoded)) return; // El protocolo permite refresh sin nuevo ID token.
        var current = SecurityContextHolder.getContext().getAuthentication();
        if (!(current instanceof OAuth2AuthenticationToken oauth)
                || !(oauth.getPrincipal() instanceof OidcUser previous)) {
            throw new OAuth2AuthorizationException(new OAuth2Error("invalid_id_token"));
        }
        try {
            var jwt = decoders.createDecoder(registration).decode(encoded);
            if (!previous.getSubject().equals(jwt.getSubject())) {
                throw new IllegalArgumentException("El subject cambió durante la renovación");
            }
            var idToken = new OidcIdToken(encoded, jwt.getIssuedAt(), jwt.getExpiresAt(), jwt.getClaims());
            var parsed = new DefaultOidcUser(java.util.List.of(), idToken, "sub");
            var identity = WebIdentity.from(parsed);
            var user = new DefaultOidcUser(AuthorityUtils.createAuthorityList("ROLE_" + identity.role()), idToken, "sub");
            var authentication = new OAuth2AuthenticationToken(user, user.getAuthorities(), registration.getRegistrationId());
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            new HttpSessionSecurityContextRepository().saveContext(context, request, response);
        } catch (RuntimeException exception) {
            throw new OAuth2AuthorizationException(new OAuth2Error("invalid_id_token"), exception);
        }
    }
}
