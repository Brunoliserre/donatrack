package ar.edu.utn.frba.dds.auth.passwords;

import java.nio.charset.StandardCharsets;

/** Reglas de una contraseña nueva elegida desde un link (primer ingreso o recuperación); las mismas del registro. */
public final class PasswordRules {
    private PasswordRules() { }

    /** El motivo por el que no sirve, o null si sirve. */
    public static String error(String password, String confirmPassword) {
        if (password == null || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return "La contraseña debe tener entre 8 y 72 caracteres.";
        }
        return password.equals(confirmPassword) ? null : "Las contraseñas no coinciden.";
    }
}
