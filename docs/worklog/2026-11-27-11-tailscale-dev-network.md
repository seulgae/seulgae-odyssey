# 2026-11-27 #11 — 집 밖에서도 개발 DB 쓰기 (Tailscale SSH 전환)

## 요청
- 개발 PC가 집 밖 네트워크에 있어 내부 LAN(192.168.0.191)으로 SSH가 안 된다.
- Tailscale을 거쳐 SSH로 접속하도록 바꾸고, 기존 개발 환경(DB 터널, Spring, IntelliJ)을 그대로 쓴다.
- 제한: 키 삭제·재생성 금지, 호스트 키 검증 유지, 서버·방화벽·Funnel·컨테이너·소스코드는 건드리지 않음.

## 바꾼 것
| 대상 | 이전 | 이후 |
|---|---|---|
| `~/.ssh/config`의 `invencore-server` HostName | `192.168.0.191` (집 LAN) | `100.82.87.57` (Tailscale) |
| 백업 | — | `~/.ssh/config.bak-20261127-141155` |

User·IdentityFile 같은 나머지 설정은 그대로 두었다. 프로젝트 코드는 바뀌지 않았다.

## 검증 결과
| 항목 | 결과 |
|---|---|
| Tailscale | `seulgae-home-server (100.82.87.57)` ping 성공 |
| SSH 별칭 | `ssh invencore-server` → `seulgae@seulgae-home-server`. 새 IP 호스트 키가 known_hosts에 이미 있어 검증을 끄지 않고 접속 |
| DB 터널 | `127.0.0.1:25432 → 서버 127.0.0.1:5432`, `Test-NetConnection` True |
| 실제 쿼리 | `odyssey_dev_app`으로 `odyssey_dev`/`odyssey` 스키마 조회 성공 (읽기 전용 검증 스크립트) |
| Spring | 같은 `DB_URL`로 dbTest·bootRun 정상 (문제집 작업 중 확인) |

## 겪은 문제
- 외부 네트워크에서 터널이 `Connection reset`으로 한 번 끊겼다. → 연결 유지 확인 간격을 15초(`ServerAliveInterval=15`, `ServerAliveCountMax=4`)로 줄여 다시 열었다.
- 이미 열려 있던 셸은 Tailscale을 설치하기 전에 시작돼 `tailscale` 명령을 찾지 못했다. → 설치 경로로 실행했다. 새 터미널에서는 PATH로 찾는다.

## 개념 복습
| 개념 | 한 줄 정리 |
|---|---|
| Tailscale | 내 기기끼리 사설 네트워크(tailnet)를 만들어, 어디서든 `100.x` 주소로 서로 접속하게 해 준다. 공유기 포트포워딩이 필요 없다. |
| SSH 별칭 | `~/.ssh/config`의 `Host` 이름만 쓰면 주소·사용자·키가 자동으로 채워진다. 주소가 바뀌어도 한 줄만 고치면 된다. |
| 호스트 키 검증 | 접속한 서버가 진짜 그 서버인지 확인하는 장치. 주소가 바뀌어도 같은 서버면 같은 키라서 검증을 끌 이유가 없다. |
| Windows OpenSSH vs Git Bash SSH | 둘은 다른 프로그램이다. Windows ssh-agent는 Windows OpenSSH만 쓸 수 있어서, Git Bash에서는 `C:\Windows\System32\OpenSSH\ssh.exe`를 직접 지정한다. |
