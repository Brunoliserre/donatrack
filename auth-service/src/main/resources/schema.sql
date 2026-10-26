CREATE TABLE IF NOT EXISTS auth_accounts (
  id VARCHAR(36) PRIMARY KEY,
  email VARCHAR(254) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  display_name VARCHAR(200) NOT NULL,
  status VARCHAR(32) NOT NULL,
  primary_profile_id VARCHAR(36),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
-- Relación 1:N preparada. La UI de vinculación/selección de múltiples representaciones queda pendiente.
CREATE TABLE IF NOT EXISTS auth_profile_links (
  id VARCHAR(36) PRIMARY KEY,
  account_id VARCHAR(36) NOT NULL REFERENCES auth_accounts(id),
  role VARCHAR(20) NOT NULL,
  business_id BIGINT NOT NULL,
  UNIQUE(account_id, role, business_id)
);
-- Ingreso con Google: el subject de Google (estable, no cambia aunque cambie el correo) queda vinculado a la cuenta.
ALTER TABLE auth_accounts ADD COLUMN IF NOT EXISTS google_sub VARCHAR(255);
CREATE UNIQUE INDEX IF NOT EXISTS ux_auth_accounts_google_sub ON auth_accounts(google_sub);
-- Links de primer ingreso de las cuentas que crea la administración (donantes del depósito). Se guarda el hash del token.
CREATE TABLE IF NOT EXISTS auth_invitations (
  token_hash VARCHAR(64) PRIMARY KEY,
  account_id VARCHAR(36) NOT NULL REFERENCES auth_accounts(id),
  expires_at TIMESTAMP NOT NULL,
  used_at TIMESTAMP
);
-- Links para recuperar la contraseña (1 hora, un solo uso). Se guarda el hash del token.
CREATE TABLE IF NOT EXISTS auth_password_resets (
  token_hash VARCHAR(64) PRIMARY KEY,
  account_id VARCHAR(36) NOT NULL REFERENCES auth_accounts(id),
  created_at TIMESTAMP NOT NULL,
  expires_at TIMESTAMP NOT NULL,
  used_at TIMESTAMP
);
