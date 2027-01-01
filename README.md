# 슬개오디세이 · Seulgae Odyssey

> 개발자로서 나의 정착지를 찾아가는 여정.

할 일을 관리하는 웹 앱입니다. 오늘 할 일과 일정을 기록하고, 계획을 지키면 음식 보상을 받습니다.

[운영 서비스](https://seulgae-lab.tail2fcf41.ts.net:8443/) · [GitHub Actions](https://github.com/seulgae/seulgae-odyssey/actions) · [릴리스 목록](https://github.com/seulgae/seulgae-odyssey/releases)

## 주요 기능

| 화면 | 경로 | 기능 |
| --- | --- | --- |
| 홈 | `/` | 할 일 요약(남은·오늘 마감·기한 지남·완료), 다가오는 할 일, 월간 마감 달력 |
| 오늘 To-do List | `/today-todos` | 오늘 마감 + 마감 지난 미완료 할 일, 완료 체크 |
| 일정 플래너 | `/todos` | 마감일·중요도·메모 기록, 주간·월간 보기, 선택 삭제와 계획 달성 보상 |
| 회사 지원 현황 | `/jobs` | 관심 공고와 지원 내역 등록, 진행 단계별 조회, 지원일·마감일·메모 관리 |
| 취업 준비 | `/research` | 면접 복기와 기술 노트 검색·편집, 손글씨 필기, 문제집·복습·오답 노트 |

로그인 전에는 둘러보기 화면을 사용할 수 있습니다. 개인 기록을 저장하려면 아이디로 로그인합니다. AI(ChatGPT·Gemini·Claude 등)를 활용한 가져오기는 화면에서 제공하는 프롬프트와 응답 붙여넣기로 진행합니다.

취업 준비 기능은 `odyssey.tb_odsy_research_owner`에 연결된 회원만 이용할 수 있습니다. 웹과 안드로이드 앱이 같은 `tech_lab` 테이블에 저장합니다. 로컬 환경에서 이 기능을 켜려면 이관된 스키마와 접근 권한을 준비하고 백엔드에 `ODYSSEY_RESEARCH_ENABLED=true`, 프런트엔드에 `VITE_RESEARCH_ENABLED=true`를 설정합니다.

## 기술 구성

| 영역 | 구성 |
| --- | --- |
| 프런트엔드 | React 19, Vite, Material UI, React Router |
| 백엔드 | Java 17, Spring Boot 4, Gradle Wrapper, Spring Security |
| 데이터 | PostgreSQL 18.7, Flyway, JDBC 세션 |
| 배포 | GitHub Actions(self-hosted runner), Docker Compose, Nginx, Tailscale Funnel |

`frontend/src/pages`는 화면을, `frontend/src/features`는 기능별 UI를, `frontend/src/api`는 API 호출을 담당합니다. 백엔드 도메인은 `backend/src/main/java/com/seulgae/odyssey`에 있고, 스키마 변경은 [Flyway 마이그레이션](backend/src/main/resources/db/migration)에 기록합니다.

## 로컬 개발

Java 17과 Node.js 26.13.0을 준비합니다. 팀의 개발 PostgreSQL을 사용할 경우 DEV 네트워크 접근 권한과 App·Migrator 자격 증명이 필요합니다.

### 백엔드

팀 개발 환경을 사용하는 Windows에서는 아래 두 파일에 발급받은 비밀번호를 각각 저장한 뒤 저장소 루트에서 실행합니다.

- `%USERPROFILE%\.config\seulgae-odyssey\odyssey_app.password`
- `%USERPROFILE%\.config\seulgae-odyssey\odyssey_migrator.password`

```powershell
. .\deploy\dev-env.ps1
Set-Location backend
.\gradlew.bat bootRun
```

별도 개발 DB를 쓰는 환경에서는 [환경 변수 예시](backend/.env.example)를 참고해 실행 환경에 DB 변수를 설정하고, Spring 프로필을 `local`로 지정합니다. App 계정은 서비스 데이터를 읽고 쓰고, Migrator 계정은 Flyway에 사용합니다. IntelliJ에서는 [개발 환경 실행 스크립트](deploy/dev-env-idea.bat)를 참고할 수 있습니다.

Windows에서 IntelliJ가 `Command line is too long`을 표시하면 **Run → Edit Configurations → OdysseyApplication → Modify options → Shorten command line**에서 **`@argFiles (Java 9+)`**를 선택하고 다시 실행합니다. [IntelliJ 실행 설정 문서](https://www.jetbrains.com/help/idea/run-debug-configuration-spring-boot.html)

### 프런트엔드

별도 터미널을 저장소 루트에서 엽니다.

```powershell
npm ci --prefix frontend
npm run dev --prefix frontend
```

브라우저에서 `http://localhost:5173`으로 접속합니다. Vite는 `/api` 요청을 `127.0.0.1:8080`으로 전달합니다. 백엔드 기동은 `http://localhost:5173/api/v1/health`로 확인할 수 있습니다.

## 검증과 협업

```powershell
# 저장소 루트
npm run lint --prefix frontend
npm run build --prefix frontend

# backend 디렉터리
.\gradlew.bat test
```

DB 통합 테스트는 준비된 **테스트 DB**에서 `.\gradlew.bat dbTest`로 실행합니다. [CI용 테스트 DB 초기화 SQL](deploy/ci/create-test-db.sql)과 [CI 워크플로](.github/workflows/ci.yml)에 스키마·권한 준비 절차가 있습니다.

- 일상 개발 기준은 `develop`이고, 운영 릴리스는 `develop`에서 `main`으로 올리는 PR로 진행합니다.
- `develop`·`main` 대상 PR과 두 브랜치의 푸시에서 CI가 실행됩니다. PR에 변경 범위, 확인한 시나리오, DB나 운영 설정의 변경 여부를 적습니다.
- Java·JSX 수정 시 기존 동작과 Javadoc·JSDoc 형식을 확인하고, 설명은 프로젝트 규칙에 맞춰 한국어로 작성합니다.

## 운영 배포

`main` 푸시(또는 `main`에서 수동 실행) CI의 검사가 모두 통과하면, 운영 서버 `seulgae-lab`에 설치한 self-hosted runner가 배포합니다. runner는 서버에서 이미지 세 개를 빌드하고, Flyway 마이그레이션을 실행한 뒤 백엔드와 프런트 컨테이너를 교체합니다. 마지막으로 `127.0.0.1:18084`의 API 헬스와 SPA 경로를 확인합니다. 슬개 기술 연구소와 같은 방식입니다.

롤백할 때는 Actions → CI → Run workflow에서 `main`을 고르고, `ref`에 되돌릴 커밋 SHA를 넣습니다. DB 마이그레이션은 되돌아가지 않습니다.

- [운영 구성·초기 설치·복구 절차](docs/production-rebuild.md)
- [운영 Compose](deploy/prd/compose.yaml) · [운영 실시간 로그 스크립트](deploy/prd/follow-logs.sh)
- [작업 기록](docs/worklog)

---

Developed by Seulgae Tech Lab
