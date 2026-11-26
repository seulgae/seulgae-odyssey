# 2026-11-27 #05 — 운영 DB(odyssey_prod) 백업 구성

## 작업 전 확인 (읽기 전용)
- 운영 DB `odyssey_prod`는 이미 만들어져 있었다.
  - Role 구조: owner / migrator / app. 개발 DB와 같다.
  - Flyway V1~V3 적용, 데이터 0건.
  - 운영 앱 `odyssey.service`(`/srv/odyssey/current/app.jar --spring.profiles.active=prod`)가 실행 중이고 DB에 4개 연결이 열려 있다.
  - CI/CD 배포 타이머 `odyssey-deploy.timer`가 2분마다 돈다.
- **백업은 없었다.** 그래서 이번 작업은 백업 구성이다.
- 서버 sudo는 비밀번호가 필요하다.
  - 그래서 root 권한이 필요 없는 방식을 택했다: 사용자 계정 crontab + 사용자 소유 폴더.
  - 사용자 계정이 docker 그룹이라 `docker exec pg_dump`를 쓸 수 있다.

## 구성
| 항목 | 내용 |
|---|---|
| 스크립트 | `ops/backup/backup-odyssey-prod.sh` → 서버 `/opt/homeserver/backups/bin/` |
| 방법 | 컨테이너 안의 `pg_dump --format=custom` (압축, `pg_restore`로 선택 복원 가능) |
| 저장 | `/opt/homeserver/backups/odyssey_prod/odyssey_prod_YYYYMMDD-HHMMSS.dump` + `.sha256` |
| 주기 | crontab `30 3 * * *` (매일 03:30, 서버 시간대 KST) |
| 보관 | 30일 지난 백업 자동 삭제 |
| 검증 | 덤프 → `pg_restore --list`로 읽히는지 확인 → 통과한 파일만 최종 이름으로 바꿈 → 체크섬 기록 |
| 권한 | 폴더 700, 파일 600 (회원 정보 포함). 비밀번호 미사용 (컨테이너 로컬 소켓 접속) |
| 기록 | `backup.log`(시작·완료·실패), `last-success`(마지막 성공 시각) |

## 실행한 명령과 결과
```
# 1) 스크립트 복사 + 로컬 파일과 체크섬 비교
sha256 2f967e55… backup-odyssey-prod.sh        (로컬 = 서버)
sha256 4e05f479… restore-test-odyssey-prod.sh  (로컬 = 서버)

# 2) 첫 백업
[2026-11-27 00:56:09] start odyssey_prod
[2026-11-27 00:56:09] done …/odyssey_prod_20261127-005609.dump (28K, 66 objects)
odyssey_prod_20261127-005609.dump: OK            ← sha256 검증

# 3) 복원 테스트 (임시 DB odyssey_restore_test 에 복원 → 비교 → 삭제)
member|0 0   todo|0 0   study|0 0   job_application|0 0   import_history|0 0
flyway_version|3 3
복원된 테이블 소유자: odyssey_prod_owner
RESULT: OK
임시 DB 삭제 확인: pg_database 에 odyssey_restore_test 0건

# 4) 스케줄 등록
30 3 * * * /opt/homeserver/backups/bin/backup-odyssey-prod.sh
```

## 왜 이렇게 했나
| 결정 | 이유 |
|---|---|
| custom 형식(`-Fc`) | 일반 SQL 텍스트보다 작고, 복원할 때 테이블 하나만 골라 복원할 수 있다. 목차 확인(`--list`)으로 손상 여부도 점검할 수 있다. |
| `.tmp` → 검증 → `mv` | 덤프 도중 실패해도 "백업처럼 보이는 깨진 파일"이 남지 않는다. |
| 복원 테스트 스크립트 | 백업 파일이 있다고 복원이 되는 것은 아니다. 실제로 임시 DB에 복원해서 운영과 비교해야 백업을 믿을 수 있다. |
| 소유자·권한까지 복원 (`--no-owner` 미사용) | 같은 PostgreSQL에 Role이 있으므로 운영과 똑같은 소유 구조(owner 소유, app은 DML만)로 되돌릴 수 있다. |
| 사용자 crontab | sudo 없이 설치하고 관리할 수 있다. `crontab -l`로 바로 확인할 수 있다. |

## 개념 복습
| 개념 | 한 줄 정리 |
|---|---|
| pg_dump | DB 하나를 일관된 시점(스냅샷)으로 내보낸다. 실행 중에도 앱을 멈출 필요가 없다. |
| pg_restore | custom/directory 형식 덤프를 복원한다. `--list`로 목차만 볼 수도 있다. |
| cron 표현식 `30 3 * * *` | 분 시 일 월 요일 → 매일 3시 30분 |
| RPO | 사고 시 잃어도 되는 데이터 범위. 하루 1회 백업이면 최대 하루치다. |
| 3-2-1 원칙 | 백업은 3개 사본, 2종류 매체, 1개는 다른 장소에 둔다. 지금은 같은 디스크 1곳뿐이라 다음 단계가 필요하다. |

## 남은 일
- **다른 장소 보관**: 지금 백업은 DB와 같은 디스크에 있다. PC나 외부 저장소로 주기적으로 복사해야 디스크 고장에 대비할 수 있다.
- **배포 전 백업**: 새 Flyway 마이그레이션이 적용되기 전에 백업하려면 `/usr/local/lib/odyssey/odyssey-deploy.sh`(root 소유)를 수정해야 한다. sudo가 필요하다.
- **실패 알림**: 지금은 `backup.log`에만 남는다. 알림 수단(메일·메신저)을 정하면 붙일 수 있다.
- **복원 테스트 주기화**: 예를 들어 주 1회 `restore-test-odyssey-prod.sh`를 cron에 걸 수 있다.
