# Odyssey Ubuntu 배포

GitHub Actions는 `develop`과 `main`을 검증하고, `main` 푸시가 성공하면 같은 커밋의 실행 JAR과 프론트 빌드를 하나의 산출물로 보관한다. 홈서버의 systemd 타이머는 현재 `main` SHA와 정확히 일치하는 성공 실행의 산출물을 가져온다.

## 최초 설치

Ubuntu 24.04와 로컬에 게시된 `postgres-postgres-1` 컨테이너를 기준으로 한다. 기존 Tailscale Funnel은 443에서 운영 중이며 Odyssey는 Tailscale 전용 HTTPS 8443을 사용한다. Ubuntu 내부에서는 Nginx가 `127.0.0.1:18083`, Spring Boot가 `127.0.0.1:8080`을 사용한다.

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
sudo tailscale serve --bg --https=8443 http://127.0.0.1:18083
tailscale serve status
sudo systemctl enable --now odyssey-deploy.timer
```

## 운영

- 배포 및 애플리케이션 로그는 `journalctl -u odyssey-deploy.service -u odyssey.service`에서 확인한다.
- 새 릴리스가 DB를 포함한 Actuator 상태 검사에 실패하면 이전 릴리스를 다시 시작한다. 같은 SHA는 자동 재시도에서 제외된다. 원인을 수정한 새 커밋을 `main`에 반영하거나, 서버 설정만 고친 경우 `sudo rm -f /srv/odyssey/failed-sha` 후 배포 서비스를 수동으로 시작한다.
- 애플리케이션 롤백과 Flyway 마이그레이션은 별개다. 기존 애플리케이션도 동작할 수 있는 스키마 변경을 사용하고 호환성을 깨는 마이그레이션 전에는 DB 백업과 복원 경로를 확인한다.
- 산출물은 GitHub에서 30일간 보관된다. 서버 릴리스는 이전 버전 복구를 위해 남겨둔다. 디스크 정리 시 `current`와 `last-good`의 대상 및 직전 복구에 필요한 릴리스를 먼저 확인한다.
- 토큰을 갱신할 때는 `/etc/odyssey/github-token`을 교체하고 권한이 `root:root`, `0600`인지 확인한다.
