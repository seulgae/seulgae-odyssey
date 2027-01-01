# 오디세이 운영 구성

## 개발과 배포 흐름

- Windows에서 Java 17, Gradle Wrapper, Node 26.13.0을 사용한다. 백엔드는 `local` 프로필과 `deploy/dev-env.ps1` 또는 IntelliJ 실행 스크립트로 서버 PostgreSQL에 연결한다. 서버 DB는 127.0.0.1에만 열려 있으므로 먼저 SSH 터널(`ssh -N -L 5432:127.0.0.1:5432 prd`)을 켜고 `localhost:5432`로 접속하며, 데이터베이스와 스키마 이름은 모두 `odyssey`다. 프런트는 `npm ci`와 `npm run dev`로 실행한다.
- `develop`·`main` 대상 PR과 두 브랜치의 푸시에서 CI가 실행된다.
  - 격리 PostgreSQL에서 Flyway와 DB 권한을 검증한다(V8 baseline 경로 포함).
  - 백엔드 테스트, 프런트엔드 린트·빌드, 이미지와 Compose 설정을 검사한다.
- `main` 푸시나 `main`에서의 수동 실행으로 검사가 모두 통과하면 `deploy` 잡이 돈다. 서버 `seulgae-lab`의 self-hosted runner가 다음 순서로 진행한다.
  1. 이미지 세 개를 `:local` 태그로 빌드한다.
  2. Flyway `deploy`를 실행한다.
  3. 백엔드와 프런트를 교체한다.
  4. `127.0.0.1:18084`의 `/api/v1/health`와 `/todos`를 확인한다.
  5. 남은 dangling 이미지를 정리한다.

  슬개 기술 연구소와 같은 방식이다.
- 롤백은 Actions → CI → Run workflow에서 `main`을 고르고 `ref`에 예전 커밋 SHA를 넣는다. 그 커밋으로 검사를 다시 돌린 뒤 배포한다. DB 마이그레이션은 되돌아가지 않으므로, 스키마가 바뀐 배포를 되돌릴 때는 DB를 따로 확인한다.

## 공개 저장소와 self-hosted runner

- 저장소가 공개라서, 외부 기여자가 보낸 PR의 워크플로는 저장소 주인이 승인해야 실행되도록 설정한다(Settings → Actions → Fork pull request workflows: 모든 외부 기여자 승인 필요).
- `deploy` 잡은 이 저장소의 `main` push와 수동 실행에서만 돈다.
- runner는 이 저장소 전용으로 등록한다(이름 `seulgae-lab`, 라벨 `self-hosted, linux, seulgae-lab`). Linux 사용자는 연구소 runner와 같은 `github-runner`(docker 그룹)이고, 설치 폴더는 `/opt/seulgae-lab/runner/odyssey-runner`이다.

## 운영 서버 폴더와 권한

| 경로 | 역할 |
|---|---|
| `/opt/seulgae-lab/apps/seulgae-odyssey` | 공용 앱 목록에서 운영 폴더를 가리키는 링크 |
| `/var/lib/seulgae-odyssey/` | `root:github-runner 0750` |
| `/var/lib/seulgae-odyssey/.env` | 포트·자원 한도·아침 요약 스위치, `*_IMAGE=odyssey-*:local` (`0640`) |
| `/var/lib/seulgae-odyssey/control/compose.yaml` | 관리자가 수동으로 다룰 때 쓰는 Compose 사본. 배포는 저장소의 `deploy/prd/compose.yaml`을 `--project-directory control`로 쓴다 |
| `/var/lib/seulgae-odyssey/secrets/` | App·Migrator 비밀번호. 폴더는 `root:github-runner 0750`, 파일은 `root:10001 0440`이라 runner는 내용을 읽지 못한다 |

- 백엔드와 마이그레이션 컨테이너는 `lab-infra`를 통해 `postgresql:5432/odyssey`에 연결한다.
- 프런트(nginx)는 `/api/`를 백엔드 `8080`으로 넘기고, 호스트에는 `127.0.0.1:18084`로만 연다.
- 공개 주소는 `https://seulgae-lab.tail2fcf41.ts.net/`이다. Tailscale Funnel HTTPS `443`이 `127.0.0.1:18084`로 전달한다. 이전 앱을 위한 HTTPS `8443`도 같은 대상으로 전달한다.

DB 계정은 다음과 같다.

| 계정 | 권한 |
|---|---|
| `odyssey_owner` | NOLOGIN, 스키마 소유 |
| `odyssey_migrator` | Flyway 전용. `SET ROLE odyssey_owner`로 DDL 실행 |
| `odyssey_app` | 앱 전용, DML만 |

`deploy/ci/create-test-db.sql`이 이 구성을 만든다.

## 최초 설치 (새 서버)

1. `/var/lib/seulgae-odyssey/{control,secrets}`를 만든다.
2. `secrets/`에 비밀번호를 생성해 넣는다.
   - `odyssey_app.password`, `odyssey_migrator.password`
   - 둘 다 `root:10001 0440`으로 맞춘다.
3. 관리자 셸에서 비밀번호를 환경변수로 넘겨 `create-test-db.sql`을 실행한다. 역할과 DB가 만들어진다.
4. `production.env.example`을 `.env`로 복사한다. `*_IMAGE=odyssey-{backend,frontend,migration}:local` 세 줄을 더한다.
5. 노트북에서 runner 등록 토큰을 서버 `/tmp/odyssey-runner.token`에 넣는다. 토큰을 채팅이나 화면에 띄우지 않는다.

   ```sh
   gh api -X POST repos/seulgae/seulgae-odyssey/actions/runners/registration-token --jq .token | ssh prd 'umask 077; cat > /tmp/odyssey-runner.token'
   ```

6. 서버에서 `sudo bash deploy/prd/setup-runner-host.sh`를 실행한다. 폴더에 runner 권한을 주고, runner를 등록해 서비스로 띄운다.
7. `main`에 푸시하면 첫 자동 배포가 된다.

## 상태 확인과 수동 조작

관리자 셸에서 다음과 같이 확인한다(`~/.bash_aliases`의 `odc` 별칭과 같다).

```sh
R=/var/lib/seulgae-odyssey
sudo docker compose -p odyssey --env-file $R/.env -f $R/control/compose.yaml ps
sudo docker compose -p odyssey --env-file $R/.env -f $R/control/compose.yaml logs --tail 100 backend frontend
sudo bash deploy/prd/follow-logs.sh odyssey backend
sudo bash deploy/prd/audit-db.sh
```

- 점검하려고 내릴 때는 `stop backend frontend`, 다시 올릴 때는 `up -d backend frontend`를 쓴다.
- 공용 DB는 오디세이 Compose가 관리하지 않는다.
- Flyway가 실패하면 앱 교체 전에 잡이 멈춘다. 헬스 확인이 실패하면 잡이 로그를 남기고 실패한다. 이때는 예전 커밋으로 롤백 배포한다.

## 전환 기록

- 2026-12: 새 서버로 옮기면서, 예전의 Tailscale OIDC + SSH 배포 계정 + GHCR 릴리스 방식을 연구소와 같은 self-hosted runner 방식으로 바꿨다. `deploy.yml`, `apply-release.sh`, `bootstrap-prod-host.sh`, `ssh-deploy-gateway.sh`를 지웠고, 서버의 `odyssey-deploy` 계정·sudoers·`state/`는 `setup-runner-host.sh`가 정리한다.
- GHCR의 예전 이미지와 `odyssey-<SHA>` 릴리스는 더 쓰지 않는다.
- 2026-12: 카카오 로그인과 모바일 푸시(Outbox → Kafka → FCM)를 없앴다(V25). 알림은 웹 벨과 아침 요약만 남았다. 로그인은 아이디·비밀번호뿐이다.
