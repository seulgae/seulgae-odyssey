# 오디세이 신규 인프라 전환

## 개발과 운영 흐름

- Windows에서 Java 17, Gradle Wrapper, Node 26.13.0을 사용한다. 백엔드는 `local` 프로필과 `deploy/dev-env.ps1` 또는 IntelliJ 실행 스크립트로 DEV PostgreSQL에 연결한다. 프런트는 `npm ci`와 `npm run dev`로 실행한다.
- DEV는 `seulgae-lab-dev`의 PostgreSQL 18.7을 사용한다. 로컬에서 연결할 때 주소는 `192.168.250.10:5432`이고 데이터베이스와 스키마는 모두 `odyssey`다.
- `develop`과 `main` 대상 PR, 두 브랜치의 푸시에서 CI가 실행된다. 격리 PostgreSQL에 Flyway와 DB 권한을 검증하고 백엔드 테스트, 프런트엔드 린트·빌드, 이미지와 Compose 설정을 검사한다. 수동 CI도 동일한 검사를 실행한다.
- `main` 푸시의 모든 검사에 성공하면 CI가 검사한 이미지 세 개를 GHCR에 게시한다. `odyssey-<SHA>` GitHub Release에 `images.json`과 격리 DB의 기준 스키마를 첨부한다. Manifest는 CI Run ID, 커밋, 이미지 digest, SQL 디렉터리 식별자와 기준 스키마 해시를 기록한다.
- 성공한 동일 저장소의 `main` 푸시 CI가 끝나고 `DEPLOY_ENABLED=true` 및 `DEPLOY_TARGET=seulgae-lab`이면 배포 워크플로가 `production` Environment에서 실행된다. Tailscale OIDC로 접속해 SSH로 Run ID와 SHA를 보낸다.

## 운영 서버 디렉터리와 권한

| 경로 또는 설정 | 역할 |
|---|---|
| `/opt/seulgae-lab/apps/seulgae-odyssey` | 공용 앱 목록에서 운영 경로를 가리키는 링크 |
| `/var/lib/seulgae-odyssey/control/` | root가 검토하고 설치한 Compose |
| `/var/lib/seulgae-odyssey/state/` | 배포 잠금, 검증된 DB 준비 기록과 현재 리비전 |
| `/var/lib/seulgae-odyssey/.env` | 포트·자원 한도·카카오 공개 설정 |
| `/var/lib/seulgae-odyssey/secrets/` | App·Migrator 비밀번호와 카카오 시크릿. 컨테이너에 필요한 파일만 마운트 |
| `odyssey-deploy` | Docker 그룹 미가입. root 소유의 공개 키 설정으로 지정된 명령만 허용 |

백엔드와 마이그레이션 컨테이너는 `lab-infra`를 통해 `postgresql:5432/odyssey`에 연결한다. 프런트는 Compose 네트워크에서 백엔드 `8080`으로 전달한다. 호스트 프런트는 `127.0.0.1:18084`를 사용한다. 연구소는 루프백 `18082`, Funnel HTTPS `443`을 사용한다. 오디세이는 최초 배포 검증 뒤 Funnel HTTPS `8443`을 별도로 설정한다. 메모리와 CPU 기본 한도는 실제 서버 여유와 두 서비스 동작을 확인한 뒤 조정한다.

운영기의 공용 `/opt/seulgae-lab` 및 `apps` 소유자는 UID 1000이다. root 배포 명령과 Compose는 공용 경로의 링크를 거치지 않고 `/var/lib/seulgae-odyssey`의 확인된 파일을 연다.

## GitHub와 Tailscale 설정

| 항목 | 값 |
|---|---|
| Repository variables | `DEPLOY_ENABLED=false`로 시작, `DEPLOY_TARGET=seulgae-lab`, `DEPLOY_HOST=seulgae-lab.tail2fcf41.ts.net` |
| Production environment secrets | `TS_AUDIENCE`, `TS_OAUTH_CLIENT_ID`, `DEPLOY_SSH_PRIVATE_KEY`, `DEPLOY_SSH_KNOWN_HOSTS` |
| OIDC Subject | `repo:seulgae@63417449/seulgae-odyssey@1472842989:environment:production` |
| OIDC workflow_ref | `seulgae/seulgae-odyssey/.github/workflows/deploy.yml@refs/heads/main` |
| Tailnet 연결 | `tag:odyssey-ci` → `tag:stlab-prd`의 TCP 22 |

저장소 API에서 immutable OIDC subject prefix를 확인했다. 최초 관리 배포가 성공한 뒤 승인받아 자동화를 켜고 실제 OIDC 교환 및 SSH 접근을 검증한다. 공개 저장소와 GHCR 패키지 공개 여부는 별개다. 비공개 이미지를 유지할 경우 root 전용 `secrets/ghcr-user`와 `secrets/ghcr-token`에 패키지 읽기 전용 인증을 준비한다. Release 메타데이터는 공개 API로 조회한다.

## 최초 호스트 설정과 배포

1. 관리자 권한으로 실제 Docker 네트워크, 기존 오디세이 서비스·타이머, 포트를 확인한다. 검토한 커밋의 `deploy/prd`에서 `sudo bash audit-db.sh`로 DB, 역할, 테이블별 데이터 존재 여부와 Flyway 이력을 읽기 전용으로 확인한다.
2. 영향 범위 승인 후 검토한 스크립트로 `sudo bash bootstrap-prod-host.sh <odyssey-deploy.pub 경로>`를 실행한다. 입력은 숨겨지며 기존 파일의 내용이 다르면 중단한다. 이후 SSH 접근은 공개 키, 강제 명령, root 소유 실행 경로, 인자 제한이 있는 sudo 규칙을 통과한다.
3. `main` CI가 만든 V8 릴리스의 Run ID와 커밋 SHA를 확인한다. 새 PRD에서 기존 스키마와 권한을 검토한 뒤 승인받아 `sudo /usr/local/sbin/odyssey-apply-release <Run ID> <SHA> baseline`을 실행한다. 스크립트는 검증된 CI V8 스키마와 PRD의 구조를 비교한 뒤 V8 이력을 등록한다. 이후 `audit-db.sh`로 App 계정의 Flyway 이력 접근이 막혀 있는지 확인한다.
4. `DEPLOY_ENABLED=false`를 유지하고 `sudo /usr/local/sbin/odyssey-apply-release <Run ID> <SHA>`로 최초 배포한다. 앱에는 App 비밀번호만 전달한다. Migrator 컨테이너가 검증·마이그레이션을 먼저 실행한다. 앱 교체 후에는 백엔드 Actuator, 프런트를 경유한 API, SPA 경로를 모두 확인한다.
5. `tailscale funnel status`로 기존 연구소 라우팅과 8443 사용 여부를 확인한다. 오디세이용 포트 사용 승인 후 `sudo tailscale funnel --bg --https=8443 http://127.0.0.1:18084`를 실행한다. 카카오 콘솔에 `https://seulgae-lab.tail2fcf41.ts.net:8443/api/v1/auth/kakao/callback`을 등록하고 `.env`의 `KAKAO_REDIRECT_URI`를 같은 값으로 맞춘다.
6. 외부 HTTPS, 회원·카카오 로그인, 재시작 뒤 JDBC 세션 유지, 연구소 서비스 상태를 확인한다. 결과를 보고하고 사용자 확인을 받은 뒤 `DEPLOY_ENABLED=true`로 전환한다.

## 상태 확인과 복구

관리자 셸의 `/var/lib/seulgae-odyssey`에서 다음 명령으로 상태와 로그를 확인한다.

```sh
sudo docker compose --env-file .env --env-file state/current.env -f control/compose.yaml ps
sudo docker compose --env-file .env --env-file state/current.env -f control/compose.yaml logs --tail 100 backend frontend
```

점검을 위해 내릴 때는 두 번째 명령의 `logs --tail 100 backend frontend`를 `stop backend frontend`로, 올릴 때는 `up -d --pull never backend frontend`로 바꾼다. 공용 DB는 오디세이 Compose의 관리 대상에서 제외한다.

Flyway 실패 시 앱 교체를 중단한다. 헬스 실패 시 SQL 디렉터리와 스키마 버전이 같은 직전 릴리스가 있을 때만 앱 이미지를 되돌린다. 그 외 실패나 중단은 `state/recovery-required`에 남는다. 관리자 확인 후 DB 이력·현재 실행 중인 digest·헬스를 대조하고, 복구가 끝난 뒤 기록을 정리한다. 이미지 롤백으로 DB 스키마나 데이터가 돌아오지는 않는다.

## 전환 기록

- 연구소는 운영 시작 시 DB 관리자 인증 오류를 수정했다. 두 프로젝트 모두 관리자 도구에서 컨테이너에 설정된 자격을 사용하고 TCP를 명시한다. 시크릿 값은 인자로 전달하거나 출력하지 않는다. 오디세이는 Gradle/Spring 기반 DEV Flyway와 운영 전용 Flyway 이미지를 사용하며 연구소의 V25 대신 V8을 검증한다.
- 신규 PRD에서 오디세이 systemd 단위와 기존 앱 디렉터리는 조회되지 않았다. 구형 Pull 코드와 이전 서버의 인증·Funnel 정리는 신규 운영 검증 후 대상별로 승인받아 진행한다.
- 전환 시작 시 저장소에서 접근 가능한 Git 커밋 90개와 완료된 Actions 로그 60개를 검사했다. 대표 PAT·Tailscale 키·개인 키·비밀번호 포함 PostgreSQL URI 형식의 일치는 없었다. GitHub Secret Scanning은 비활성 상태였다.
