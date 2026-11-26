# 2026-11-26 #03 — 대시보드 UI · 로그인 · 할 일/학습/지원 현황 백엔드

## 작업 요약
- **디자인**
  - 웹(md 이상)은 관리자 대시보드형 레이아웃이다. 좌측 사이드바, 상단 헤더, 둥근 회색 본문 영역, 그라데이션 요약 카드로 구성했다.
  - 모바일은 포트폴리오(seulgae.github.io) 모바일 디자인을 따랐다. teal 포인트색, 코드 스타일 로고 `odyssey(home);`, 하단 탭 이동을 쓴다.
- **첫 화면**: 로그인 / 회원가입 팝업이 뜬다. 성공하면 대시보드 메인으로 이동한다.
- **메뉴**: 홈(대시보드), 해야 할 일, 학습 진도, 회사 지원 현황. 지출 내역은 이번 범위에서 제외했다.
- **백엔드**: 회원·인증, 3개 도메인 CRUD, 대시보드 집계 API를 만들었다. 테이블은 `tb_odsy_*` 4개다.
- **패키지 구조**: 도메인별로 `controller / dto / entity / repository / service(+impl)`를 둔다. DTO 이름은 `*DTO` record로 짓는다.

## 테이블 설계 (Flyway `V1__create_core_tables.sql`)
| 테이블 | 용도 | 핵심 컬럼 |
|---|---|---|
| `tb_odsy_member` | 회원 | `login_id`(UNIQUE), `password_hash`, `nickname` |
| `tb_odsy_todo` | 해야 할 일 | `title`, `due_date`, `priority`(LOW/MEDIUM/HIGH), `completed`, `completed_at` |
| `tb_odsy_study` | 학습 진도 | `title`, `unit`, `total_amount`, `current_amount` (CHECK 0 ≤ current ≤ total) |
| `tb_odsy_job_application` | 회사 지원 현황 | `company_name`, `status`(6단계), `applied_date`, `deadline_date`, `posting_url` |

- 모든 테이블에 `created_at`과 `updated_at`(timestamptz)이 있다.
- 모든 도메인 테이블은 `member_id` FK를 가지며, 회원을 지우면 함께 삭제된다(ON DELETE CASCADE).
- 학습 상태(시작 전 / 진행 중 / 완료)는 컬럼으로 저장하지 않는다. 진도에서 계산하므로 값이 어긋날 수 없다.
- 이름 규칙은 PK `<이름>_id`, `fk_`, `ix_`, `ck_`, `uk_` 접두사다.

## 핵심 결정과 이유
| 결정 | 이유 |
|---|---|
| **세션 쿠키 인증** (JWT 아님) | 프론트와 백엔드가 같은 Origin(`/api` Proxy)을 쓴다. HttpOnly 쿠키는 JS로 탈취할 수 없고, 로그아웃은 서버가 세션을 지우면 끝난다. |
| **CSRF `csrf.spa()`** | 쿠키 인증은 CSRF 공격 대상이 된다. 서버가 준 `XSRF-TOKEN` 쿠키 값을 `X-XSRF-TOKEN` 헤더로 다시 보내야 변경 요청이 통과한다. |
| **로그인 직후 세션 ID 재발급** | 세션 고정(Session Fixation) 공격을 막는다. |
| **비밀번호는 `{bcrypt}` 해시만 저장** | `DelegatingPasswordEncoder`를 쓴다. 앞에 붙는 `{bcrypt}` 접두사 덕분에 나중에 알고리즘을 바꿔도 기존 해시를 읽을 수 있다. |
| **남의 데이터 요청은 404** | 403을 주면 "그 ID가 존재한다"는 정보가 새기 때문이다. |
| **Flyway는 migrator 계정 + `SET ROLE owner`** | 앱 계정(`odyssey_dev_app`)은 DDL 권한이 없다. 테이블 소유자를 owner 역할로 두면 Default Privileges가 앱 계정에 DML 권한을 자동으로 준다. |
| **CRUD는 JPA, 대시보드 집계는 MyBatis** | `count(*) FILTER (WHERE ...)` 같은 집계는 SQL로 쓰는 편이 읽기 쉽다. |
| **'오늘'은 `Asia/Seoul` 기준으로 서버에서 계산해 SQL에 전달** | DB 서버 시간대(UTC일 수 있음)와 상관없이 한국 날짜로 계산하기 위해서다. |

## API
```
POST /api/v1/auth/signup | login | logout     GET /api/v1/auth/me | csrf
GET|POST /api/v1/todos           PUT|DELETE /api/v1/todos/{id}           PATCH /{id}/completed
GET|POST /api/v1/studies         PUT|DELETE /api/v1/studies/{id}         PATCH /{id}/progress
GET|POST /api/v1/job-applications PUT|DELETE /api/v1/job-applications/{id} PATCH /{id}/status
GET /api/v1/dashboard
```
- 오류 응답은 모두 `ProblemDetail`(RFC 9457) 형식이다.
- 프론트는 응답의 `detail` 값을 그대로 사용자에게 보여준다.

## 실행한 명령과 결과
```
gradlew test        → 11 tests, 0 failures   (DB 없이: 보안 규칙·검증·엔티티 규칙)
gradlew dbTest      → 8 tests, 0 failures    (실제 PostgreSQL: Flyway 적용, 권한, 가입→API→대시보드 흐름)
npm run lint        → 오류 0
npm run build       → 성공 (번들 597kB 경고만 있음)
```

### dbTest가 처음에 실패했던 두 가지
1. **`password authentication failed for user "odyssey_dev_migrator"`**
   - migrator 비밀번호를 잘못 입력해서 생긴 오류다. 다시 입력하니 통과했다.
2. **대시보드 "남은 할 일" 기대값 1, 실제 2**
   - 테스트 전체가 하나의 트랜잭션이라, JPA로 바꾼 완료 상태가 아직 DB에 쓰이지 않은(flush 전) 상태였다.
   - MyBatis는 Hibernate 영속성 컨텍스트를 거치지 않고 DB를 직접 읽기 때문에 그 변경을 보지 못했다.
   - 테스트에서 `entityManager.flush()`를 호출하도록 고쳤다.
   - 실제 요청은 API 호출마다 커밋되므로 이 문제가 없다.

## 이번에 확인된 Phase 01 미검증 항목
| 항목 | 결과 |
|---|---|
| Default Privileges가 새 테이블에 적용되는가 | 적용된다. owner가 만든 테이블 4개 모두 앱 계정에 DML 권한이 있다. |
| migrator의 SET ROLE DDL | 동작한다. 테이블 소유자가 `odyssey_dev_owner`로 확인됐다. |
| JPA와 MyBatis가 같은 트랜잭션에 있을 때 | 같은 커넥션을 쓰지만 JPA 변경은 flush 전까지 MyBatis에 보이지 않는다. 같은 트랜잭션에서 섞어 쓸 때는 주의가 필요하다. |

## 브라우저 확인 (Vite + bootRun, 테스트 계정)
- 회원가입 후 대시보드로 바로 이동한다. 로그아웃하면 로그인 팝업으로 돌아가고 API는 401을 돌려준다.
- 틀린 비밀번호를 넣으면 "아이디 또는 비밀번호가 올바르지 않습니다."가 표시된다.
- 할 일 추가·수정, D-day 칩, 학습 +1(31 → 32, 80%), 지원 단계 칩 변경이 모두 동작한다.
- 대시보드 집계가 정확했다: 남은 할 일 3 / 오늘 마감 1 / 기한 지남 1, 평균 진도 56%.
- 다른 계정으로 로그인하면 지원 내역이 0건으로 보인다. 회원별 데이터 분리가 확인됐다.
- 데스크톱(1440px)과 모바일(375px) 레이아웃을 모두 확인했다.

## 개념 복습
| 개념 | 한 줄 정리 |
|---|---|
| Flyway | `V1__*.sql`처럼 버전이 붙은 SQL을 순서대로 한 번씩만 실행한다. 실행 이력은 `flyway_schema_history` 테이블에 남는다. |
| CSRF | 다른 사이트가 내 쿠키를 이용해 요청을 보내는 공격이다. 쿠키로는 보낼 수 없는 헤더 값을 함께 요구해서 막는다. |
| 세션 vs JWT | 세션은 상태를 서버가 들고 있어서 즉시 무효화할 수 있다. JWT는 서버가 상태를 갖지 않지만 만료 전 무효화가 어렵다. |
| 영속성 컨텍스트 flush | JPA는 변경을 모아 두었다가 flush 시점에 SQL로 보낸다. 커밋 직전이나 JPQL 실행 직전에 자동으로 flush된다. |

## 남은 일
- CI/CD는 내일 진행한다(사용자 계획).
- 개발 DB에 브라우저 확인용 테스트 계정 2개(`ui_check`, `ui_check2`)와 예시 데이터가 남아 있다. 지울지 결정이 필요하다.
- 번들 597kB 경고: 화면별 코드 분할(lazy import)을 나중에 검토한다.
- Pretendard 글꼴은 불러오지 않았다. 설치되지 않은 PC에서는 맑은 고딕으로 보인다.
- 실행 방법: 환경변수 `DB_MIGRATOR_USERNAME`과 `DB_MIGRATOR_PASSWORD`가 추가로 필요하다. 예시는 `backend/.env.example`에 있다.
