package ar.edu.utn.frba.dds.auth.invitations;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import ar.edu.utn.frba.dds.auth.accounts.AccountRepository.Account;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Cuenta y link de primer ingreso para quien la administración registró en el depósito: la persona no tiene cuenta,
 * así que se le crea una deshabilitada y el correo de bienvenida lleva un link para elegir la contraseña (o entra con
 * Google con ese mismo correo, ver GoogleLoginHandler). Del token solo se guarda el hash.
 */
@Service
public class InvitationService {
    static final Duration VIGENCIA = Duration.ofDays(7);
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final String issuer;

    public InvitationService(AccountRepository accounts, PasswordEncoder passwords, @Value("${auth.issuer}") String issuer) {
        this.accounts = accounts; this.passwords = passwords; this.issuer = issuer;
    }

    /** Devuelve el link de primer ingreso. Si la persona ya tenía una invitación pendiente, se genera un link nuevo. */
    public String invite(String email, String nombre, long donanteId) {
        if (email == null || !email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length() > 254) {
            throw new IllegalArgumentException("Correo inválido.");
        }
        if (nombre == null || nombre.isBlank() || nombre.length() > 200 || donanteId <= 0) {
            throw new IllegalArgumentException("Faltan el nombre o el donante.");
        }
        String accountId;
        try {
            // Contraseña aleatoria que nadie conoce: hasta el primer ingreso la cuenta está deshabilitada igual.
            accountId = accounts.invite(email, passwords.encode(token()), nombre.trim(), "DONANTE", donanteId);
        } catch (DuplicateKeyException exception) {
            Account existing = accounts.byEmail(email).orElseThrow(() -> exception);
            boolean mismaInvitacion = "INVITED".equals(existing.status()) && "DONANTE".equals(existing.role())
                    && Long.valueOf(donanteId).equals(existing.businessId());
            if (!mismaInvitacion) throw new ExistingAccountException();
            accountId = existing.id();
        }
        String token = token();
        accounts.saveInvitation(hash(token), accountId, LocalDateTime.now().plus(VIGENCIA));
        return issuer + "/auth/primer-ingreso?token=" + token;
    }

    public Optional<Account> pending(String token) {
        return token == null || token.isBlank() ? Optional.empty() : accounts.byInvitation(hash(token));
    }

    public void complete(String token, String password) {
        Account account = pending(token).orElseThrow(() -> new IllegalArgumentException("El link ya no es válido."));
        accounts.enableInvited(account.id(), passwords.encode(password));
    }

    private static String token() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /** El correo ya tiene una cuenta propia en DonaTrack: no se crea otra. */
    public static class ExistingAccountException extends RuntimeException {
        ExistingAccountException() { super("Ese correo ya tiene una cuenta en DonaTrack."); }
    }
}
