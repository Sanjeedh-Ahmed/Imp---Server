-- =============================================================================
-- Phase 3 — Authentication migration
-- =============================================================================
-- RUN-ONCE, MANUAL (no Flyway/Liquibase). data.sql handles FRESH databases;
-- this upgrades an EXISTING database whose Users table predates Phase 3.
--
--   mysql -u root -p imp < src/main/resources/migration/V3__auth_password.sql
--
-- Adds the BCrypt password hash column. It is nullable: users created before
-- this phase (or via the admin user API, which has no password field) simply
-- have no hash yet and cannot log in until one is set via registration/reset.
-- =============================================================================

ALTER TABLE Users ADD COLUMN PASSWORD_HASH VARCHAR(255);
