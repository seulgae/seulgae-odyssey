# 2026-11-27 #08 — DB 정기 백업 예약 삭제 (수동 백업으로 전환)

## 작업 요약
- 홈서버가 24시간 켜져 있지 않아서, 매일 03:30에 도는 예약 백업은 서버가 꺼져 있으면 실행되지 않는다. 그래서 의미가 없다고 판단해 **정기 예약을 삭제**했다.
- 백업 스크립트와 복원 테스트 스크립트는 **필요할 때 직접 실행**하는 용도로 남겼다.
- 이미 만든 백업 파일(`odyssey_prod_20261127-005609.dump`)도 그대로 두었다.

## 서버에서 한 일
```
# 삭제 전 crontab (seulgae)
# odyssey_prod 매일 백업 (ops/backup/backup-odyssey-prod.sh, 로그: …/backup.log)
30 3 * * * /opt/homeserver/backups/bin/backup-odyssey-prod.sh

# 삭제: 남는 항목이 없어 crontab 자체를 비움
crontab -r
crontab -l  → no crontab for seulgae
```
- `crontab -r`은 사용자 crontab 전체를 지운다. 백업 두 줄 말고는 항목이 없는 것을 먼저 확인한 뒤 실행했다.
- 손대지 않은 예약:
  - `odyssey-images-deploy.timer`: CI/CD 배포 타이머
  - `dpkg-db-backup.timer`: 우분투 패키지 DB 백업. 오디세이 DB와는 무관한 시스템 기본 작업이다.

## 저장소에서 한 일
- `ops/backup/backup-odyssey-prod.sh` 머리말을 "정기 백업 / crontab 매일 03:30"에서 "수동 백업 / 필요할 때 직접 실행"으로 바꿨다.
  - 동작 코드는 그대로다.
  - 서버의 스크립트도 같은 내용으로 덮어썼다. sha256이 로컬과 같다.

## 백업이 필요할 때
```bash
# 서버에서 (배포 전, 큰 데이터 변경 전 등)
/opt/homeserver/backups/bin/backup-odyssey-prod.sh
tail -1 /opt/homeserver/backups/odyssey_prod/backup.log

# 복원 가능 여부 확인
/opt/homeserver/backups/bin/restore-test-odyssey-prod.sh
```

## 개념 복습
| 개념 | 한 줄 정리 |
|---|---|
| cron | 정해진 시각에 명령을 실행한다. 그 시각에 서버가 꺼져 있으면 건너뛰고, 나중에 다시 실행해 주지 않는다. |
| anacron / systemd timer `Persistent=true` | 꺼져 있어서 놓친 작업을 켜진 뒤 실행해 주는 방식. 나중에 자동 백업이 다시 필요하면 고려할 수 있다. |
| `crontab -r` | 현재 사용자의 crontab 전체 삭제. 일부만 지울 때는 `crontab -l`에서 줄을 빼고 `crontab -`로 다시 등록한다. |
