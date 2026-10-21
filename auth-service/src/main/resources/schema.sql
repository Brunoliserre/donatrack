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
