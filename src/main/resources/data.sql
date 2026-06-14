-- Schema is owned by this file (spring.sql.init.mode=always, Hibernate ddl-auto=none).
-- Statements are idempotent (CREATE TABLE IF NOT EXISTS) and run on every startup.
-- Order matters: Users is created first because Asset and Incident reference it.
--
-- NOTE: IF NOT EXISTS only helps a *fresh* database. To upgrade an EXISTING
-- database that already has Asset/Incident tables, run the one-off ALTER
-- script in migration/V2__user_management.sql (see API_PHASE2.md).

CREATE TABLE IF NOT EXISTS Users (
    ID            BIGINT        NOT NULL AUTO_INCREMENT,
    FIRST_NAME    VARCHAR(255)  NOT NULL,
    LAST_NAME     VARCHAR(255)  NOT NULL,
    EMAIL         VARCHAR(255)  NOT NULL,
    PASSWORD_HASH VARCHAR(255),
    PHONE_NUMBER  VARCHAR(30),
    IS_ACTIVE     BIT(1)        NOT NULL DEFAULT b'1',
    CREATED_AT    BIGINT,
    UPDATED_AT    BIGINT,
    PRIMARY KEY (ID),
    CONSTRAINT uk_users_email UNIQUE (EMAIL)
);

CREATE TABLE IF NOT EXISTS Asset (
    ID                BIGINT        NOT NULL AUTO_INCREMENT,
    NAME              VARCHAR(255)  NOT NULL,
    CATEGORY          VARCHAR(255),
    LOCATION          VARCHAR(255),
    DESCRIPTION       VARCHAR(1000),
    INSTALLATION_DATE BIGINT,
    STATUS            VARCHAR(50)   NOT NULL,
    CREATED_BY        BIGINT        NOT NULL,
    CREATED_AT        BIGINT,
    UPDATED_AT        BIGINT,
    PRIMARY KEY (ID),
    KEY idx_asset_created_by (CREATED_BY),
    CONSTRAINT fk_asset_created_by FOREIGN KEY (CREATED_BY) REFERENCES Users (ID)
);

CREATE TABLE IF NOT EXISTS Incident (
    ID                     BIGINT        NOT NULL AUTO_INCREMENT,
    TITLE                  VARCHAR(255)  NOT NULL,
    DESCRIPTION            VARCHAR(2000),
    PRIORITY               VARCHAR(50)   NOT NULL,
    STATUS                 VARCHAR(50)   NOT NULL,
    ASSET_ID               BIGINT        NOT NULL,
    CREATED_BY             BIGINT        NOT NULL,
    ASSIGNED_TECHNICIAN_ID BIGINT,
    CREATED_AT             BIGINT,
    UPDATED_AT             BIGINT,
    PRIMARY KEY (ID),
    KEY idx_incident_asset_id (ASSET_ID),
    KEY idx_incident_created_by (CREATED_BY),
    CONSTRAINT fk_incident_asset_id FOREIGN KEY (ASSET_ID) REFERENCES Asset (ID),
    CONSTRAINT fk_incident_created_by FOREIGN KEY (CREATED_BY) REFERENCES Users (ID)
);
