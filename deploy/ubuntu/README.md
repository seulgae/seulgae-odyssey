# Odyssey Ubuntu 배포

`main`의 CI가 통과하면 GHCR에 프론트엔드와 백엔드 이미지를 게시한다. 서버의 systemd 타이머는 현재 `main`에 해당하는 성공 실행의 manifest를 확인하고, 이미지 digest로 Docker Compose를 배포한다.

## 설치

1. 기존 PostgreSQL 컨테이너 `postgres-postgres-1`과 Docker Compose가 있는 Ubuntu 서버에 이 디렉터리를 복사한다.
2. `sudo bash install.sh`로 운영 DB 설정과 GitHub 조회 토큰을 준비한다. 저장소 전용 fine-grained PAT에는 `Actions: Read` 및 `Contents: Read`를 설정한다. 운영 DB가 이미 서비스 중이면 기존 접속 설정을 `/etc/odyssey/odyssey.env`에 먼저 제공한다.
3. GHCR에서 비공개 이미지를 가져올 [classic 토큰](https://github.com/settings/tokens/new?scopes=read%3Apackages)에 `read:packages`만 설정한다. `main` CI가 이미지를 게시하면 `sudo bash install-images.sh`를 실행한다. 토큰은 서버 터미널에 입력한다.
4. 로컬 상태와 공개 주소를 확인하고 자동 배포를 활성화한다.

```bash
curl -fsS http://127.0.0.1:18085/actuator/health
curl -fsS http://127.0.0.1:18084/api/v1/health
sudo tailscale funnel --bg --https=8443 http://127.0.0.1:18084
curl -fsS https://seulgae-home-server.tailac4b36.ts.net:8443/api/v1/health
sudo systemctl enable --now odyssey-images-deploy.timer
```

## 운영

- Compose 파일과 배포 스크립트는 `/opt/homeserver/apps/seulgae-odyssey`에, 배포 상태는 그 아래 `images`에 둔다. DB 접속 설정과 토큰은 `/etc/odyssey`에서 읽는다.
- 배포 로그는 `journalctl -u odyssey-images-deploy.service`에서, 컨테이너는 `docker ps --filter label=com.docker.compose.project=odyssey`로 확인한다.
- 배포에 실패하면 직전에 확인된 이미지로 복구하고 해당 SHA의 자동 재시도를 중단한다. 서버 설정을 수정한 뒤 같은 SHA를 다시 배포하려면 `sudo rm -f /opt/homeserver/apps/seulgae-odyssey/images/failed-sha`를 실행한 뒤 `sudo systemctl start odyssey-images-deploy.service`를 실행한다.
- 이미 적용된 Flyway 변경은 이미지 복구 후에도 유지된다. 호환성을 깨는 스키마 변경 전에는 수동 DB 백업과 복원 경로를 확인한다.
- manifest는 GitHub Actions 산출물로 30일간 보관한다. 토큰을 교체할 때는 서버에서 소유자 `root:root`, 권한 `0600`을 확인한다.

Docker 배포 경로 전환을 끝낸 서버에서 옛 JAR·Nginx 설정을 정리할 때는 `sudo bash archive-legacy.sh`를 실행한다. 운영 Compose의 경로와 상태를 검증한 뒤 이전 파일을 `/opt/homeserver/backups/odyssey-legacy` 아래에 보관한다.
