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
}
