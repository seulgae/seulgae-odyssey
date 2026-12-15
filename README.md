# 슬개오디세이 · Seulgae Odyssey

> 개발자로서 나의 정착지를 찾아가는 여정.

할 일, 기술 학습, 채용 공고와 지원 이력을 한곳에서 관리하는 웹 앱입니다. 면접 복기와 학습을 일상에 기록하고, 관심 있는 공고를 발견한 시점부터 지원 결과까지 이어서 관리합니다.

[운영 서비스](https://seulgae-lab.tail2fcf41.ts.net:8443/) · [GitHub Actions](https://github.com/seulgae/seulgae-odyssey/actions) · [릴리스 목록](https://github.com/seulgae/seulgae-odyssey/releases)

## 주요 기능

| 화면 | 경로 | 기능 |
| --- | --- | --- |
| 홈 | `/` | 할 일·학습·지원 현황 요약, 할 일과 채용 공고의 월간 마감 달력 |
| 오늘 To-do List | `/today-todos` | 오늘 마감 + 마감 지난 미완료 할 일, 완료 체크 |
| 일정 플래너 | `/todos` | 마감일·중요도·메모 기록, 주간·월간 보기, 선택 삭제와 계획 달성 보상 |
| 학습 목록 | `/books` | 문제집 등록과 구독, 문제집 풀이 |
| 학습 진도 | `/studies` | 책·강의 진도 기록, 구독 문제집 연결, 페이지당 9건 표시 |
| 채용 공고 | `/postings` | 공용 공고 등록, 검색·필터·정렬, 마감 확인, 지원 현황에 담기 |
| 회사 지원 현황 | `/jobs` | 관심부터 지원 완료, 서류 합격, 면접, 최종 결과까지 단계별 관리 |
| 뽀모도로 | `/pomodoro` | 집중·휴식 시간과 반복 횟수 설정, 회차별 자동 휴식, 가로 집중 화면, 일시정지·재개 |

로그인 전에는 둘러보기 화면을 사용할 수 있습니다. 개인 기록을 저장하거나 공고를 등록하려면 아이디 또는 카카오로 로그인합니다. AI(ChatGPT·Gemini·Claude 등)를 활용한 가져오기는 화면에서 제공하는 프롬프트와 응답 붙여넣기로 진행합니다.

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

별도 개발 DB를 쓰는 환경에서는 [환경 변수 예시](backend/.env.example)를 참고해 실행 환경에 DB 변수를 설정하고, Spring 프로필을 `local`로 지정합니다. App 계정은 서비스 데이터를 읽고 쓰고, Migrator 계정은 Flyway에 사용합니다. 카카오 로그인을 확인하려면 예시 파일의 카카오 설정을 추가합니다. IntelliJ에서는 [개발 환경 실행 스크립트](deploy/dev-env-idea.bat)를 참고할 수 있습니다.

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
