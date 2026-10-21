package ar.edu.utn.frba.dds.web.security;

import java.util.Optional;

/** Access token del cliente OAuth2 autorizado. Nunca se envían tokens al HTML. */
public interface AccessTokenProvider {
    Optional<String> accessToken();
}
