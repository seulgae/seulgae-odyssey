#!/bin/sh
set -eu

export FLYWAY_USER=odyssey_migrator
export FLYWAY_PASSWORD="$(cat /run/secrets/odyssey_migrator_password)"
export FLYWAY_INIT_SQL='SET ROLE odyssey_owner'
export FLYWAY_LOCATIONS=filesystem:/odyssey/sql,filesystem:/odyssey/callbacks
export FLYWAY_SCHEMAS=odyssey FLYWAY_DEFAULT_SCHEMA=odyssey
export FLYWAY_CREATE_SCHEMAS=false FLYWAY_BASELINE_ON_MIGRATE=false FLYWAY_CLEAN_DISABLED=true
test -n "$FLYWAY_PASSWORD"

case "${1:-}" in
    baseline)
        flyway -baselineVersion=8 '-baselineDescription=Infrastructure rebuild' baseline
        exec flyway -ignoreMigrationPatterns=versioned:pending validate
        ;;
    deploy)
        flyway -ignoreMigrationPatterns=versioned:pending validate
        flyway migrate
        if [ -n "${FLYWAY_TARGET:-}" ]; then
            exit 0
        fi
        exec flyway -ignoreMigrationPatterns= validate
        ;;
    *) echo 'Expected baseline or deploy.' >&2; exit 2 ;;
esac
