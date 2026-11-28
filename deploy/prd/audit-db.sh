#!/bin/bash
set -euo pipefail

# PostgreSQL 관리자 인증은 컨테이너에 설정된 비밀번호 파일 또는 환경변수를 사용한다.
docker exec -i postgresql sh -ec '
    if [ -n "${POSTGRES_PASSWORD_FILE:-}" ]; then
        PGPASSWORD=$(cat "$POSTGRES_PASSWORD_FILE")
    else
        PGPASSWORD=${POSTGRES_PASSWORD:-}
    fi
    export PGPASSWORD
    exec psql -h 127.0.0.1 -w -X -v ON_ERROR_STOP=1 -U "${POSTGRES_USER:-postgres}" -d odyssey
' <<'SQL'
BEGIN READ ONLY;
SELECT current_database() AS database, current_setting('server_version') AS postgres;
SELECT rolname, rolcanlogin, rolsuper, rolcreatedb, rolcreaterole
FROM pg_roles WHERE rolname IN ('odyssey_owner', 'odyssey_migrator', 'odyssey_app')
ORDER BY rolname;
SELECT pg_has_role('odyssey_migrator', 'odyssey_owner', 'SET') AS migrator_can_set_owner,
       pg_has_role('odyssey_app', 'odyssey_owner', 'MEMBER') AS app_is_owner_member,
       has_schema_privilege('odyssey_app', 'odyssey', 'CREATE') AS app_can_create;
SELECT schemaname, tableowner, count(*) AS service_tables
FROM pg_tables WHERE schemaname = 'odyssey' AND tablename <> 'flyway_schema_history'
GROUP BY schemaname, tableowner;
SELECT format('SELECT %L AS service_table, EXISTS (SELECT FROM %I.%I) AS has_data;',
              tablename, schemaname, tablename)
FROM pg_tables WHERE schemaname = 'odyssey' AND tablename <> 'flyway_schema_history'
ORDER BY tablename
\gexec
SELECT to_regclass('odyssey.flyway_schema_history') IS NOT NULL AS history_exists \gset
\if :history_exists
SELECT version, type, success FROM odyssey.flyway_schema_history ORDER BY installed_rank;
SELECT has_table_privilege('odyssey_app', 'odyssey.flyway_schema_history',
    'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER,MAINTAIN') AS app_can_access_history;
\else
\echo Flyway history not present.
\endif
ROLLBACK;
SQL
