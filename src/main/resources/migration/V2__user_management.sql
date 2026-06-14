-- =============================================================================
-- Phase 2 — User Management migration
-- =============================================================================
-- RUN-ONCE, MANUAL. This is NOT auto-executed (the project has no Flyway/
-- Liquibase). data.sql handles FRESH databases; this script upgrades an
-- EXISTING database that already holds Asset/Incident data.
--
-- Statements are NOT idempotent (MySQL has no ADD COLUMN IF NOT EXISTS).
-- Run the whole script exactly once against an already-populated schema.
--
--   mysql -u root -p imp < src/main/resources/migration/V2__user_management.sql
-- =============================================================================

-- 1) Users table -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS Users (
    ID            BIGINT        NOT NULL AUTO_INCREMENT,
    FIRST_NAME    VARCHAR(255)  NOT NULL,
    LAST_NAME     VARCHAR(255)  NOT NULL,
    EMAIL         VARCHAR(255)  NOT NULL,
    PHONE_NUMBER  VARCHAR(30),
    IS_ACTIVE     BIT(1)        NOT NULL DEFAULT b'1',
    CREATED_AT    BIGINT,
    UPDATED_AT    BIGINT,
    PRIMARY KEY (ID),
    CONSTRAINT uk_users_email UNIQUE (EMAIL)
);

-- 2) A system user to own pre-existing records (so the NOT NULL/FK below hold).
--    Adjust the details, or repoint existing rows to real users, as needed.
INSERT INTO Users (FIRST_NAME, LAST_NAME, EMAIL, IS_ACTIVE)
SELECT 'System', 'Migrated', 'system@resortops.local', b'1'
WHERE NOT EXISTS (SELECT 1 FROM Users WHERE EMAIL = 'system@resortops.local');

-- 3) Asset.CREATED_BY — add nullable, backfill, then enforce NOT NULL + FK ----
ALTER TABLE Asset ADD COLUMN CREATED_BY BIGINT NULL;
UPDATE Asset
   SET CREATED_BY = (SELECT ID FROM Users WHERE EMAIL = 'system@resortops.local')
 WHERE CREATED_BY IS NULL;
ALTER TABLE Asset MODIFY COLUMN CREATED_BY BIGINT NOT NULL;
ALTER TABLE Asset ADD KEY idx_asset_created_by (CREATED_BY);
ALTER TABLE Asset
    ADD CONSTRAINT fk_asset_created_by FOREIGN KEY (CREATED_BY) REFERENCES Users (ID);

-- 4) Incident.CREATED_BY — column already exists as a loose BIGINT; backfill
--    NULLs, enforce NOT NULL, and add the FK to Users. -----------------------
UPDATE Incident
   SET CREATED_BY = (SELECT ID FROM Users WHERE EMAIL = 'system@resortops.local')
 WHERE CREATED_BY IS NULL;
ALTER TABLE Incident MODIFY COLUMN CREATED_BY BIGINT NOT NULL;
ALTER TABLE Incident ADD KEY idx_incident_created_by (CREATED_BY);
ALTER TABLE Incident
    ADD CONSTRAINT fk_incident_created_by FOREIGN KEY (CREATED_BY) REFERENCES Users (ID);
