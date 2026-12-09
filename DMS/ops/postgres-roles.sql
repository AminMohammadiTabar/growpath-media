-- =============================================================================
-- DMS Production PostgreSQL Role Separation Script
-- =============================================================================
-- Enforces least-privilege separation between:
--   1) dms_migrator : Owns schema `dms` and executes Flyway DDL migrations.
--   2) dms_runtime  : Application runtime account; cannot alter DDL, cannot DELETE
--                     file metadata rows, and CANNOT UPDATE/DELETE/TRUNCATE
--                     `dms.audit_events` (database-enforced append-only audit).
--
-- Execution order in production:
--   Step A (as superuser/DBA):
--     Run Section 1 & 2 below to create roles and schema `dms`.
--   Step B (as dms_migrator):
--     Run Flyway migrations (`V1__create_dms_tables.sql`, `V2__create_audit_events.sql`).
--   Step C (as dms_migrator or DBA, after Flyway has created tables):
--     Run Section 3 below to grant least-privilege DML permissions to `dms_runtime`.
--   Step D (application runtime):
--     Start DMS with DMS_DB_USERNAME=dms_runtime and DMS_FLYWAY_ENABLED=false.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Section 1: Roles (replace placeholders with strong secrets before running)
-- -----------------------------------------------------------------------------
-- CREATE ROLE dms_migrator WITH LOGIN PASSWORD '<STRONG_MIGRATOR_PASSWORD>';
-- CREATE ROLE dms_runtime  WITH LOGIN PASSWORD '<STRONG_RUNTIME_PASSWORD>';

-- -----------------------------------------------------------------------------
-- Section 2: Isolated Schema Ownership
-- -----------------------------------------------------------------------------
CREATE SCHEMA IF NOT EXISTS dms AUTHORIZATION dms_migrator;

REVOKE ALL ON SCHEMA dms FROM PUBLIC;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;

GRANT USAGE ON SCHEMA dms TO dms_runtime;

-- Restrict runtime search_path to `dms` only (prevents accidental cross-schema access)
ALTER ROLE dms_runtime SET search_path = dms;

-- -----------------------------------------------------------------------------
-- Section 3: Least-Privilege Table Grants (run after Flyway V1 & V2 complete)
-- -----------------------------------------------------------------------------
REVOKE ALL ON ALL TABLES IN SCHEMA dms FROM PUBLIC;
REVOKE ALL ON ALL TABLES IN SCHEMA dms FROM dms_runtime;

-- DMS uses logical delete (DELETED) and physical disk purge (PURGE_PENDING -> PURGED)
-- while retaining metadata rows, so runtime needs SELECT, INSERT, UPDATE only.
GRANT SELECT, INSERT, UPDATE ON TABLE dms.files TO dms_runtime;

-- Audit trail is strictly append-only: NO UPDATE, NO DELETE, NO TRUNCATE.
GRANT SELECT, INSERT ON TABLE dms.audit_events TO dms_runtime;

-- Read-only visibility into Flyway metadata if diagnostics need it.
GRANT SELECT ON TABLE dms.flyway_schema_history TO dms_runtime;

-- Prevent future tables created by dms_migrator from inheriting unintended privileges.
ALTER DEFAULT PRIVILEGES FOR ROLE dms_migrator IN SCHEMA dms
    REVOKE ALL ON TABLES FROM dms_runtime;
