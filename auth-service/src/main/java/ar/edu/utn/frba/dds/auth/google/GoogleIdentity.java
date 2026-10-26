package ar.edu.utn.frba.dds.auth.google;

import java.io.Serializable;

/** Quien entró con Google y todavía no tiene cuenta: espera en la sesión mientras completa sus datos. */
public record GoogleIdentity(String sub, String email, String nombre, String apellido, String nombreCompleto,
        String role) implements Serializable {
    public static final String SESSION_KEY = GoogleIdentity.class.getName();
}
