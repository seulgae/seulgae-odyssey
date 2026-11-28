\set ON_ERROR_STOP on
\getenv app_password DB_PASSWORD
\getenv migrator_password DB_MIGRATOR_PASSWORD

CREATE ROLE odyssey_owner NOLOGIN;
CREATE ROLE odyssey_migrator LOGIN PASSWORD :'migrator_password';
CREATE ROLE odyssey_app LOGIN PASSWORD :'app_password';
GRANT odyssey_owner TO odyssey_migrator WITH ADMIN FALSE, INHERIT FALSE, SET TRUE;

CREATE DATABASE odyssey OWNER odyssey_owner;
REVOKE ALL ON DATABASE odyssey FROM PUBLIC;
GRANT CONNECT ON DATABASE odyssey TO odyssey_app, odyssey_migrator;

\connect odyssey
REVOKE ALL ON SCHEMA public FROM PUBLIC;
CREATE SCHEMA odyssey AUTHORIZATION odyssey_owner;
GRANT USAGE ON SCHEMA odyssey TO odyssey_app;
ALTER DEFAULT PRIVILEGES FOR ROLE odyssey_owner IN SCHEMA odyssey
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO odyssey_app;
ALTER DEFAULT PRIVILEGES FOR ROLE odyssey_owner IN SCHEMA odyssey
    GRANT USAGE, SELECT ON SEQUENCES TO odyssey_app;
