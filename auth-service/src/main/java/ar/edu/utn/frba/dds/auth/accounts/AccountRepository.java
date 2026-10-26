package ar.edu.utn.frba.dds.auth.accounts;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AccountRepository {
    // TODO REPRESENTACIONES: habilitar vínculo y selección de varios perfiles por cuenta/correo.
    // El esquema admite 1:N; esta entrega autentica únicamente con primary_profile_id.
    public static final class Account {
        private final String id;
        private final String email;
        private final String passwordHash;
        private final String displayName;
        private final String status;
        private final String role;
        private final Long businessId;

        public Account(String id, String email, String passwordHash, String displayName,
                String status, String role, Long businessId) {
            this.id = id;
            this.email = email;
            this.passwordHash = passwordHash;
            this.displayName = displayName;
            this.status = status;
            this.role = role;
            this.businessId = businessId;
        }

        public String id() { return id; }
        public String email() { return email; }
        public String passwordHash() { return passwordHash; }
        public String displayName() { return displayName; }
        public String status() { return status; }
        public String role() { return role; }
        public Long businessId() { return businessId; }
    }
    private static final String SELECT = """
            SELECT a.*, p.role, p.business_id FROM auth_accounts a
            LEFT JOIN auth_profile_links p ON p.id = a.primary_profile_id
            """;
    private final JdbcTemplate jdbc;
    private final RowMapper<Account> mapper = (rs, row) -> new Account(rs.getString("id"),
            rs.getString("email"), rs.getString("password_hash"), rs.getString("display_name"),
            rs.getString("status"), rs.getString("role"), rs.getObject("business_id", Long.class));

    public AccountRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    public Optional<Account> byEmail(String email) {
        return jdbc.query(SELECT + " WHERE a.email = ?", mapper, normalize(email)).stream().findFirst();
    }
    public Optional<Account> byId(String id) {
        return jdbc.query(SELECT + " WHERE a.id = ?", mapper, id).stream().findFirst();
    }
    public String reserve(String email, String hash, String name) {
        String id = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO auth_accounts(id,email,password_hash,display_name,status) VALUES(?,?,?,?,?)",
                id, normalize(email), hash, name, "PROVISIONING");
        return id;
    }
    @Transactional
    public void activate(String accountId, String role, long businessId) {
        if (businessId <= 0 || !java.util.Set.of("DONANTE", "ENTIDAD", "ADMIN", "CHOFER").contains(role)) {
            throw new IllegalArgumentException("Perfil inválido");
        }
        String profileId = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO auth_profile_links(id,account_id,role,business_id) VALUES(?,?,?,?)",
                profileId, accountId, role, businessId);
        jdbc.update("UPDATE auth_accounts SET status='ACTIVE', primary_profile_id=? WHERE id=?", profileId, accountId);
    }
    /** Solo para una reserva cuyo perfil remoto seguro no se creó (la API lo rechazó): libera el correo. */
    public void discardReservation(String id) {
        jdbc.update("DELETE FROM auth_accounts WHERE id=? AND status='PROVISIONING'", id);
    }
    public void provisioningFailed(String id) {
        jdbc.update("UPDATE auth_accounts SET status='PROVISIONING_FAILED' WHERE id=?", id);
    }

    // --- Ingreso con Google ---
    public Optional<Account> byGoogleSub(String sub) {
        return jdbc.query(SELECT + " WHERE a.google_sub = ?", mapper, sub).stream().findFirst();
    }
    /** Vincula la cuenta con Google. Devuelve false si la cuenta ya estaba vinculada a otra cuenta de Google. */
    public boolean linkGoogle(String accountId, String sub) {
        return jdbc.update("UPDATE auth_accounts SET google_sub=? WHERE id=? AND (google_sub IS NULL OR google_sub=?)",
                sub, accountId, sub) == 1;
    }

    // --- Cuentas que crea la administración (donantes registrados en el depósito) ---
    /** La cuenta nace con su perfil pero deshabilitada (INVITED) hasta el primer ingreso de la persona. */
    @Transactional
    public String invite(String email, String hash, String name, String role, long businessId) {
        String id = reserve(email, hash, name);
        activate(id, role, businessId);
        jdbc.update("UPDATE auth_accounts SET status='INVITED' WHERE id=?", id);
        return id;
    }
    public void saveInvitation(String tokenHash, String accountId, java.time.LocalDateTime expiresAt) {
        jdbc.update("INSERT INTO auth_invitations(token_hash,account_id,expires_at) VALUES(?,?,?)",
                tokenHash, accountId, java.sql.Timestamp.valueOf(expiresAt));
    }
    /** La cuenta invitada de ese link, si el link no se usó, no venció y la cuenta sigue esperando su primer ingreso. */
    public Optional<Account> byInvitation(String tokenHash) {
        return jdbc.query(SELECT + " JOIN auth_invitations i ON i.account_id = a.id WHERE i.token_hash = ?"
                        + " AND i.used_at IS NULL AND i.expires_at > ? AND a.status = 'INVITED'", mapper,
                tokenHash, java.sql.Timestamp.valueOf(java.time.LocalDateTime.now())).stream().findFirst();
    }
    /** Primer ingreso: la cuenta queda habilitada y sus links dejan de servir. Con contraseña nula, no se cambia. */
    @Transactional
    public void enableInvited(String accountId, String newHash) {
        if (newHash != null) jdbc.update("UPDATE auth_accounts SET password_hash=? WHERE id=?", newHash, accountId);
        jdbc.update("UPDATE auth_accounts SET status='ACTIVE' WHERE id=? AND status='INVITED'", accountId);
        jdbc.update("UPDATE auth_invitations SET used_at=? WHERE account_id=? AND used_at IS NULL",
                java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()), accountId);
    }

    // --- Recuperar la contraseña ---
    public void saveReset(String tokenHash, String accountId, java.time.LocalDateTime expiresAt) {
        jdbc.update("INSERT INTO auth_password_resets(token_hash,account_id,created_at,expires_at) VALUES(?,?,?,?)",
                tokenHash, accountId, java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()),
                java.sql.Timestamp.valueOf(expiresAt));
    }
    /** Cuántos links se pidieron para la cuenta desde ese momento (para no mandar correos sin límite). */
    public int resetsSince(String accountId, java.time.LocalDateTime since) {
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM auth_password_resets WHERE account_id=? AND created_at > ?",
                Integer.class, accountId, java.sql.Timestamp.valueOf(since));
        return total == null ? 0 : total;
    }
    /** La cuenta de ese link, si no se usó, no venció y la cuenta está habilitada o espera su primer ingreso. */
    public Optional<Account> byReset(String tokenHash) {
        return jdbc.query(SELECT + " JOIN auth_password_resets r ON r.account_id = a.id WHERE r.token_hash = ?"
                        + " AND r.used_at IS NULL AND r.expires_at > ? AND a.status IN ('ACTIVE','INVITED')", mapper,
                tokenHash, java.sql.Timestamp.valueOf(java.time.LocalDateTime.now())).stream().findFirst();
    }
    /**
     * Nueva contraseña: los links de recuperación pendientes de la cuenta dejan de servir. Una cuenta invitada que
     * todavía no había entrado queda habilitada, como con su link de primer ingreso.
     */
    @Transactional
    public void resetPassword(String accountId, String newHash) {
        jdbc.update("UPDATE auth_password_resets SET used_at=? WHERE account_id=? AND used_at IS NULL",
                java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()), accountId);
        jdbc.update("UPDATE auth_accounts SET password_hash=? WHERE id=?", newHash, accountId);
        enableInvited(accountId, null);
    }
}
