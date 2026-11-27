#!/usr/bin/env bash
#
# odyssey_prod 수동 백업 (pg_dump custom 형식)
#
# 설치 위치 : /opt/homeserver/backups/bin/backup-odyssey-prod.sh
# 실행 계정 : seulgae (docker 그룹)
# 실행 방법 : 필요할 때 직접 실행 (서버가 24시간 켜져 있지 않아 정기 예약은 쓰지 않는다)
#             예) 배포 전, 큰 데이터 변경 전: /opt/homeserver/backups/bin/backup-odyssey-prod.sh
# 저장 위치 : /opt/homeserver/backups/odyssey_prod/odyssey_prod_YYYYMMDD-HHMMSS.dump (+ .sha256)
# 보관 기간 : KEEP_DAYS 일 (기본 30일), 실행할 때 그보다 오래된 백업을 정리한다
#
# 동작 순서
#   1) 컨테이너 안의 pg_dump 로 custom 형식(압축, pg_restore 로 선택 복원 가능) 덤프 → .tmp 파일
#   2) pg_restore --list 로 백업 파일을 실제로 읽을 수 있는지 검증
#   3) 검증된 파일만 최종 이름으로 바꾸고 sha256 체크섬 기록 (중간에 실패하면 불완전한 백업이 남지 않음)
#   4) 오래된 백업 정리, 마지막 성공 시각을 last-success 파일에 기록
#
# 백업 파일에는 회원 정보(비밀번호 해시 포함)가 들어 있으므로 폴더 700 / 파일 600 으로 만든다.
# 비밀번호는 쓰지 않는다. (컨테이너 안에서 슈퍼유저로 로컬 소켓 접속)
#
set -euo pipefail
umask 077

CONTAINER="${CONTAINER:-postgres-postgres-1}"
DB="${DB:-odyssey_prod}"
BACKUP_DIR="${BACKUP_DIR:-/opt/homeserver/backups/${DB}}"
KEEP_DAYS="${KEEP_DAYS:-30}"
LOG="${BACKUP_DIR}/backup.log"

mkdir -p "$BACKUP_DIR"
chmod 700 "$BACKUP_DIR"
exec >>"$LOG" 2>&1

ts="$(date +%Y%m%d-%H%M%S)"
target="${BACKUP_DIR}/${DB}_${ts}.dump"
tmp="${target}.tmp"
trap 'rm -f "$tmp"; echo "[$(date "+%F %T")] FAILED ${DB}"' ERR

echo "[$(date '+%F %T')] start ${DB}"

# 1) 덤프 (컨테이너 안에서 실행, 결과는 표준출력으로 받아 호스트 파일에 저장)
docker exec "$CONTAINER" sh -c 'pg_dump -U "$POSTGRES_USER" -d "$1" --format=custom' _ "$DB" > "$tmp"

# 2) 백업 파일을 읽을 수 있는지 검증 (목차를 읽어 본다)
objects="$(docker exec -i "$CONTAINER" pg_restore --list < "$tmp" | grep -vc '^;')"

# 3) 검증된 파일만 최종 이름으로
mv "$tmp" "$target"
( cd "$BACKUP_DIR" && sha256sum "$(basename "$target")" > "$(basename "$target").sha256" )

# 4) 보관 기간이 지난 백업 정리
find "$BACKUP_DIR" -maxdepth 1 -name "${DB}_*.dump*" -mtime +"$KEEP_DAYS" -print -delete

date '+%F %T' > "${BACKUP_DIR}/last-success"
echo "[$(date '+%F %T')] done ${target} ($(du -h "$target" | cut -f1), ${objects} objects)"
