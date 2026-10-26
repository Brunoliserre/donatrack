package ar.edu.utn.frba.dds.auth.registration;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import jakarta.validation.Validator;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class RegistrationService {
    private final AccountRepository accounts;
    private final ProfileProvisioner profiles;
    private final PasswordEncoder passwords;
    private final Validator validator;

    public RegistrationService(AccountRepository accounts, ProfileProvisioner profiles,
            PasswordEncoder passwords, Validator validator) {
        this.accounts = accounts; this.profiles = profiles; this.passwords = passwords; this.validator = validator;
    }
    /** Devuelve el id de la cuenta creada. */
    public String register(RegistrationForm form) {
        if (!validator.validate(form).isEmpty()) throw new RegistrationException("Revisá los datos del formulario.");
        String accountId;
        try {
            // Reserva confirmada antes del HTTP: impide duplicados concurrentes por email.
            accountId = accounts.reserve(form.getEmail(), passwords.encode(form.getPassword()), form.displayName());
        } catch (DuplicateKeyException exception) {
            boolean invitada = accounts.byEmail(form.getEmail()).filter(a -> "INVITED".equals(a.status())).isPresent();
            throw new RegistrationException(invitada
                    ? "Ya te registraron en DonaTrack al acercar una donación. Ingresá con el link del correo de bienvenida "
                        + "o con Google usando este correo."
                    : "El correo ya está registrado o tiene un alta pendiente de completar.");
        }
        try {
            long businessId = profiles.create(form);
            accounts.activate(accountId, form.getRole(), businessId);
            return accountId;
        } catch (RuntimeException exception) {
            // Sin transacción distribuida ni idempotencia en la API: no repetir ni borrar a ciegas el alta remota.
            accounts.provisioningFailed(accountId);
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Alta de perfil incompleta para cuenta {} ({})",
                    accountId, exception.getClass().getSimpleName());
            throw new RegistrationException("No se pudo completar el alta del perfil. La cuenta no está habilitada. "
                    + "Es necesario revisar la integración antes de reintentar con este correo.");
        }
    }
    public static class RegistrationException extends RuntimeException {
        public RegistrationException(String message) { super(message); }
    }
}
