# Odyssey Ubuntu 배포

## Docker 이미지 배포

`frontend`, `backend`, `operations` 검증을 통과한 `main`에서 GHCR로 두 이미지를 게시한다. `odyssey-images-<SHA>` 산출물에 CI 실행 ID와 이미지 digest가 기록된다. Ubuntu 타이머는 현재 `main` 커밋과 일치하는 성공 실행을 조회하고, 두 digest를 Docker Compose로 배포한다.

1. 기존 `/etc/odyssey/github-token`과 `/etc/odyssey/odyssey.env`를 사용한다. GHCR 비공개 이미지 pull을 위해 [classic 토큰](https://github.com/settings/tokens/new?scopes=read%3Apackages)을 별도로 발급하고 `read:packages`만 활성화한다.
2. `main` CI에서 두 이미지가 게시되면 이 디렉터리를 Ubuntu에 복사하고 `sudo bash install-images.sh`를 실행한다. 새 토큰은 요청 화면에 직접 입력한다.
3. 새 컨테이너에서 상태 검사를 통과한 뒤, 기존 Odyssey 공개 URL이 새 프론트엔드를 가리키도록 변경한다.

```bash
curl -fsS http://127.0.0.1:18085/actuator/health
curl -fsS http://127.0.0.1:18084/api/v1/health
sudo tailscale funnel --bg --https=8443 http://127.0.0.1:18084
```

4. 외부에서 Odyssey URL을 확인하고 Docker 배포 타이머를 켠다. 이전 타이머와 앱 서비스는 정지한다.

```bash
sudo systemctl enable --now odyssey-images-deploy.timer
sudo systemctl disable --now odyssey-deploy.timer odyssey.service
```

Compose 파일과 배포 스크립트는 `/opt/homeserver/apps/seulgae-odyssey`에 설치한다. 서버에 이전 경로의 이미지 배포를 설치한 상태라면 최신 설치 파일을 복사하고 `sudo bash install-images.sh`를 다시 실행한다. 설치기는 타이머를 잠시 멈추고 기존 배포 상태를 복사한 뒤 새 경로에서 배포 서비스와 헬스 체크를 실행한다. 실패하면 기존 서비스 정의를 복원한다. DB 접속 설정과 토큰은 `/etc/odyssey`에서 읽는다.

Docker 배포에 실패하면 직전에 확인된 이미지로 복구하고 해당 SHA의 자동 재시도를 멈춘다. 로그는 `journalctl -u odyssey-images-deploy.service`, 컨테이너 상태는 `docker ps --filter label=com.docker.compose.project=odyssey`에서 확인한다. 서버 설정만 수정해서 같은 SHA를 다시 배포할 때는 `sudo rm -f /opt/homeserver/apps/seulgae-odyssey/images/failed-sha` 후 배포 서비스를 시작한다.

호스트 서비스로 전환해야 할 경우 이전 앱 서비스를 시작하고 8443 Funnel의 대상을 `http://127.0.0.1:18083`으로 변경한다. 이미 반영된 Flyway 마이그레이션은 유지되므로 이전 앱의 스키마 호환성을 확인한다.

## 기존 JAR 배포에서 사용한 설정

이전 워크플로에서 게시한 배포용 JAR과 정적 파일을 사용하는 서버 구성을 기록한다. 아래 경로는 Docker 전환 시 기존 운영 환경과 초기 접속 확인에 사용한다.

## 최초 설치

Ubuntu 24.04와 로컬에 게시된 `postgres-postgres-1` 컨테이너를 기준으로 한다. 연구소는 기존 Tailscale Funnel 443을 사용하고, Odyssey는 별도 Funnel HTTPS 8443을 사용한다. Ubuntu 내부에서는 Nginx가 `127.0.0.1:18083`, Spring Boot가 `127.0.0.1:8080`을 사용한다.

1. `seulgae/seulgae-odyssey` 저장소 전용 fine-grained PAT를 발급하고 `Actions: Read` 및 `Contents: Read` 권한을 부여한다. 생성 직후 표시되는 `github_pat_`로 시작하는 값을 복사한다. [Fine-grained 토큰 만들기](https://github.com/settings/personal-access-tokens/new)
2. 이 디렉터리의 파일을 Ubuntu에 복사하고 해당 디렉터리에서 `sudo bash install.sh`를 실행한다. 입력창에 토큰을 붙여넣고 Enter를 누른다. 토큰 값은 화면에 표시되지 않으며, GitHub에서 권한이 확인된 경우에만 서버에 저장된다. 설치 프로그램은 운영 DB가 없으면 생성하고, 새 설치에서 앱 및 Flyway 계정 비밀번호를 생성해 root 전용으로 저장한다. 운영 DB가 이미 서비스 중이면 기존 접속 설정을 `/etc/odyssey/odyssey.env`에 먼저 제공해야 한다.
3. GitHub에서 `main`의 `CI`가 성공하고 `odyssey-<SHA>` 산출물이 표시되면 최초 배포 및 상태 확인을 수행한다.

```bash
sudo systemctl start odyssey-deploy.service
sudo journalctl -u odyssey-deploy.service -n 30 --no-pager
curl -fsS http://127.0.0.1:8080/actuator/health
curl -fsS http://127.0.0.1:18083/api/v1/health
```

4. 내부 확인이 통과하면 Tailscale에 Odyssey를 연결하고 타이머를 켠다. Tailscale 주소에서 로그인, 할 일 등록, `/todos` 새로고침을 확인한다.

```bash
sudo tailscale funnel --bg --https=8443 http://127.0.0.1:18083
tailscale funnel status
sudo systemctl enable --now odyssey-deploy.timer
```

## 운영

- 배포 및 애플리케이션 로그는 `journalctl -u odyssey-deploy.service -u odyssey.service`에서 확인한다.
- 새 릴리스가 DB를 포함한 Actuator 상태 검사에 실패하면 이전 릴리스를 다시 시작한다. 같은 SHA는 자동 재시도에서 제외된다. 원인을 수정한 새 커밋을 `main`에 반영하거나, 서버 설정만 고친 경우 `sudo rm -f /srv/odyssey/failed-sha` 후 배포 서비스를 수동으로 시작한다.
- 애플리케이션 롤백과 Flyway 마이그레이션은 별개다. 기존 애플리케이션도 동작할 수 있는 스키마 변경을 사용하고 호환성을 깨는 마이그레이션 전에는 DB 백업과 복원 경로를 확인한다.
- 산출물은 GitHub에서 30일간 보관된다. 서버 릴리스는 이전 버전 복구를 위해 남겨둔다. 디스크 정리 시 `current`와 `last-good`의 대상 및 직전 복구에 필요한 릴리스를 먼저 확인한다.
- 토큰을 갱신할 때는 `/etc/odyssey/github-token`을 교체하고 권한이 `root:root`, `0600`인지 확인한다.
