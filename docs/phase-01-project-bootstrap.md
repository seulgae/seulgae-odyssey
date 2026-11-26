# Phase 01 — Project Bootstrap

> Seulgae Odyssey · Seulgae Tech Lab · *Until I find my harbor.*
> 작업일: 2026-11-26 · 브랜치: `navigator` · 커밋: `54b7094`

이 문서는 Phase 01(초기 개발 환경 구축)의 결정 사항, 구성, 검증 결과, 과정에서 겪은 문제를 정리한 기록이다.
외부 공유(블로그 등) 전 **[공개 전 확인 사항](#11-공개-전-확인-사항)** 을 먼저 확인한다.

---

## 1. 목표와 범위

| 구분 | 내용 |
|---|---|
| 목표 | Monorepo(Frontend/Backend 분리) 초기 환경 구축 + 기존 홈서버 PostgreSQL 연동 검증 |
| 포함 | 디렉터리 구조, Spring Boot 초기 환경, React 초기 환경, PostgreSQL 연동, Git 표준 파일 |
| 제외 | 회원/인증(JWT), 업무 테이블, Flyway, PWA/Web Push, Docker/Nginx 배포, CI/CD |

### 완료 기준 충족 여부

| # | 기준 | 결과 |
|---|---|---|
| 1 | navigator 브랜치에서만 작업 | 충족 |
| 2 | 하나의 Git Repository에서 Frontend/Backend 관리 | 충족 |
| 3 | Java 17 Spring Boot 빌드 | 충족 |
| 4 | React 빌드 | 충족 |
| 5 | Frontend/Backend 독립 구동 | 충족 |
| 6 | Frontend → Backend API 호출 | 충족 |
| 7 | 기존 PostgreSQL 18과 안전한 연결 | 충족 |
| 8 | JPA, MyBatis 초기화 | 충족 |
| 9 | 기존 서버/서비스 무영향 | 충족 (신규 DB/Role만 생성) |
| 10 | 인증정보 소스코드 미포함 | 충족 |
| 11 | 범위 임의 확장 없음 | 충족 |
| 12 | 실제 실행 결과로 검증 | 충족 |

---

## 2. 개발 환경

| 항목 | 값 | 비고 |
|---|---|---|
| OS | Windows 11 | 개발 PC |
| JDK | Amazon Corretto 17.0.21 | `%USERPROFILE%\.jdks\` 에 설치, **PATH/JAVA_HOME 미설정** |
| Node.js / npm | 26.13.0 (LTS "Lithium") / 11.20.0 | |
| Git | 2.56.0 | |
| 대상 서버 | Ubuntu 24.04 홈서버 | PostgreSQL 18.7 Docker 컨테이너 |

---

## 3. 기술 스택과 버전 선정

### 3.1 Backend

| 기술 | 버전 | 관리 방식 |
|---|---|---|
| Java (Toolchain) | 17 | `java.toolchain.languageVersion = 17` |
| Spring Boot | **4.1.3** | Gradle Plugin |
| Spring Framework | 7.0.11 | Boot BOM |
| Hibernate ORM | 7.4.15.Final | Boot BOM |
| HikariCP | 7.0.2 | Boot BOM |
| PostgreSQL JDBC | 42.7.14 | Boot BOM |
| Hibernate Validator | 9.1.6.Final | Boot BOM |
| Tomcat | 11.0.27 | Boot BOM |
| Jackson | 3.1.8 (`tools.jackson`) | Boot BOM |
| MyBatis Spring Boot Starter | **4.1.0** (MyBatis 3.5.19, mybatis-spring 4.1.0) | 직접 버전 지정 |
| Gradle Wrapper | 9.9.2 | 공식 SHA-256 체크섬 일치 확인 |

**Spring Boot 4.2.0이 아닌 4.1.3을 선택한 이유**

- 작업 시점 최신 GA는 4.2.0이었다.
- MyBatis 공식 README: `master(4.1.x) → Spring Boot 4.1`, `4.0.x → Spring Boot 4.0`. Boot 4.2 대응 Starter는 아직 없다.
- Spring Initializr 메타데이터는 MyBatis를 `[4.0.0, 4.1.0-M1)` 즉 Boot 4.0.x에서만 허용한다. Boot 4.1.3 + `mybatis` 의존성으로 요청하면 `Dependency 'mybatis' is not compatible with Spring Boot 4.1.3` (400) 응답을 받는다.
- 결론: **공식 호환이 명시된 조합(Boot 4.1.3 + Starter 4.1.0)** 을 선택하고, Initializr에서는 MyBatis를 제외하고 생성한 뒤 직접 추가했다.
- Boot 4.0.x + Starter 4.0.1 조합도 가능했지만, 4.0 라인은 OSS 지원 종료가 더 가깝다.

### 3.2 Frontend

| 기술 | 버전 |
|---|---|
| Vite | 8.3.8 (create-vite 9.3.4) |
| @vitejs/plugin-react | 6.x |
| React / React DOM | 19.3.1 |
| React Router | 7.18.7 (`react-router-dom`) |
| MUI (`@mui/material`, `@mui/icons-material`) | 9.6.0 |
| Emotion (`@emotion/react`, `@emotion/styled`) | 11.14.x |
| ESLint | 10.15.0 (+ `@eslint/js`, `eslint-plugin-react-hooks` 7, `eslint-plugin-react-refresh`, `globals`) |

- `npm audit` 결과 취약점 0건.
- 최신 create-vite React 템플릿은 lint 도구로 **oxlint** 를 기본 포함한다. 확정 스택이 ESLint이므로 oxlint를 제거하고 ESLint flat config로 교체했다.
- 템플릿의 `@types/react*`(JS 프로젝트에서 불필요), 데모 컴포넌트/에셋, Vite 로고는 제거했다.

---

## 4. 프로젝트 구조

```
seulgae-odyssey/
├── .gitignore / .gitattributes / .editorconfig
├── README.md
├── docs/
│   └── phase-01-project-bootstrap.md
├── backend/
│   ├── build.gradle, settings.gradle, gradlew, gradlew.bat
│   ├── gradle/wrapper/ (gradle-wrapper.jar, gradle-wrapper.properties)
│   ├── .env.example
│   └── src/
│       ├── main/java/com/seulgae/odyssey/
│       │   ├── OdysseyApplication.java
│       │   └── global/health/HealthController.java
│       ├── main/resources/
│       │   ├── application.yml          # 공통
│       │   └── application-local.yml    # 로컬(DB 환경변수)
│       └── test/java/com/seulgae/odyssey/
│           ├── global/health/HealthControllerTest.java   # DB 불필요
│           └── DatabaseConnectionTest.java               # @Tag("db")
└── frontend/
    ├── package.json, package-lock.json
    ├── vite.config.js, eslint.config.js, index.html
    └── src/
        ├── main.jsx
        ├── app/        App.jsx(라우팅·테마), theme.js
        ├── components/ AppLayout.jsx(Header·하단 Nav), navItems.js
        ├── pages/      HomePage.jsx
        ├── features/health/ BackendStatusCard.jsx
        ├── api/        client.js(fetch), health.js
        └── styles/     global.css
```

- 아키텍처 방향: Monorepo · Modular Monolith · Package by Feature.
- 업무 도메인 패키지(`domain.member`, `domain.finance` …)는 실제 코드가 생길 때 만든다. 빈 패키지/`.gitkeep` 은 만들지 않았다.
- `global` 패키지: 도메인 공통 기능. 현재는 상태 확인 API만 존재.

---

## 5. Backend 구성

### 5.1 의존성 (`build.gradle`)

```groovy
implementation 'org.springframework.boot:spring-boot-starter-webmvc'
implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
implementation 'org.springframework.boot:spring-boot-starter-validation'
implementation 'org.springframework.boot:spring-boot-starter-actuator'
implementation 'org.mybatis.spring.boot:mybatis-spring-boot-starter:4.1.0'
runtimeOnly 'org.postgresql:postgresql'

testImplementation 'org.springframework.boot:spring-boot-starter-webmvc-test'
testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
```

- Spring Boot 4부터 starter가 기술별로 세분화되었다. (`starter-web` → `starter-webmvc`, 테스트도 `starter-webmvc-test` 등)
- Spring이 관리하는 의존성은 버전을 쓰지 않는다. BOM 밖의 MyBatis만 버전을 명시한다.
- 수동 `DataSource`, `EntityManagerFactory`, `SqlSessionFactory`, `TransactionManager` Bean은 **하나도 만들지 않았다.** 모두 Auto Configuration.

### 5.2 설정

`application.yml` (공통)

```yaml
spring:
  application:
    name: odyssey
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: none        # JPA가 스키마를 생성/수정/삭제하지 않음
  sql:
    init:
      mode: never           # schema.sql / data.sql 실행 안 함

mybatis:
  configuration:
    map-underscore-to-camel-case: true

management:
  endpoints:
    web:
      exposure:
        include: health    # health 외 Endpoint 비공개
  endpoint:
    health:
      show-details: never
      show-components: never
```

`application-local.yml` (로컬)

```yaml
server:
  address: 127.0.0.1        # 로컬 인터페이스에만 바인딩
  port: 8080

spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    hikari:
      pool-name: odyssey-hikari
      maximum-pool-size: 4  # app Role CONNECTION LIMIT 8 = bootRun(4) + dbTest(4)
```

**안전장치 검증 결과**

| 실행 조건 | 결과 |
|---|---|
| 프로파일 미지정 | 기동 실패 — `Failed to configure a DataSource: 'url' attribute is not specified` |
| `local` + 환경변수 없음 | 기동 실패 — `'url' must start with "jdbc"` |

→ 기본 활성 프로파일을 두지 않고, DB 접속 정보에 기본값을 두지 않았기 때문에 **환경변수 누락 시 다른 DB로 연결될 가능성이 없다.**

### 5.3 API

| Endpoint | 용도 | 응답 |
|---|---|---|
| `GET /api/v1/health` | Frontend ↔ Backend HTTP 통신 확인 (DB 미포함) | `{"status":"UP"}` |
| `GET /actuator/health` | DB 포함 애플리케이션 상태 | `{"groups":["liveness","readiness"],"status":"UP"}` |
| `GET /actuator/env` 등 | 비공개 | 404 |

### 5.4 테스트 분리

| Gradle 태스크 | 대상 | DB 필요 |
|---|---|---|
| `test` | `@Tag("db")` 제외 — `HealthControllerTest` (`@WebMvcTest` 슬라이스) | 불필요 |
| `dbTest` | `@Tag("db")` 만 — `DatabaseConnectionTest` (`@SpringBootTest` + `local`) | 필요 (Tunnel + 환경변수) |

`DatabaseConnectionTest` 검증 항목 (모두 읽기 전용 SQL)

1. `DataSource`가 `HikariDataSource`이고 PostgreSQL 18, `SELECT 1` 성공
2. 접속 계정 `odyssey_dev_app`, DB `odyssey_dev`, `current_schema() = odyssey`, 스키마/DB CREATE·TEMP 권한 없음, Owner 멤버십 없음
3. JPA `EntityManagerFactory`의 DataSource가 **같은 인스턴스**(`isSameAs`) + 네이티브 `SELECT 1`
4. MyBatis `SqlSessionFactory`의 DataSource가 **같은 인스턴스** + `SELECT 1`
5. `DataSourceHealthIndicator` 상태 `UP`

---

## 6. Frontend 구성

### 6.1 Vite 개발 서버 (`vite.config.js`)

```js
server: {
  host: '127.0.0.1',   // 로컬 인터페이스에만 바인딩
  port: 5173,
  strictPort: true,    // 포트 사용 중이면 다른 포트로 넘어가지 않고 실패
  proxy: {
    '/api': { target: 'http://127.0.0.1:8080' },
  },
},
```

- 모든 API 요청은 상대 경로(`/api/v1/health`)로 보낸다.
- 브라우저 입장에서 같은 Origin이므로 **CORS 설정이 필요 없다.** 운영에서는 Nginx Reverse Proxy가 같은 역할을 하도록 설계한다.

### 6.2 화면

- Mobile First: `xs~sm` 은 상단 Header + 하단 `BottomNavigation`, `md` 이상은 Header 안 메뉴.
- 메뉴: 홈 · 지출 · 일정 · 학습 · 더보기 — **홈만 활성**, 나머지는 비활성(흐림) 표시. 가상 데이터 없음.
- 홈: 브랜드(SEULGAE ODYSSEY / Until I find my harbor.) + 백엔드 연결 상태 카드(확인 중 / 연결됨 / 연결 실패, 다시 확인 버튼).
- `useEffect` 안의 fetch는 `AbortController`로 정리한다(언마운트, StrictMode 이중 실행 대응).

### 6.3 npm 스크립트

| 명령 | 동작 |
|---|---|
| `npm run dev` | Vite 개발 서버 |
| `npm run build` | 프로덕션 빌드 (`dist/`) |
| `npm run lint` | ESLint |
| `npm run preview` | 빌드 결과 미리보기 |

> `npm start` 는 없다. (Create React App 관례이며 Vite 템플릿은 `dev` 를 사용)

---

## 7. PostgreSQL 연동

### 7.1 기존 환경 (읽기 전용 확인)

- PostgreSQL 18.7 컨테이너, 포트는 홈서버의 `127.0.0.1:5432` 에만 publish → 인터넷 비공개.
- `pg_hba.conf`: TCP 접속 전부 `scram-sha-256` → SSH Tunnel 경유 접속도 비밀번호 인증으로 허용되므로 **변경 불필요**.
- 기존 프로젝트(Seulgae Tech Lab의 다른 서비스)는 `*_owner / *_migrator / *_app` 명명 규칙과 권한 분리를 사용 중 → 같은 정책을 따랐다.

### 7.2 Role / DB 설계

| Role | LOGIN | CONNECTION LIMIT | 역할 |
|---|---|---|---|
| `odyssey_dev_owner` | X | – | DB와 `odyssey` 스키마 소유자. 모든 스키마 객체의 소유자 |
| `odyssey_dev_migrator` | O | 2 | 마이그레이션 전용. `SET ROLE odyssey_dev_owner` 로만 DDL 가능 |
| `odyssey_dev_app` | O | 8 | 애플리케이션 전용. DML + 시퀀스 사용만 |

- 모든 신규 Role: `NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS`.
- Database: `odyssey_dev` (운영 `odyssey_prod` 는 이번에 만들지 않음).
- Schema: 전용 스키마 `odyssey` (public 미사용).
- 비밀번호는 사용자가 `\password` 로 직접 설정 → 서버에 SCRAM-SHA-256 검증값만 저장.
- Spring Boot DataSource는 **`odyssey_dev_app`** 만 사용한다.

### 7.3 실행한 SQL

```sql
-- [1] postgres DB (superuser로 실행)
CREATE ROLE odyssey_dev_owner
  NOLOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;
CREATE ROLE odyssey_dev_migrator
  LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS
  CONNECTION LIMIT 2;
CREATE ROLE odyssey_dev_app
  LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS
  CONNECTION LIMIT 8;

-- Migrator → Owner: 권한 상속 없이 SET ROLE만 허용 (PostgreSQL 16+)
GRANT odyssey_dev_owner TO odyssey_dev_migrator
  WITH ADMIN FALSE, INHERIT FALSE, SET TRUE;

CREATE DATABASE odyssey_dev OWNER odyssey_dev_owner;
REVOKE ALL ON DATABASE odyssey_dev FROM PUBLIC;
GRANT CONNECT ON DATABASE odyssey_dev TO odyssey_dev_migrator, odyssey_dev_app;

ALTER ROLE odyssey_dev_migrator IN DATABASE odyssey_dev SET search_path = odyssey;
ALTER ROLE odyssey_dev_app      IN DATABASE odyssey_dev SET search_path = odyssey;

-- [2] odyssey_dev DB
BEGIN;
CREATE SCHEMA odyssey AUTHORIZATION odyssey_dev_owner;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA odyssey TO odyssey_dev_app;
ALTER DEFAULT PRIVILEGES FOR ROLE odyssey_dev_owner IN SCHEMA odyssey
  GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO odyssey_dev_app;
ALTER DEFAULT PRIVILEGES FOR ROLE odyssey_dev_owner IN SCHEMA odyssey
  GRANT USAGE, SELECT ON SEQUENCES TO odyssey_dev_app;
COMMIT;

-- 비밀번호 (사용자가 직접, 대화형)
-- \password odyssey_dev_app
-- \password odyssey_dev_migrator
```

### 7.4 권한 검증 결과 (실행 후 읽기 전용 쿼리)

| 항목 | 결과 |
|---|---|
| 신규 Role 위험 권한 | 전부 false |
| 멤버십 | `owner ← migrator` 1건, `admin=f, inherit=f, set=t` / app 멤버십 없음 |
| `odyssey_dev` ACL | `owner=CTc`, `migrator=c`, `app=c` (PUBLIC 없음) |
| `search_path` | migrator, app 모두 `odyssey` |
| `odyssey` 스키마 | app: USAGE O / CREATE X · migrator: SET ROLE 전 USAGE X |
| `public` 스키마 | app, migrator 모두 USAGE/CREATE X |
| Default Privileges | 테이블 `app=arwd`, 시퀀스 `app=rU` |
| 비밀번호 | app, migrator 모두 `SCRAM-SHA-256` |

### 7.5 로컬 접속 (SSH Local Port Forwarding)

```powershell
ssh -N -L 127.0.0.1:25432:127.0.0.1:5432 <홈서버 SSH 별칭>
```

```
DB_URL=jdbc:postgresql://127.0.0.1:25432/odyssey_dev
DB_USERNAME=odyssey_dev_app
DB_PASSWORD=(직접 입력)
```

---

## 8. 검증 결과 요약

| 항목 | 결과 | 근거 |
|---|---|---|
| Backend Build | 성공 | `gradlew.bat clean test bootJar` BUILD SUCCESSFUL |
| Backend Test | 성공 | `test` 1건, `dbTest` 5건 모두 통과 |
| Backend Run | 성공 | `local` 프로파일 기동, 프로파일/환경변수 누락 시 기동 실패 확인 |
| Frontend Lint | 성공 | `npm run lint` 0 error |
| Frontend Build | 성공 | `npm run build`, `npm audit` 0 vulnerabilities |
| Frontend Run | 성공 | 모바일(375px)·데스크톱 화면 확인, 콘솔 오류 없음 |
| REST API Connection | 성공 | `5173/api/v1/health` → Proxy → `8080` 200, 백엔드 중지 시 502 + "연결 실패" 표시 |
| PostgreSQL Connection | 성공 | Hikari `Start completed`, `Database version: 18.7` |
| JPA Initialization | 성공 | `Initialized JPA EntityManagerFactory`, 같은 DataSource |
| MyBatis Initialization | 성공 | `SqlSessionFactory` 같은 DataSource |
| Actuator Health (실DB) | 성공 | `/actuator/health` → `UP` |

---

## 9. 트러블슈팅 기록

| # | 증상 | 원인 | 해결 |
|---|---|---|---|
| 1 | Initializr가 400 `Dependency 'mybatis' is not compatible with Spring Boot 4.1.3` | Initializr 메타데이터가 MyBatis를 Boot 4.0.x로 제한 (MyBatis 공식 문서는 4.1 지원 명시) | MyBatis 제외 후 생성, `mybatis-spring-boot-starter:4.1.0` 직접 추가 |
| 2 | `java: command not found` | JDK가 IntelliJ `.jdks` 에만 설치, PATH/JAVA_HOME 없음 | 실행 시 `JAVA_HOME` 지정. Gradle Toolchain이 JDK 17을 자동 탐지 |
| 3 | create-vite 템플릿에 ESLint 대신 oxlint | 최신 create-vite 기본값 변경 | oxlint 제거, ESLint flat config 구성 |
| 4 | ESLint `react-hooks/set-state-in-effect` 오류 | `useEffect` 본문에서 setState 하는 함수를 직접 호출 | 상태 변경 없이 결과만 반환하는 `fetchStatus()` 분리, `.then()` 콜백에서 setState |
| 5 | SSH `Permission denied (publickey)` (서버는 키를 accept) | 키에 passphrase가 있고, 키는 **Windows ssh-agent** 에 로드됨. Git Bash의 ssh는 Windows agent를 사용하지 못함 | Windows OpenSSH(`C:\Windows\System32\OpenSSH\ssh.exe`) 사용 |
| 6 | 원격 셸 스크립트에서 `﻿#!/bin/bash: No such file`, `$'\r'` 오류 | PowerShell 파이프가 UTF-8 BOM과 CRLF를 붙여 전송 | `tr -d '\r'` 후 Windows ssh.exe 로 전달 |
| 7 | `npm start` → `Missing script: "start"` | Vite는 `dev` 스크립트 사용 | `npm run dev` |
| 8 | `npm run dev` 실패 (5173 사용 중) | 검증용으로 띄운 Vite의 node 자식 프로세스가 래퍼 셸 종료 후에도 잔존 + `strictPort: true` | 잔존 프로세스 종료. 백그라운드 서버 종료 후 포트 해제까지 확인 |
| 9 | IntelliJ `Could not checkout navigator: already used by worktree` | 같은 브랜치는 두 작업 디렉터리(worktree)에서 동시에 checkout 불가 | worktree에서 커밋 후 `git switch --detach` 로 브랜치 해제 |
| 10 | 빈 비밀번호 접속 시 SQLState `08004` | 서버가 SCRAM 인증 요구, 드라이버가 빈 비밀번호로 인증 진행 거부 | 정상 동작(비밀번호 미설정 상태에서 로그인 불가 확인) |

---

## 10. 기술 학습 포인트

### Spring Boot Auto Configuration
`@SpringBootApplication` → `@EnableAutoConfiguration` 이 각 모듈의 `META-INF/spring/...AutoConfiguration.imports` 에 등록된 설정 클래스를 읽는다. 각 설정은 `@ConditionalOnClass`, `@ConditionalOnMissingBean`, `@ConditionalOnProperty` 조건을 통과할 때만 Bean을 등록한다. 사용자가 같은 타입의 Bean을 정의하면 자동 설정은 물러난다(back-off). Boot 4부터 자동 설정이 기술별 모듈(`spring-boot-jdbc`, `spring-boot-hibernate` …)로 분리되었다.

### Gradle Wrapper와 BOM
Wrapper(`gradlew` + `gradle-wrapper.jar` + `properties`)는 지정된 Gradle 버전을 내려받아 실행하므로 누구나 같은 버전으로 빌드한다. 그래서 wrapper jar도 커밋 대상이다. BOM(Bill of Materials)은 함께 검증된 라이브러리 버전 목록이며, `io.spring.dependency-management` 플러그인이 버전 없는 의존성에 BOM 버전을 채운다.

### DataSource · JDBC Driver · HikariCP
- `DataSource`: Connection을 얻는 표준 인터페이스.
- JDBC Driver: `jdbc:postgresql:` URL을 해석해 PostgreSQL 프로토콜로 통신.
- HikariCP: Connection Pool. TCP 연결 + 인증 비용을 요청마다 반복하지 않도록 Connection을 재사용한다. `maximum-pool-size` 와 DB 쪽 `CONNECTION LIMIT` 을 함께 설계해야 한다.

### JPA와 MyBatis가 하나의 DataSource를 공유하는 원리
- JPA: `DataSource` → `LocalContainerEntityManagerFactoryBean`(Hibernate) → `JpaTransactionManager`
- MyBatis: `DataSource` → `SqlSessionFactory` → `SqlSessionTemplate` → `@Mapper` 스캔
- 두 쪽 모두 같은 `DataSource` Bean을 주입받는다. `JpaTransactionManager` 는 JDBC Connection도 트랜잭션에 바인딩하므로 하나의 `@Transactional` 안에서 JPA와 MyBatis가 같은 Connection을 사용한다.

### Spring Profile
`application-{profile}.yml` 이 공통 설정 위에 덮어써진다. 기본 활성 프로파일을 비워 두면 명시하지 않은 실행은 실패하므로, 실수로 운영 설정이 적용되는 경로가 막힌다.

### Vite Proxy와 HTTP 요청 흐름
브라우저 → `127.0.0.1:5173/api/v1/health` → Vite 개발 서버가 서버 측에서 `127.0.0.1:8080` 으로 전달 → Tomcat → `DispatcherServlet` → `HealthController` → Jackson 직렬화 → 응답. 브라우저는 같은 Origin과만 통신하므로 CORS가 개입하지 않는다.

### SSH Local Port Forwarding
`-L 127.0.0.1:25432:127.0.0.1:5432` 는 로컬 25432로 들어온 TCP를 SSH 암호화 채널로 서버에 보내고, 서버가 자신의 `127.0.0.1:5432` 로 연결한다. DB 포트를 외부에 열지 않고 접근하는 방법이다.

### PostgreSQL 권한 분리
- **`INHERIT FALSE, SET TRUE` (PG16+)**: 멤버십의 "권한 상속"과 "SET ROLE 가능"을 분리. Migrator는 평소 무권한이고 명시적 `SET ROLE` 때만 Owner가 된다 → 생성 객체의 소유자가 항상 Owner로 고정된다.
- **Default Privileges**: `GRANT ... ON ALL TABLES` 는 현재 객체에만 적용된다. `ALTER DEFAULT PRIVILEGES FOR ROLE owner` 는 **앞으로 Owner가 만들** 객체에 적용되는 규칙이다. 규칙은 "생성한 Role" 기준이므로 Owner로 생성해야 적용된다.
- **PUBLIC**: 모든 Role이 암묵적으로 속하는 그룹. 새 DB는 기본으로 PUBLIC에 CONNECT/TEMP를 준다 → `REVOKE ALL ON DATABASE ... FROM PUBLIC` 으로 차단.
- **SCRAM-SHA-256**: 서버는 비밀번호 원문이 아닌 salt 기반 검증값만 저장한다.

### Git Worktree
하나의 `.git` 저장소에 작업 디렉터리를 여러 개 둔다. 같은 브랜치는 동시에 한 곳에서만 checkout 가능하다(HEAD/index 충돌 방지).

### git commit --amend
기존 커밋을 수정하는 것이 아니라 같은 부모 위에 새 커밋을 만들고 브랜치를 옮긴다. push 전에는 안전하지만, push 후 amend하면 force push가 필요해진다.

---

## 11. 공개 전 확인 사항

이 문서에는 비밀번호, 개인키, API Key, 서버 IP를 포함하지 않았다. 블로그 등 외부 공개 시 아래 항목은 노출 범위를 한 번 더 판단한다.

- DB / Role 이름 (`odyssey_dev`, `odyssey_dev_*`) — 공격 표면 정보가 될 수 있음
- 로컬 포트 매핑 (`25432 → 5432`)
- 홈서버 OS / PostgreSQL 정확한 버전
- 기존 프로젝트의 Role 명명 규칙 언급

---

## 12. 남은 사항

### 사용자 판단 필요
- 신규 LOGIN Role이 기존 DB 일부(`postgres` 등 PUBLIC 기본 권한이 남은 DB)에 CONNECT/TEMP 가능. 읽을 수 있는 데이터는 없음. 기존 DB 권한 변경은 기존 서비스 영향 검토 후 결정.
- `.idea` 디렉터리의 Git 관리 범위.

### 다음 단계 검토
- Flyway 도입: migrator 계정 + `spring.flyway.init-sqls: SET ROLE odyssey_dev_owner`, `schemas: odyssey`
- 회원/인증: Spring Security 7, JWT Access/Refresh Token
- 운영 DB(`odyssey_prod`) 및 운영 프로파일 구성
- Spring Boot 4.2 업그레이드: MyBatis Starter의 Boot 4.2 지원 이후
