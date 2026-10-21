package ar.edu.utn.frba.dds.auth.accounts;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Alta inicial explícita por configuración operativa. Nunca se permite auto-registro ADMIN. */
@Component
public class AdminBootstrap implements ApplicationRunner {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;
    private final long businessId;
    public AdminBootstrap(AccountRepository accounts, PasswordEncoder passwords,
            @Value("${auth.bootstrap.email}") String email, @Value("${auth.bootstrap.password}") String password,
            @Value("${auth.bootstrap.business-id}") long businessId) {
        this.accounts = accounts; this.passwords = passwords; this.email = email;
        this.password = password; this.businessId = businessId;
    }
    @Override public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank() && businessId == 0) return;
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || password.length() < 8
                || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72 || businessId <= 0) {
            throw new IllegalArgumentException("Configurar AUTH_ADMIN_EMAIL, AUTH_ADMIN_PASSWORD (8–72 bytes) y AUTH_ADMIN_BUSINESS_ID");
        }
        var existing = accounts.byEmail(email);
        if (existing.isPresent()) {
            if (!"ADMIN".equals(existing.get().role())) throw new IllegalStateException("El correo bootstrap ya pertenece a otro perfil");
            return;
        }
        String id = accounts.reserve(email, passwords.encode(password), "Administrador/a");
        accounts.activate(id, "ADMIN", businessId);
    }
}
