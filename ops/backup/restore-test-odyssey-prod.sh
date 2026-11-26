#!/usr/bin/env bash
#
# 백업 복원 테스트 (운영 DB 는 건드리지 않는다)
#
# 사용법 : restore-test-odyssey-prod.sh [백업파일]   (생략하면 가장 최근 백업)
#
# 동작 순서
#   1) 임시 DB odyssey_restore_test 를 만들고 백업을 복원
#   2) 운영 DB 와 테이블별 행 수 / Flyway 버전을 비교
#   3) 임시 DB 삭제 (성공·실패와 관계없이)
#
# "백업이 있다" 와 "복원할 수 있다" 는 다르다. 정기적으로 이 스크립트로 복원 가능 여부를 확인한다.
#
set -euo pipefail

CONTAINER="${CONTAINER:-postgres-postgres-1}"
SOURCE_DB="${SOURCE_DB:-odyssey_prod}"
TEST_DB="odyssey_restore_test"
BACKUP_DIR="${BACKUP_DIR:-/opt/homeserver/backups/${SOURCE_DB}}"
dump="${1:-$(ls -1t "${BACKUP_DIR}/${SOURCE_DB}_"*.dump | head -1)}"

psql_in() {  # psql_in <db> <sql>
    docker exec -i "$CONTAINER" sh -c 'psql -U "$POSTGRES_USER" -d "$1" -X -A -t -v ON_ERROR_STOP=1' _ "$1" <<<"$2"
}
cleanup() {
    psql_in postgres "DROP DATABASE IF EXISTS ${TEST_DB};" >/dev/null
    echo "임시 DB ${TEST_DB} 삭제"
}
trap cleanup EXIT

echo "복원할 백업: ${dump}"
( cd "$(dirname "$dump")" && sha256sum -c "$(basename "$dump").sha256" )

# 1) 임시 DB 에 복원 (소유자·권한까지 운영과 같게 복원된다)
psql_in postgres "DROP DATABASE IF EXISTS ${TEST_DB}; CREATE DATABASE ${TEST_DB};" >/dev/null
docker exec -i "$CONTAINER" sh -c 'pg_restore -U "$POSTGRES_USER" -d "$1" --exit-on-error' _ "$TEST_DB" < "$dump"

# 2) 운영 DB 와 비교
COUNT_SQL="
SELECT 'member', count(*) FROM odyssey.tb_odsy_member
UNION ALL SELECT 'todo', count(*) FROM odyssey.tb_odsy_todo
UNION ALL SELECT 'study', count(*) FROM odyssey.tb_odsy_study
UNION ALL SELECT 'job_application', count(*) FROM odyssey.tb_odsy_job_application
UNION ALL SELECT 'import_history', count(*) FROM odyssey.tb_odsy_import_history
UNION ALL SELECT 'flyway_version', max(version::int) FROM odyssey.flyway_schema_history WHERE success;"
prod="$(psql_in "$SOURCE_DB" "$COUNT_SQL")"
restored="$(psql_in "$TEST_DB" "$COUNT_SQL")"
owner="$(psql_in "$TEST_DB" "SELECT DISTINCT tableowner FROM pg_tables WHERE schemaname = 'odyssey';")"

echo "--- 운영(${SOURCE_DB}) / 복원(${TEST_DB})"
paste -d' ' <(echo "$prod") <(echo "$restored" | cut -d'|' -f2)
echo "복원된 테이블 소유자: ${owner}"

if [ "$prod" = "$restored" ]; then
    echo "RESULT: OK — 백업 시점 이후 변경이 없다면 운영과 동일"
else
    echo "RESULT: DIFF — 백업 이후 운영 데이터가 바뀌었거나 복원에 문제가 있음 (위 표 확인)"
fi
