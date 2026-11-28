FROM redgate/flyway:12.4.0
COPY backend/src/main/resources/db/migration /odyssey/sql
COPY deploy/prd/migration-callbacks /odyssey/callbacks
COPY deploy/prd/migration.sh /odyssey/migration.sh
ENTRYPOINT ["/bin/sh", "/odyssey/migration.sh"]
