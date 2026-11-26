\set ON_ERROR_STOP on

CREATE ROLE odyssey_prod_owner NOLOGIN;
CREATE ROLE odyssey_prod_migrator LOGIN CONNECTION LIMIT 2;
CREATE ROLE odyssey_prod_app LOGIN CONNECTION LIMIT 8;
GRANT odyssey_prod_owner TO odyssey_prod_migrator
    WITH ADMIN FALSE, INHERIT FALSE, SET TRUE;

CREATE DATABASE odyssey_prod OWNER odyssey_prod_owner;
REVOKE ALL ON DATABASE odyssey_prod FROM PUBLIC;
GRANT CONNECT ON DATABASE odyssey_prod TO odyssey_prod_app, odyssey_prod_migrator;
ALTER ROLE odyssey_prod_app IN DATABASE odyssey_prod SET search_path = odyssey;
ALTER ROLE odyssey_prod_migrator IN DATABASE odyssey_prod SET search_path = odyssey;

\connect odyssey_prod
BEGIN;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
CREATE SCHEMA odyssey AUTHORIZATION odyssey_prod_owner;
GRANT USAGE ON SCHEMA odyssey TO odyssey_prod_app;
ALTER DEFAULT PRIVILEGES FOR ROLE odyssey_prod_owner IN SCHEMA odyssey
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO odyssey_prod_app;
ALTER DEFAULT PRIVILEGES FOR ROLE odyssey_prod_owner IN SCHEMA odyssey
    GRANT USAGE, SELECT ON SEQUENCES TO odyssey_prod_app;
COMMIT;
