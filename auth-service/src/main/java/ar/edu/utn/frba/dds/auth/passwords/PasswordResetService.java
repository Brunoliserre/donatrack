package ar.edu.utn.frba.dds.auth.passwords;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import ar.edu.utn.frba.dds.auth.accounts.AccountRepository.Account;
import ar.edu.utn.frba.dds.auth.accounts.Tokens;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Recuperar la contraseña: se manda por correo un link de un solo uso que vence en una hora. Quien lo pide ve siempre
 * la misma respuesta, tenga cuenta o no, para no revelar qué correos están registrados.
 * También sirve a quien la administración registró en el depósito y perdió (o dejó vencer) su link de primer ingreso:
 * al elegir la contraseña, la cuenta queda habilitada.
 */
@Service
public class PasswordResetService {
    static final Duration VIGENCIA = Duration.ofHours(1);
    /** Como máximo, tantos links por cuenta cada 15 minutos. */
    static final int MAXIMO_POR_CUARTO_DE_HORA = 3;

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final NotificacionesClient notificaciones;
    private final String issuer;

    public PasswordResetService(AccountRepository accounts, PasswordEncoder passwords,
            NotificacionesClient notificaciones, @Value("${auth.issuer}") String issuer) {
        this.accounts = accounts; this.passwords = passwords; this.notificaciones = notificaciones; this.issuer = issuer;
    }

    public void request(String email) {
        if (email == null || email.isBlank() || email.length() > 254) return;
        Optional<Account> account = accounts.byEmail(email)
                .filter(a -> "ACTIVE".equals(a.status()) || "INVITED".equals(a.status()));
        if (account.isEmpty()) return;
        Account cuenta = account.get();
        if (accounts.resetsSince(cuenta.id(), LocalDateTime.now().minusMinutes(15)) >= MAXIMO_POR_CUARTO_DE_HORA) return;
        String token = Tokens.random();
        accounts.saveReset(Tokens.hash(token), cuenta.id(), LocalDateTime.now().plus(VIGENCIA));
        notificaciones.enviarEmail("RECUPERAR_CONTRASENA", cuenta.email(), "Hola " + cuenta.displayName()
                + ". Pediste restablecer tu contraseña de DonaTrack. Elegí una nueva desde este link (vale 1 hora): "
                + issuer + "/auth/restablecer?token=" + token
                + " . Si no fuiste vos, ignorá este correo: tu contraseña no cambia.");
    }

    public Optional<Account> pending(String token) {
        return token == null || token.isBlank() ? Optional.empty() : accounts.byReset(Tokens.hash(token));
    }

    public void reset(String token, String password) {
        Account account = pending(token).orElseThrow(() -> new IllegalArgumentException("El link ya no es válido."));
        accounts.resetPassword(account.id(), passwords.encode(password));
    }
}
