package ar.edu.utn.frba.dds.auth.choferes;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import java.security.SecureRandom;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

/**
 * Alta de choferes: no se registran solos, los da de alta un administrador. La cuenta nace con una contraseña
 * temporal que se devuelve una sola vez (para que el administrador se la entregue al chofer); acá queda solo el hash.
 */
@Service
public class ChoferAccountService {
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final AccountRepository accounts;
    private final ChoferProvisioner logistica;
    private final PasswordEncoder passwords;

    public ChoferAccountService(AccountRepository accounts, ChoferProvisioner logistica, PasswordEncoder passwords) {
        this.accounts = accounts; this.logistica = logistica; this.passwords = passwords;
    }

    public record NuevoChofer(long choferId, String email, String passwordTemporal) { }

    public NuevoChofer create(String nombre, String email, String camionId) {
        if (nombre == null || nombre.isBlank() || nombre.length() > 200) throw new ChoferException("Indicá el nombre del chofer.");
        if (email == null || !email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length() > 254) {
            throw new ChoferException("Indicá un correo válido.");
        }
        String password = passwordTemporal();
        String accountId;
        try {
            accountId = accounts.reserve(email, passwords.encode(password), nombre.trim());
        } catch (DuplicateKeyException exception) {
            throw new ChoferException("Ese correo ya tiene una cuenta.");
        }
        long choferId;
        try {
            choferId = logistica.create(nombre.trim(), AccountRepository.normalize(email), camionId);
        } catch (HttpClientErrorException exception) {
            // Logística rechazó los datos (camión inexistente, correo repetido): no creó nada, se libera el correo.
            accounts.discardReservation(accountId);
            throw new ChoferException("Logística rechazó el alta del chofer. Revisá el camión y el correo.");
        } catch (RuntimeException exception) {
            // Como en el registro: sin saber si el perfil remoto se creó, la cuenta queda deshabilitada y no se reintenta.
            accounts.provisioningFailed(accountId);
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Alta de chofer incompleta para cuenta {} ({})",
                    accountId, exception.getClass().getSimpleName());
            throw new ChoferException("No se pudo completar el alta del chofer. La cuenta no está habilitada.");
        }
        accounts.activate(accountId, "CHOFER", choferId);
        return new NuevoChofer(choferId, AccountRepository.normalize(email), password);
    }

    private static String passwordTemporal() {
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 14; i++) password.append(ALFABETO.charAt(ALEATORIO.nextInt(ALFABETO.length())));
        return password.toString();
    }

    public static class ChoferException extends RuntimeException {
        public ChoferException(String message) { super(message); }
    }
}
