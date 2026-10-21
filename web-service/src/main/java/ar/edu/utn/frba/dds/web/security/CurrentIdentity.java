package ar.edu.utn.frba.dds.web.security;

import java.util.Optional;

public interface CurrentIdentity {
    Optional<WebIdentity> find();

    default WebIdentity require() {
        return find().orElseThrow(() -> new org.springframework.security.access.AccessDeniedException(
                "Se requiere una identidad de usuario."));
    }
}
