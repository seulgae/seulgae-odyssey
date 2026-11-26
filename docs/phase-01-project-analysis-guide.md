# Seulgae Odyssey — Phase 01 프로젝트 분석 및 학습 가이드

> 기준: `navigator` 브랜치 `a30e1fc` (2026-11-26)
> 목적: AI(Navigator)가 구축한 Phase 01 결과물을 사용자가 직접 분석·복습하고, 다른 AI가 이 문서만으로 기술별 학습 자료와 면접 대비 자료를 만들 수 있도록 하는 소스코드 기반 분석 자료.
> 비밀번호, API Key, SSH 개인키, 서버 IP는 포함하지 않는다.

### 표기 규칙

| 표기 | 의미 |
|---|---|
| **[구현]** | 코드/설정이 존재함 |
| **[검증]** | 실제 실행해서 결과를 확인함 (근거 명시) |
| **[미검증]** | 코드는 있으나 실행으로 확인하지 않음 |
| **[예정]** | 아직 구현하지 않음 (향후 학습 대상) |
| **[일반]** | 프레임워크의 일반 동작 설명 (이 프로젝트 로그로 직접 확인한 것은 아님) |

---

## 목차

1. [프로젝트 개요](#01-프로젝트-개요)
2. [실제 기술 스택 및 버전](#02-실제-기술-스택-및-버전)
3. [전체 프로젝트 디렉터리 구조](#03-전체-프로젝트-디렉터리-구조)
4. [Git 및 AI 개발 환경](#04-git-및-ai-개발-환경)
5. [Backend 프로젝트 분석](#05-backend-프로젝트-분석)
6. [Gradle 빌드 및 의존성 분석](#06-gradle-빌드-및-의존성-분석)
7. [Spring Boot 애플리케이션 초기화 분석](#07-spring-boot-애플리케이션-초기화-분석)
8. [PostgreSQL 및 홈서버 구성 분석](#08-postgresql-및-홈서버-구성-분석)
9. [JDBC 및 HikariCP 분석](#09-jdbc-및-hikaricp-분석)
10. [JPA 및 MyBatis 혼용 구조 분석](#10-jpa-및-mybatis-혼용-구조-분석)
11. [Frontend 프로젝트 분석](#11-frontend-프로젝트-분석)
12. [전체 HTTP 요청 흐름 분석](#12-전체-http-요청-흐름-분석)
13. [데이터베이스 연결 흐름 분석](#13-데이터베이스-연결-흐름-분석)
14. [테스트 코드 및 검증 결과 분석](#14-테스트-코드-및-검증-결과-분석)
15. [로컬 개발 환경 직접 실행 가이드](#15-로컬-개발-환경-직접-실행-가이드)
16. [소스코드 권장 분석 순서](#16-소스코드-권장-분석-순서)
17. [기술 학습 및 복습 대상 추출](#17-기술-학습-및-복습-대상-추출)
18. [기술 면접 질문 도출](#18-기술-면접-질문-도출)
19. [현재 제약사항 및 미검증 사항](#19-현재-제약사항-및-미검증-사항)

---

## 01. 프로젝트 개요

### 프로젝트

- 이름: **Seulgae Odyssey (슬개 오디세이)** — Seulgae Tech Lab, 슬로건 *Until I find my harbor.*
- 성격: 포트폴리오가 아닌 개인 실사용 + Java 백엔드 역량 강화용 장기 사이드 프로젝트.
- 장기 후보 기능: 회원/인증, Google Sheets 지출 관리, AI 채용공고 분석, 일정/체크리스트, 기술 문제은행, AI 면접 연습, 대시보드, 알림, 모바일 확장. **모두 [예정].**

### 현재 단계: Phase 01 — Project Bootstrap (완료)

Phase 01에서 실제로 한 일:

| 작업 | 상태 |
|---|---|
| Monorepo 구조(`backend/`, `frontend/`) 생성, 루트 Git 표준 파일(`.gitignore`, `.gitattributes`, `.editorconfig`) | [구현] |
| Spring Boot 4.1.3 / Java 17 / Gradle 9.9.2 백엔드 초기화 (Spring Initializr 생성 후 MyBatis 수동 추가) | [구현][검증] |
| 상태 확인 API `GET /api/v1/health`, Actuator `health` 단일 노출 | [구현][검증] |
| Vite 8 + React 19(JavaScript) + MUI 9 + React Router 7 프론트엔드, 홈 화면 + 백엔드 연결 상태 카드 | [구현][검증] |
| Vite Proxy(`/api` → `127.0.0.1:8080`) | [구현][검증] |
| 홈서버 PostgreSQL 18.7에 개발 DB `odyssey_dev`, 스키마 `odyssey`, Role 3개(owner/migrator/app) 생성 | [구현][검증] |
| SSH Local Port Forwarding으로 로컬 → 홈서버 DB 연결 | [검증] |
| DB 통합 테스트(`dbTest`)로 Hikari·JPA·MyBatis·권한 검증 | [검증] |

### 아직 구현하지 않은 것 [예정]

업무 도메인(Entity/Repository/Service/Mapper), 업무 테이블, Flyway, Spring Security/JWT, 공통 응답·예외 처리, 운영 프로파일/운영 DB, Docker 이미지, Nginx, CI/CD, PWA/Service Worker/Web Push, 프론트엔드 테스트, 홈 외 화면.

### 전체 시스템 구성 (현재)

```
[개발 PC: Windows 11]
  브라우저 ──▶ Vite dev server (127.0.0.1:5173)
                    │ /api/* proxy
                    ▼
               Spring Boot (127.0.0.1:8080, profile=local)
                    │ JDBC (HikariCP, odyssey_dev_app)
                    ▼
               127.0.0.1:25432  ── SSH Local Port Forwarding ──┐
                                                               ▼
[Ubuntu 24.04 홈서버]                              127.0.0.1:5432 (host loopback)
                                                               ▼
                                         Docker: postgres:18 컨테이너 (PostgreSQL 18.7)
                                                               ▼
                                         DB odyssey_dev / schema odyssey
```

---

## 02. 실제 기술 스택 및 버전

확인 근거:
- Backend: `backend/build.gradle`, `./gradlew.bat dependencies --configuration runtimeClasspath / testRuntimeClasspath` 출력
- Frontend: `frontend/package.json`(선언 범위), `npm ls --depth=0`(실제 설치 버전), `frontend/package-lock.json`
- 런타임: `java -version`, `node --version`, `npm --version`, 테스트 실행 로그

### 2.1 Backend

| 기술 | 실제 버전 | 직접/전이 | 근거 |
|---|---|---|---|
| JDK | Amazon Corretto **17.0.21** | 환경 | `%USERPROFILE%\.jdks\corretto-17.0.21`, 로그 `using Java 17.0.21` |
| Java 언어 수준 | **17** | 설정 | `build.gradle` `java.toolchain.languageVersion = JavaLanguageVersion.of(17)` |
| Gradle | **9.9.2** | Wrapper | `gradle-wrapper.properties` `distributionUrl=...gradle-9.9.2-bin.zip` |
| Spring Boot | **4.1.3** | 직접(plugin) | `id 'org.springframework.boot' version '4.1.3'` |
| io.spring.dependency-management | 1.1.7 | 직접(plugin) | `build.gradle` |
| Spring Boot Starter WebMVC | 4.1.3 | **직접** | `spring-boot-starter-webmvc` (버전 미기재 → BOM) |
| Spring Boot Starter Data JPA | 4.1.3 | **직접** | `spring-boot-starter-data-jpa` |
| Spring Boot Starter Validation | 4.1.3 | **직접** | `spring-boot-starter-validation` |
| Spring Boot Starter Actuator | 4.1.3 | **직접** | `spring-boot-starter-actuator` |
| MyBatis Spring Boot Starter | **4.1.0** | **직접(버전 명시)** | `org.mybatis.spring.boot:mybatis-spring-boot-starter:4.1.0` |
| PostgreSQL JDBC Driver | **42.7.14** | **직접**(runtimeOnly, 버전은 BOM) | `org.postgresql:postgresql -> 42.7.14` |
| Spring Framework (core/webmvc/orm/jdbc/tx) | **7.0.11** | 전이 | dependency tree |
| Spring Data JPA | 4.1.3 | 전이 (starter-data-jpa) | dependency tree |
| Hibernate ORM | **7.4.15.Final** | 전이 | tree + 로그 `Hibernate ORM core version 7.4.15.Final` |
| Jakarta Persistence API | 3.2.0 | 전이 | tree |
| HikariCP | **7.0.2** | 전이 (starter-data-jpa → jdbc) | tree |
| MyBatis | 3.5.19 | 전이 (mybatis starter) | tree |
| mybatis-spring | 4.1.0 | 전이 | tree |
| Hibernate Validator | 9.1.6.Final | 전이 (starter-validation) | tree |
| Embedded Tomcat | 11.0.27 | 전이 (starter-webmvc) | tree |
| Jackson | **3.1.8** (`tools.jackson.core:jackson-databind`) | 전이 | tree. 어노테이션은 `com.fasterxml.jackson.core:jackson-annotations:2.21` |
| Micrometer | 1.17.3 | 전이 (actuator) | tree (1.16.0 요청 → 1.17.3으로 충돌 해결) |
| Logback | 1.5.38 | 전이 | tree |
| SnakeYAML | 2.6 | 전이 | tree (`application.yml` 파싱) |
| Spring Boot Starter WebMVC Test | 4.1.3 | **직접(test)** | `testImplementation` |
| JUnit Jupiter | **6.0.3** | 전이(test) | `junit-bom:6.0.3`, `junit-jupiter:6.0.3` (5.13.4 요청 → 6.0.3으로 해결) |
| JUnit Platform Launcher | 6.0.3 | **직접(testRuntimeOnly)** | `junit-platform-launcher -> 6.0.3` |
| AssertJ | 3.27.7 | 전이(test) | tree |
| Mockito | 5.23.0 | 전이(test) | tree — **현재 테스트 코드에서 사용하지 않음** |
| Spring Test / Spring Boot Test | 7.0.11 / 4.1.3 | 전이(test) | tree |

### 2.2 Frontend

| 기술 | package.json 선언 | 설치 버전 (`npm ls`) | 구분 |
|---|---|---|---|
| Node.js | – | **26.13.0** (LTS "Lithium") | 환경 |
| npm | – | **11.20.0** | 환경 |
| React / React DOM | `^19.3.1` | **19.3.1** | dependencies |
| React Router (`react-router-dom`) | `^7.18.7` | **7.18.7** (내부 `react-router` 7.18.7) | dependencies |
| MUI (`@mui/material`, `@mui/icons-material`) | `^9.6.0` | **9.6.0** (`@mui/system` 9.6.0 전이) | dependencies |
| Emotion (`@emotion/react`, `@emotion/styled`) | `^11.14.0`, `^11.14.1` | 11.14.0 / 11.14.1 | dependencies (MUI 스타일 엔진) |
| Vite | `^8.3.6` | **8.3.8** | devDependencies |
| @vitejs/plugin-react | `^6.1.2` | **6.3.0** | devDependencies |
| ESLint | `^10.15.0` | **10.15.0** | devDependencies |
| @eslint/js / eslint-plugin-react-hooks / eslint-plugin-react-refresh / globals | `^10.0.1` / `^7.1.1` / `^0.5.8` / `^17.14.0` | 동일 | devDependencies |

- `^` 범위 선언과 실제 설치 버전이 다를 수 있다(`plugin-react` 6.1.2 선언 → 6.3.0 설치). 실제 버전은 `package-lock.json`이 고정한다.
- `npm audit`: 설치 시점 0 vulnerabilities.

### 2.3 Database / Infra

| 기술 | 버전 | 근거 |
|---|---|---|
| PostgreSQL | **18.7** (Debian 빌드) | 서버 `select version()`, 테스트 로그 `Database version: 18.7` |
| Docker 이미지 | `postgres:18` | 서버 `docker ps` |
| 홈서버 OS | Ubuntu 24.04.5 LTS | `lsb_release` |

---

## 03. 전체 프로젝트 디렉터리 구조

Git 추적 파일 기준(`git ls-files`). 생성물(`node_modules/`, `build/`, `.gradle/`, `dist/`)은 생략.

```
seulgae-odyssey/
├── .editorconfig                      [Git O] 에디터 공통 규칙
├── .gitattributes                     [Git O] 줄바꿈/바이너리 규칙
├── .gitignore                         [Git O] 제외 규칙
├── .idea/                             [Git O 일부] IntelliJ 공유 설정 5개 파일
├── README.md                          [Git O] 프로젝트 소개 (사용자 작성)
├── docs/
│   ├── phase-01-project-bootstrap.md        [Git O] Phase 01 작업 기록
│   └── phase-01-project-analysis-guide.md   [Git X → 이 문서, 미커밋]
├── backend/
│   ├── .env.example                   [Git O] 환경변수 예시 (값 없음)
│   ├── build.gradle                   [Git O]
│   ├── settings.gradle                [Git O]
│   ├── gradlew / gradlew.bat          [Git O] Wrapper 실행 스크립트
│   ├── gradle/wrapper/gradle-wrapper.jar, gradle-wrapper.properties  [Git O]
│   └── src/
│       ├── main/java/com/seulgae/odyssey/
│       │   ├── OdysseyApplication.java
│       │   └── global/health/HealthController.java
│       ├── main/resources/application.yml, application-local.yml
│       └── test/java/com/seulgae/odyssey/
│           ├── DatabaseConnectionTest.java
│           └── global/health/HealthControllerTest.java
└── frontend/
    ├── package.json, package-lock.json, vite.config.js, eslint.config.js, index.html
    └── src/
        ├── main.jsx
        ├── app/App.jsx, app/theme.js
        ├── components/AppLayout.jsx, components/navItems.js
        ├── pages/HomePage.jsx
        ├── features/health/BackendStatusCard.jsx
        ├── api/client.js, api/health.js
        └── styles/global.css
```

| 경로 | 역할 / 생성 목적 | 관계 | 직접 확인해야 하는 이유 |
|---|---|---|---|
| `.gitignore` | IDE 개인설정, 빌드 산출물, `node_modules`, `.env*`, 키/인증서, 로그, `.claude/worktrees/` 제외. `!backend/gradle/wrapper/gradle-wrapper.jar`, `!.env.example` 예외 허용 | `*.jar` 류 규칙과 Wrapper jar 예외의 우선순위 | 비밀정보 유출 방지의 1차 방어선 |
| `.gitattributes` | `* text=auto eol=lf`, `*.bat`/`*.cmd` CRLF, `gradlew`/`*.sh` LF, `*.jar` 등 binary | `.editorconfig`와 줄바꿈 정책 일치 | Windows 개발 → Ubuntu 실행 시 `gradlew` CRLF 문제 예방 |
| `.editorconfig` | UTF-8, LF, 기본 2칸, `*.java`·`*.gradle`·`*.xml` 4칸, 배치파일 CRLF | IntelliJ가 자동 적용 | README에 파일 끝 줄바꿈이 추가된 원인 후보 |
| `.idea/` | IntelliJ 프로젝트 설정(`misc.xml`: JDK 17 corretto-17, 루트 `seulgae-odyssey.iml`) | Gradle 연결 정보(`gradle.xml`)는 커밋되어 있지 않음 | 루트 `.iml`은 빌드 도구 없는 일반 Java 모듈. Git 관리 범위 미결정 |
| `backend/` | Spring Boot Gradle 단일 프로젝트 (`rootProject.name = 'odyssey'`) | `settings.gradle`이 프로젝트 루트를 정의 | Gradle 명령은 `backend/` 안에서 실행해야 함 |
| `frontend/` | Vite React 프로젝트 | `vite.config.js` proxy가 backend 8080과 연결 | npm 명령은 `frontend/` 안에서 실행해야 함 (루트에 `package.json` 없음) |
| `frontend/public/` | 정적 파일 위치. 현재 비어 있어 Git에 없음 | – | favicon 미설정 |
| `docs/` | 문서. 이 디렉터리만 Markdown 산출물 위치 | – | – |

---

## 04. Git 및 AI 개발 환경

### 4.1 브랜치와 커밋 (확인 시점)

```
* navigator  a30e1fc  [origin/navigator]  docs: Phase 01 초기 환경 구축 과정 정리
             54b7094                      build: 백엔드·프론트엔드 초기 개발 환경 구성
  develop    80f2fd8  [origin/develop]    [길태형]슬개 오디세이 프로젝트 Repository 생성
  main       80f2fd8  [origin/main]       (동일)
```

| 브랜치 | 역할 (운영 정책) | 현재 내용 |
|---|---|---|
| `main` | 검증된 실사용·배포 코드 | 최초 커밋만 (README + `.idea`) |
| `develop` | 사용자 직접 개발·학습 | 최초 커밋만 |
| `navigator` | AI 에이전트 전용 | Phase 01 커밋 2개, `origin/navigator`에 push 완료 |

- 브랜치 간 반영은 **자동이 아니다.** `develop` 반영은 사용자가 merge/PR/cherry-pick 중 선택한다. 현재 `develop`은 `navigator`의 조상이므로 merge 시 fast-forward가 된다.
- 커밋 메시지 규칙: `type(scope): subject` (feat, fix, build, chore, ci, docs, style, refactor, test, perf). `54b7094`부터 적용, 최초 커밋은 이전 형식.

### 4.2 Git Worktree 구성

```
C:/IdeaProjects/seulgae-odyssey                                   [develop]   ← 사용자 개인 작업 디렉터리
C:/IdeaProjects/seulgae-odyssey/.claude/worktrees/seulgae-odyssey-navigator-eea671  [navigator] ← Claude 작업 디렉터리
```

- Worktree: 하나의 `.git` 저장소에 작업 디렉터리를 여러 개 연결하는 기능. 커밋·브랜치·stash는 공유, 작업 파일과 HEAD/index는 디렉터리별.
- **같은 브랜치는 한 Worktree에서만 checkout 가능.** Phase 01 중 IntelliJ에서 `Could not checkout navigator: 'navigator' is already used by worktree` 오류가 발생했고, Claude 쪽을 `git switch --detach`로 풀어 해결했다.
- Claude 작업 디렉터리(`.claude/worktrees/`)는 루트 `.gitignore`로 제외된다. 단, `develop`에는 `.gitignore`가 없어서 `develop` checkout 상태에서는 `.claude/`가 untracked로 보인다.
- 브랜치 전환 시 Git은 **추적 파일만** 교체한다. `navigator` → `develop` 전환 후 `backend/.gradle`, `backend/build`, `frontend/node_modules`가 남아 "디렉터리가 생긴 것처럼" 보였던 것이 이 때문이다.

### 4.3 Gradle Wrapper 실행 권한과 줄바꿈

```
100755 backend/gradlew       i/lf  w/lf    (eol=lf)
100644 backend/gradlew.bat   i/lf  w/crlf  (eol=crlf)
```

- Windows는 실행 비트를 기록하지 못하므로 `git update-index --chmod=+x backend/gradlew`로 Git 인덱스에 `100755`를 명시했다. Ubuntu에서 clone 후 `./gradlew`가 바로 실행되기 위함.
- `gradlew`는 LF여야 `#!/bin/sh`가 동작한다(`.gitattributes`가 보장).

### 4.4 주의사항

- AI는 `navigator`에서만 작업, `main`/`develop` 병합·force push·reset·rebase는 사용자 승인 필요.
- `git commit --amend`는 새 커밋을 만들어 브랜치를 옮긴다. push 전에만 안전. (`6cc51fe` → `54b7094`가 실제 사례)
- 사용자 디렉터리에 미커밋 변경이 있다: `README.md` 파일 끝 줄바꿈 1줄(내용 변화 없음).

---

## 05. Backend 프로젝트 분석

### 5.1 `backend/build.gradle`

```groovy
plugins {
    id 'java'
    id 'org.springframework.boot' version '4.1.3'
    id 'io.spring.dependency-management' version '1.1.7'
}

group = 'com.seulgae'
version = '0.0.1-SNAPSHOT'
description = 'Until I find my harbor.'

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories { mavenCentral() }

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-webmvc'
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    implementation 'org.springframework.boot:spring-boot-starter-validation'
    implementation 'org.springframework.boot:spring-boot-starter-actuator'
    // Spring Boot BOM 관리 대상이 아니므로 버전을 직접 지정한다. (4.1.x = Spring Boot 4.1 대응)
    implementation 'org.mybatis.spring.boot:mybatis-spring-boot-starter:4.1.0'
    runtimeOnly 'org.postgresql:postgresql'

    testImplementation 'org.springframework.boot:spring-boot-starter-webmvc-test'
    testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}

tasks.named('test') {
    useJUnitPlatform { excludeTags 'db' }
}

tasks.register('dbTest', Test) {
    description = 'Runs tests tagged "db" against the real PostgreSQL (local profile).'
    group = 'verification'
    testClassesDirs = sourceSets.test.output.classesDirs
    classpath = sourceSets.test.runtimeClasspath
    useJUnitPlatform { includeTags 'db' }
    shouldRunAfter tasks.named('test')
}
```

- 역할: 빌드 정의(플러그인, Java 버전, 의존성, 태스크).
- 필요한 이유: Toolchain으로 PC에 설치된 JDK와 무관하게 Java 17로 컴파일, BOM으로 버전 일관성 유지, DB 의존 테스트 분리.
- 연결 기술: Gradle Plugin, Toolchain, Spring Boot Gradle Plugin(`bootJar`, `bootRun`), dependency-management BOM, JUnit Platform 태그 필터.
- 직접 분석할 부분: `implementation` vs `runtimeOnly`의 컴파일 클래스패스 차이, `dbTest`에서 `testClassesDirs`/`classpath`를 직접 지정해야 하는 이유(Gradle 9에서 커스텀 `Test` 태스크는 기본값이 없음).
- 참고: `spring.version`, `group`, `version`은 `bootJar` 파일명(`odyssey-0.0.1-SNAPSHOT.jar`)에 반영된다.

### 5.2 `backend/settings.gradle`

```groovy
rootProject.name = 'odyssey'
```
- 프로젝트 이름 → jar 이름, IntelliJ 모듈명(`backend [odyssey]`)의 출처. Multi-module 아님.

### 5.3 `backend/gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`

```properties
distributionUrl=https\://services.gradle.org/distributions/gradle-9.9.2-bin.zip
validateDistributionUrl=true
distributionBase=GRADLE_USER_HOME
```
- 실행 흐름: `gradlew.bat` → `gradle-wrapper.jar`(`GradleWrapperMain`) → `~/.gradle/wrapper/dists/`에 9.9.2 없으면 다운로드 → 해당 Gradle로 빌드 실행.
- `gradle-wrapper.jar` SHA-256은 Gradle 공식 체크섬(`621008af…`)과 일치 확인 [검증].
- Gradle 자체를 실행하는 JVM은 `JAVA_HOME`의 JDK다. 이 PC는 PATH/JAVA_HOME에 JDK가 없어 실행 시 `JAVA_HOME`을 지정해야 했다 [검증].

### 5.4 `OdysseyApplication.java`

```java
package com.seulgae.odyssey;

@SpringBootApplication
public class OdysseyApplication {
    public static void main(String[] args) {
        SpringApplication.run(OdysseyApplication.class, args);
    }
}
```
- `@SpringBootApplication` = `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan`(이 클래스의 패키지 `com.seulgae.odyssey` 하위).
- `global.health.HealthController`가 스캔되는 이유: 하위 패키지이기 때문.
- 테스트에서도 `@SpringBootTest`가 이 클래스를 찾아 설정 루트로 사용한다(로그: `Found @SpringBootConfiguration com.seulgae.odyssey.OdysseyApplication`).
- Initializr 원본이라 들여쓰기가 탭이다(`.editorconfig` 4칸 스페이스와 불일치, 동작 영향 없음).

### 5.5 `application.yml` (공통)

```yaml
spring:
  application:
    name: odyssey
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: none
  sql:
    init:
      mode: never

mybatis:
  configuration:
    map-underscore-to-camel-case: true

management:
  endpoints:
    web:
      exposure:
        include: health
  endpoint:
    health:
      show-details: never
      show-components: never
```

| 프로퍼티 | 값 | 의미 / 필요한 이유 |
|---|---|---|
| `spring.application.name` | odyssey | 로그 `[odyssey]` 표기 |
| `spring.jpa.open-in-view` | false | 요청 끝까지 EntityManager(DB 커넥션)를 열어두는 OSIV 비활성화 → 커넥션 점유 최소화, 지연로딩을 서비스 계층에서 해결하도록 강제 |
| `spring.jpa.hibernate.ddl-auto` | none | Hibernate가 스키마를 생성/수정/삭제하지 않음. DDL은 향후 Flyway |
| `spring.sql.init.mode` | never | `schema.sql`/`data.sql` 자동 실행 차단 |
| `mybatis.configuration.map-underscore-to-camel-case` | true | `user_name` → `userName` 자동 매핑 (현재 Mapper 없음, 대비 설정) |
| `management.endpoints.web.exposure.include` | health | Actuator HTTP 노출을 health로 한정 (`/actuator/env` 404 [검증]) |
| `management.endpoint.health.show-details/components` | never | DB 종류, 상세 상태 비노출 |

- 기본 활성 프로파일(`spring.profiles.active`)이 **없다.** 의도된 설계.

### 5.6 `application-local.yml`

```yaml
server:
  address: 127.0.0.1
  port: 8080

spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    hikari:
      pool-name: odyssey-hikari
      # odyssey_dev_app CONNECTION LIMIT 8 = bootRun(4) + dbTest(4)
      maximum-pool-size: 4
```

- `${DB_URL}`: Spring `Environment`의 placeholder. OS 환경변수 `DB_URL`이 `PropertySource`로 들어와 치환된다.
- 기본값(`${DB_URL:...}`)을 두지 않아, 환경변수가 없으면 다른 DB로 연결될 수 없다.
- 실제 관찰 [검증]:
  - 프로파일 미지정 실행 → `Failed to configure a DataSource: 'url' attribute is not specified and no embedded datasource could be configured.`
  - `local` + 환경변수 없음 → `HikariDataSource` 생성 시 `'url' must start with "jdbc"` (치환되지 않은 문자열이 그대로 전달됨)
- `server.address: 127.0.0.1` → 같은 네트워크의 다른 기기에서 접근 불가 [검증: `netstat`에서 `127.0.0.1:8080` LISTENING].

### 5.7 `backend/.env.example`

```
DB_URL=jdbc:postgresql://127.0.0.1:25432/odyssey_dev
DB_USERNAME=odyssey_dev_app
DB_PASSWORD=
```
- **Spring Boot는 `.env` 파일을 자동으로 읽지 않는다.** 이 파일은 설정 예시 문서 역할. 실제 값은 OS 환경변수 또는 IntelliJ Run Configuration으로 넣는다.
- `.gitignore`의 `.env`, `.env.*` 제외 + `!.env.example` 예외로 이 파일만 커밋된다.

### 5.8 `global/health/HealthController.java`

```java
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
```
- **DB를 조회하지 않는다.** 고정 응답. 프론트↔백엔드 HTTP 통신만 확인하는 용도.
- `@RestController` = `@Controller` + `@ResponseBody` → 반환값을 HTTP 메시지 컨버터(Jackson 3)가 JSON으로 직렬화.
- 위치가 `domain`이 아닌 `global`인 이유: 업무 도메인이 아닌 공통 기능.

### 5.9 테스트 코드

→ [14장](#14-테스트-코드-및-검증-결과-분석)에서 상세 분석.

### 5.10 현재 없는 Backend 구성 [예정]

`domain` 패키지, Entity, Repository, Service, Mapper 인터페이스/XML, `@Transactional` 사용 코드, 예외 핸들러(`@RestControllerAdvice`), Security 설정, `application-prod.yml`, Flyway 마이그레이션 파일.

---

## 06. Gradle 빌드 및 의존성 분석

### 6.1 Toolchain

```groovy
java { toolchain { languageVersion = JavaLanguageVersion.of(17) } }
```
- Gradle을 실행하는 JVM(Launcher, `JAVA_HOME`)과 컴파일·테스트에 쓰는 JDK(Toolchain)는 **별개다.**
- Gradle은 로컬 JDK를 자동 탐지한다. IntelliJ가 설치한 `~/.jdks`도 탐지 대상이며 이번 빌드는 `corretto-17.0.21`을 사용했다 [검증: `Launcher JVM: 17.0.21`, 테스트 로그 `using Java 17.0.21`].

### 6.2 Plugin 구성

| 플러그인 | 제공하는 것 |
|---|---|
| `java` | `compileJava`, `test`, `jar`, source set, configuration(`implementation` 등) |
| `org.springframework.boot` 4.1.3 | `bootJar`, `bootRun`, `bootTestRun`, `resolveMainClassName`, Boot BOM 버전 정보 |
| `io.spring.dependency-management` 1.1.7 | Maven BOM을 Gradle에 적용 → 버전 없는 의존성에 버전 부여 |

### 6.3 BOM 적용 방식

- `spring-boot-starter-*`, `org.postgresql:postgresql`은 버전 없이 선언 → `spring-boot-dependencies` BOM이 버전을 채움 (`postgresql -> 42.7.14`처럼 `->`로 표기).
- `mybatis-spring-boot-starter`는 BOM에 없으므로 `4.1.0`을 직접 지정.
- 충돌 해결 실례: Micrometer `1.16.0 -> 1.17.3`, JUnit Jupiter API `5.13.4 -> 6.0.3` (BOM/최고버전 규칙으로 하나로 수렴).

### 6.4 Configuration 차이

| Configuration | 컴파일 클래스패스 | 런타임 클래스패스 | 이 프로젝트 사용 예 |
|---|---|---|---|
| `implementation` | O | O | starters, MyBatis starter |
| `runtimeOnly` | X | O | PostgreSQL JDBC Driver — 코드가 `org.postgresql.*`를 직접 참조하지 않고 `java.sql.DriverManager`/`DataSource` 인터페이스로만 사용 |
| `testImplementation` | test O | test O | `spring-boot-starter-webmvc-test` (JUnit 6, AssertJ, Mockito, Spring Test, MockMvc 포함) |
| `testRuntimeOnly` | X | test O | `junit-platform-launcher` (Gradle이 JUnit Platform을 띄우는 데 필요) |

### 6.5 Spring Boot 4 starter 변화 (이 프로젝트에서 실제로 쓴 이름)

- `spring-boot-starter-web` 대신 **`spring-boot-starter-webmvc`** (Initializr가 생성).
- 테스트도 기술별 test starter(`spring-boot-starter-webmvc-test`). `@WebMvcTest`의 패키지는 `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`.
- Auto Configuration도 기술별 모듈로 분리: 실제 로그/스택트레이스에서 확인된 클래스
  - `org.springframework.boot.jdbc.autoconfigure.DataSourceConfiguration$Hikari`
  - `org.springframework.boot.hibernate.autoconfigure.HibernateJpaConfiguration`
  - `org.springframework.boot.jdbc.health.DataSourceHealthIndicator`

### 6.6 실제 태스크

| 태스크 | 그룹 | 동작 |
|---|---|---|
| `clean` | build | `build/` 삭제 |
| `test` | verification | `@Tag("db")` 제외 테스트 (현재 `HealthControllerTest`) |
| `dbTest` | verification | `@Tag("db")` 테스트만 (현재 `DatabaseConnectionTest`), `test` 이후 실행 순서 |
| `check` | verification | `test`에 의존. **`dbTest`는 `check`에 포함되지 않음** → `build`가 DB에 의존하지 않음 |
| `bootJar` | build | 실행 가능한 fat jar: `build/libs/odyssey-0.0.1-SNAPSHOT.jar` (약 57MB) |
| `jar` | build | 의존성 미포함 plain jar `odyssey-0.0.1-SNAPSHOT-plain.jar` (`build` 시 생성) |
| `bootRun` | application | 소스에서 바로 실행 |

### 6.7 `bootJar` 생성 과정 [일반 + 결과 검증]

`compileJava` → `processResources`(yml 복사) → `classes` → `resolveMainClassName`(`@SpringBootApplication` + `main` 탐색 → `OdysseyApplication`) → `bootJar`: `BOOT-INF/classes`(우리 코드), `BOOT-INF/lib`(의존성 jar), `org/springframework/boot/loader`(JarLauncher) 구성, `MANIFEST.MF`의 `Main-Class: JarLauncher`, `Start-Class: com.seulgae.odyssey.OdysseyApplication`.
- 검증: `java -jar build/libs/odyssey-0.0.1-SNAPSHOT.jar --spring.profiles.active=local ...`로 기동 성공 [검증]. jar 내부 구조는 직접 열어보지 않았다 → `jar tf`로 확인 권장.

---

## 07. Spring Boot 애플리케이션 초기화 분석

### 7.1 실제 로그로 확인된 순서 (`dbTest` 실행 로그, 프로파일 `local`)

```
Starting DatabaseConnectionTest using Java 17.0.21 ...
The following 1 profile is active: "local"
Bootstrapping Spring Data JPA repositories in DEFAULT mode.
Finished Spring Data repository scanning in 9 ms. Found 0 JPA repository interfaces.
WARN  No MyBatis mapper was found in '[com.seulgae.odyssey]' package. Please check your configuration.
HHH008540: Processing PersistenceUnitInfo [name: default]
HHH000001: Hibernate ORM core version 7.4.15.Final
odyssey-hikari - Starting...
odyssey-hikari - Added connection org.postgresql.jdbc.PgConnection@...
odyssey-hikari - Start completed.
HHH10001005: Database info:
    Database JDBC URL [jdbc:postgresql://127.0.0.1:25432/odyssey_dev]
    Database driver: PostgreSQL JDBC Driver
    Database dialect: PostgreSQLDialect
    Database version: 18.7
    Default catalog/schema: odyssey_dev/odyssey
    Isolation level: READ_COMMITTED [default READ_COMMITTED]
    Pool: DataSourceConnectionProvider
Initialized JPA EntityManagerFactory for persistence unit 'default'
Exposing 1 endpoint beneath base path '/actuator'
Started DatabaseConnectionTest in 5.028 seconds
```

`java -jar` 실행 로그(DB 미연결 검증 모드)에서 추가 확인: `Tomcat started on port 8080 (http) with context path '/'`, `Started OdysseyApplication in 6.286 seconds`.

로그에서 읽을 수 있는 사실:
- 프로파일 결정이 Bean 생성보다 먼저다.
- Spring Data JPA Repository 스캔 → 0개 (Repository 미구현).
- MyBatis Mapper 스캔 → 0개, **경고 발생** (Mapper 미구현이므로 예상된 경고).
- **Hikari 풀은 DataSource Bean 생성 시점이 아니라 Hibernate가 처음 Connection을 요청할 때 시작**됐다(`Starting...`이 Hibernate 로그 사이에 위치).
- Hibernate는 JDBC 메타데이터로 dialect와 버전을 자동 감지했다(`database-platform` 미설정).
- `Default catalog/schema: odyssey_dev/odyssey` → Role의 `search_path=odyssey`가 실제로 적용됨.

### 7.2 흐름 설명 [일반]

1. `main` → `SpringApplication.run(OdysseyApplication.class, args)`
2. `SpringApplication` 생성: 클래스패스로 웹 애플리케이션 타입 판단(Servlet), `ApplicationContextInitializer`/`Listener` 로드
3. `Environment` 준비: 커맨드라인 인자, OS 환경변수, `application.yml`, `application-{profile}.yml` → PropertySource 우선순위 구성 (`--spring.profiles.active=local` → `application-local.yml` 추가)
4. `ApplicationContext` 생성 (Servlet 웹 컨텍스트)
5. Bean 정의 로딩: `@ComponentScan`(`com.seulgae.odyssey` 하위 → `HealthController`), `@EnableAutoConfiguration` → `AutoConfiguration.imports`에 나열된 후보 중 `@Conditional` 조건을 만족하는 것만 등록
6. `refresh()`: BeanFactoryPostProcessor → BeanPostProcessor 등록 → 싱글톤 Bean 생성 + 의존성 주입(생성자 주입)
   - `DataSource`(Hikari) → `EntityManagerFactory`(Hibernate) → `JpaTransactionManager`
   - `SqlSessionFactory` → `SqlSessionTemplate` (MyBatis Auto Configuration)
   - `DispatcherServlet`, HandlerMapping(`/api/v1/health` 등록), 메시지 컨버터(Jackson)
   - Actuator: HealthContributor(`DataSourceHealthIndicator` 등) → health endpoint
7. 내장 Tomcat 시작 → `127.0.0.1:8080` 바인딩
8. `ApplicationReadyEvent` → 요청 수신 가능

> Bean 생성 순서는 의존 관계로 결정된다. 위 6번 내부 순서는 고정된 것이 아니다.

### 7.3 Auto Configuration이 만든 Bean (이 프로젝트 기준)

| Bean | 만든 주체 | 근거 |
|---|---|---|
| `DataSource` (`HikariDataSource`) | `spring-boot-jdbc` DataSource 자동 설정 | `DataSourceConfiguration$Hikari` 스택트레이스, `isInstanceOf(HikariDataSource.class)` 테스트 |
| `EntityManagerFactory` | `spring-boot-hibernate` `HibernateJpaConfiguration` | 로그 `Initialized JPA EntityManagerFactory` |
| `SqlSessionFactory` | `MybatisAutoConfiguration` | 테스트에서 주입 성공 |
| `HealthController` | Component Scan | `@WebMvcTest(HealthController.class)` |

**수동으로 정의한 `@Bean`은 하나도 없다.**

---

## 08. PostgreSQL 및 홈서버 구성 분석

### 8.1 기존 환경 (읽기 전용 확인, 변경하지 않음)

| 항목 | 값 |
|---|---|
| 컨테이너 | 이미지 `postgres:18`, 상태 healthy |
| 포트 publish | `127.0.0.1:5432->5432/tcp` (호스트 loopback에만 공개, 인터넷 비공개) |
| `pg_hba.conf` | local `trust`, TCP 전부 `scram-sha-256` (`host all all all scram-sha-256` 포함) |
| `password_encryption` | `scram-sha-256` |
| 기존 DB | `postgres`, `homeserver`, 그리고 기존 연구소 프로젝트의 dev/prod DB |
| 기존 Role 정책 | 기존 프로젝트가 `*_owner(NOLOGIN) / *_migrator / *_app` 명명과 권한 분리를 사용 → 동일 정책 채택 |

### 8.2 슬개 오디세이 전용 구성 (신규 생성)

| 객체 | 이름 | 속성 |
|---|---|---|
| Database | `odyssey_dev` | OWNER `odyssey_dev_owner`, PUBLIC 권한 전부 회수 |
| Schema | `odyssey` | AUTHORIZATION `odyssey_dev_owner` |
| Owner Role | `odyssey_dev_owner` | NOLOGIN |
| Migrator Role | `odyssey_dev_migrator` | LOGIN, CONNECTION LIMIT 2, owner 멤버십(INHERIT FALSE, SET TRUE) |
| Application Role | `odyssey_dev_app` | LOGIN, CONNECTION LIMIT 8, DML 전용 |

모든 신규 Role: `NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS`. 운영 DB(`odyssey_prod`)는 만들지 않았다.

### 8.3 실제 실행한 SQL (민감정보 없음, 실행 출력으로 확인된 원문)

```sql
-- [1] postgres DB에 superuser로 접속해 실행
CREATE ROLE odyssey_dev_owner
  NOLOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS;
CREATE ROLE odyssey_dev_migrator
  LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS
  CONNECTION LIMIT 2;
CREATE ROLE odyssey_dev_app
  LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS
  CONNECTION LIMIT 8;

GRANT odyssey_dev_owner TO odyssey_dev_migrator
  WITH ADMIN FALSE, INHERIT FALSE, SET TRUE;

CREATE DATABASE odyssey_dev OWNER odyssey_dev_owner;
REVOKE ALL ON DATABASE odyssey_dev FROM PUBLIC;
GRANT CONNECT ON DATABASE odyssey_dev TO odyssey_dev_migrator, odyssey_dev_app;

ALTER ROLE odyssey_dev_migrator IN DATABASE odyssey_dev SET search_path = odyssey;
ALTER ROLE odyssey_dev_app      IN DATABASE odyssey_dev SET search_path = odyssey;

-- [2] odyssey_dev DB에서 트랜잭션으로 실행
BEGIN;
CREATE SCHEMA odyssey AUTHORIZATION odyssey_dev_owner;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA odyssey TO odyssey_dev_app;
ALTER DEFAULT PRIVILEGES FOR ROLE odyssey_dev_owner IN SCHEMA odyssey
  GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO odyssey_dev_app;
ALTER DEFAULT PRIVILEGES FOR ROLE odyssey_dev_owner IN SCHEMA odyssey
  GRANT USAGE, SELECT ON SEQUENCES TO odyssey_dev_app;
COMMIT;

-- [3] 비밀번호: 사용자가 psql 대화형으로 직접 설정
-- \password odyssey_dev_app
-- \password odyssey_dev_migrator
```

`CREATE DATABASE`는 트랜잭션 블록 안에서 실행할 수 없어 [1]은 autocommit으로, [2]는 `BEGIN/COMMIT`으로 실행했다.

### 8.4 권한 개념과 이 프로젝트의 적용

| 개념 | 이 프로젝트의 적용 | 효과 |
|---|---|---|
| `GRANT role TO member WITH INHERIT FALSE, SET TRUE` (PG16+) | migrator → owner | migrator는 평소 owner 권한을 **상속하지 않음**. `SET ROLE odyssey_dev_owner` 실행 시에만 owner로 동작 |
| `ADMIN FALSE` | 동일 | migrator가 owner 멤버십을 남에게 줄 수 없음 |
| `REVOKE ALL ON DATABASE ... FROM PUBLIC` | `odyssey_dev` | 다른 모든 Role의 CONNECT/TEMP 차단 |
| `REVOKE ALL ON SCHEMA public FROM PUBLIC` | `odyssey_dev.public` | public 스키마 USAGE 차단 (PG15+는 CREATE가 원래 없음) |
| `ALTER ROLE ... IN DATABASE ... SET search_path` | migrator, app | 해당 DB 접속 시에만 `odyssey` 스키마가 기본 |
| `ALTER DEFAULT PRIVILEGES FOR ROLE owner IN SCHEMA odyssey` | 테이블 `arwd`, 시퀀스 `rU` → app | **owner가 앞으로 만드는** 객체에 app 권한 자동 부여 |
| `CONNECTION LIMIT` | migrator 2, app 8 | 공유 PostgreSQL 인스턴스 자원 보호 |
| SCRAM-SHA-256 | 비밀번호 저장/인증 | 서버엔 salt 기반 검증값만 저장, 비밀번호 없으면 로그인 불가 |

### 8.5 검증한 권한 / 검증하지 않은 권한

| 항목 | 상태 | 근거 |
|---|---|---|
| 신규 Role 위험 속성 전부 false | [검증] | `pg_authid` 조회 |
| migrator→owner `admin=f, inherit=f, set=t`, app 멤버십 없음 | [검증] | `pg_auth_members` |
| `odyssey_dev` ACL `{owner=CTc, migrator=c, app=c}` | [검증] | `pg_database.datacl` |
| search_path = odyssey (migrator, app) | [검증] | `pg_db_role_setting` + Hibernate 로그 `odyssey_dev/odyssey` |
| app: `odyssey` USAGE O / CREATE X, `public` USAGE X | [검증] | `has_schema_privilege`, 테스트 `connectsAsAppRoleWithoutDdlPrivilege` |
| app: DB CREATE X, TEMP X, owner 멤버 아님 | [검증] | 동일 테스트 |
| Default Privileges 등록 (`app=arwd`, `app=rU`) | [검증] | `pg_default_acl` |
| 비밀번호 SCRAM-SHA-256 저장 | [검증] | `rolpassword` 접두사만 확인(값 미조회) |
| app이 실제 테이블에 SELECT/INSERT/UPDATE/DELETE 가능 | **[미검증]** | 테이블이 아직 없음 |
| Default Privileges가 실제 새 테이블에 적용됨 | **[미검증]** | owner로 테이블 생성 이력 없음 |
| migrator가 `SET ROLE` 후 DDL 가능 / `SET ROLE` 전 DDL 불가 | **[미검증]** | migrator로 접속해 본 적 없음 (카탈로그상 USAGE X만 확인) |
| CONNECTION LIMIT 초과 시 동작 | **[미검증]** | |

### 8.6 기존 DB의 PUBLIC 접속 권한 문제 (미해결, 변경하지 않음)

신규 LOGIN Role도 PUBLIC의 기본 권한을 받는다. 실제 조회 결과:

| DB | 신규 Role CONNECT | TEMP | CREATE |
|---|---|---|---|
| `postgres` | O | O | X |
| `homeserver` | O | O | X |
| 기존 프로젝트 prod DB | O | O | X |
| 기존 프로젝트 dev DB | X | X | X |
| `odyssey_dev` | app/migrator만 O | app X | X |

- 해당 DB들에 PUBLIC에 부여된 테이블/시퀀스는 0개 → **데이터 조회는 불가**, 접속·임시 테이블 생성·카탈로그 조회는 가능.
- 해결하려면 각 DB에서 `REVOKE CONNECT, TEMP ON DATABASE ... FROM PUBLIC` + 필요한 Role에 명시적 GRANT가 필요. 기존 서비스 영향 검토가 필요해 보류.

### 8.7 SSH Tunnel과 JDBC 연결

```powershell
ssh -N -o ServerAliveInterval=30 -L 127.0.0.1:25432:127.0.0.1:5432 <홈서버 SSH 별칭>
```
- `-L [로컬주소:]로컬포트:목적지:목적지포트` — 목적지(`127.0.0.1:5432`)는 **SSH 서버 입장**의 주소다.
- 컨테이너 내부에서 이 접속은 Docker 네트워크 게이트웨이 주소로 들어오므로 `host all all all scram-sha-256` 규칙에 걸려 비밀번호 인증을 거친다 [일반 — 실제 소스 IP는 확인하지 않음].
- 이 PC의 SSH 키는 passphrase가 있고 **Windows ssh-agent**에 로드되어 있다. Git Bash의 `ssh`로는 인증 실패, Windows OpenSSH(`C:\Windows\System32\OpenSSH\ssh.exe`)는 성공 [검증].
- 세션 중 Tunnel이 `client_loop: send disconnect: Connection reset`으로 한 번 끊긴 기록이 있다. 원인 미확인.

---

## 09. JDBC 및 HikariCP 분석

### 9.1 JDBC URL

```
jdbc:postgresql://127.0.0.1:25432/odyssey_dev
└─┬┘ └───┬────┘   └────┬─────┘ └──┬──┘
 API   서브프로토콜    호스트:포트    DB
```
- `jdbc:postgresql:` 접두사로 `DriverManager`/Hikari가 PostgreSQL Driver를 선택한다. PostgreSQL JDBC는 `META-INF/services/java.sql.Driver`로 자동 등록된다 [일반].
- 스키마를 URL(`currentSchema`)로 지정하지 않았다. Role 설정 `search_path`로 적용된다.

### 9.2 Spring Boot DataSource Auto Configuration 흐름 [일반 + 관찰]

1. 클래스패스에 `HikariDataSource` 존재 + 사용자 `DataSource` Bean 없음 → `DataSourceConfiguration$Hikari` 선택
2. `spring.datasource.*` → `DataSourceProperties` 바인딩 (url/username/password ← 환경변수)
3. `spring.datasource.hikari.*` → `HikariDataSource` 프로퍼티에 직접 바인딩 (`pool-name`, `maximum-pool-size`)
4. URL에서 driver class 추론 (`driver-class-name` 미설정)

### 9.3 설정값 vs 기본값

| 항목 | 이 프로젝트 | 비고 |
|---|---|---|
| `pool-name` | `odyssey-hikari` (설정) | 로그 식별용 |
| `maximum-pool-size` | **4** (설정) | 근거: app Role `CONNECTION LIMIT 8` = 앱 실행 4 + `dbTest` 4 동시 실행 대비 |
| `minimum-idle` | 미설정 → Hikari 기본은 `maximum-pool-size`와 동일 [일반] | 실제 유휴 커넥션 수는 측정하지 않음 |
| `connection-timeout`, `idle-timeout`, `max-lifetime` | 미설정 → Hikari 기본값 [일반] | |
| `auto-commit` | 미설정 | Hibernate 로그는 `Autocommit mode: undefined/unknown` |

### 9.4 Connection 생성과 반환 [일반 + 테스트 코드]

```java
try (Connection conn = dataSource.getConnection()) { ... }   // DatabaseConnectionTest
```
- `getConnection()`은 풀에서 빌려온 **프록시 Connection**을 반환한다. `close()`는 물리 연결을 끊지 않고 풀에 반납한다.
- 로그 `Added connection org.postgresql.jdbc.PgConnection@...`가 실제 물리 연결 생성 시점.

---

## 10. JPA 및 MyBatis 혼용 구조 분석

### 10.1 초기화 구조

```
           ┌─────────────── DataSource (HikariDataSource, 단일 Bean) ───────────────┐
           ▼                                                                      ▼
LocalContainerEntityManagerFactoryBean (Hibernate 7.4)                 SqlSessionFactory (MyBatis 3.5.19)
           ▼                                                                      ▼
JpaTransactionManager                                                  SqlSessionTemplate
           ▼                                                                      ▼
Spring Data JPA Repository (0개)                                        @Mapper 인터페이스 (0개)
```

- JPA 쪽: `HibernateJpaConfiguration` → `EntityManagerFactory` [검증: 로그]
- MyBatis 쪽: `MybatisAutoConfiguration` → `SqlSessionFactory`, `SqlSessionTemplate`, `@Mapper` 스캐너(`com.seulgae.odyssey` 기준) [검증: Bean 주입 성공, 스캐너 경고 로그]
- `PlatformTransactionManager`는 JPA 자동 설정의 `JpaTransactionManager` 하나 [일반 — Bean 이름/타입을 테스트로 확인하지 않음].

### 10.2 동일 DataSource 검증 코드

```java
@Test
void jpaUsesSameDataSource() {
    DataSource jpaDataSource = ((EntityManagerFactoryInfo) entityManagerFactory).getDataSource();
    assertThat(jpaDataSource).isSameAs(dataSource);
    try (EntityManager em = entityManagerFactory.createEntityManager()) {
        Object result = em.createNativeQuery("SELECT 1").getSingleResult();
        assertThat(((Number) result).intValue()).isEqualTo(1);
    }
}

@Test
void myBatisUsesSameDataSource() throws Exception {
    DataSource myBatisDataSource = sqlSessionFactory.getConfiguration().getEnvironment().getDataSource();
    assertThat(myBatisDataSource).isSameAs(dataSource);
    try (SqlSession session = sqlSessionFactory.openSession();
         Statement st = session.getConnection().createStatement();
         ResultSet rs = st.executeQuery("SELECT 1")) {
        assertThat(rs.next()).isTrue();
    }
}
```

- `isSameAs` = 참조 동일성(`==`). `equals`가 아니라 **같은 객체 인스턴스**임을 확인한다.
- Spring이 주입한 `EntityManagerFactory`는 프록시이며 `EntityManagerFactoryInfo`를 구현하므로 캐스팅해서 DataSource를 꺼낼 수 있다.
- MyBatis는 `Configuration → Environment → DataSource` 경로로 확인했다.

### 10.3 이 테스트가 증명하는 것 / 증명하지 않는 것

| 증명함 | 증명하지 않음 |
|---|---|
| 두 기술이 **같은 DataSource Bean(=같은 Hikari 풀)** 을 참조 | 하나의 `@Transactional` 안에서 **같은 Connection/트랜잭션을 공유**한다는 것 |
| 두 기술 모두 실제 DB에 SQL 실행 가능 | JPA 1차 캐시와 MyBatis 조회 간 데이터 일관성 |
| | 롤백 시 양쪽 변경이 함께 롤백되는지 |

- MyBatis 테스트는 `sqlSessionFactory.openSession()`으로 **Spring 트랜잭션 밖에서** 세션을 직접 열었다. 실제 서비스 코드에서는 `SqlSessionTemplate`(Mapper 프록시)을 써야 Spring 트랜잭션에 참여한다 [일반].
- JPA 테스트도 `createEntityManager()`로 Spring 관리 밖 EntityManager를 직접 열었다.
- 동일 트랜잭션 참여 검증은 Entity/Mapper가 생긴 뒤 별도 테스트가 필요하다 → [19장](#19-현재-제약사항-및-미검증-사항).

---

## 11. Frontend 프로젝트 분석

### 11.1 `package.json`

```json
{
  "name": "seulgae-odyssey-frontend",
  "private": true,
  "type": "module",
  "scripts": { "dev": "vite", "build": "vite build", "lint": "eslint .", "preview": "vite preview" },
  "dependencies": { "@emotion/react", "@emotion/styled", "@mui/icons-material", "@mui/material", "react", "react-dom", "react-router-dom" },
  "devDependencies": { "@eslint/js", "@vitejs/plugin-react", "eslint", "eslint-plugin-react-hooks", "eslint-plugin-react-refresh", "globals", "vite" }
}
```
- `"type": "module"` → `.js` 설정 파일을 ESM(`import/export`)으로 해석.
- **`start` 스크립트 없음** → `npm start`는 `Missing script: "start"` [검증]. 실행은 `npm run dev`.
- `package-lock.json`: 전이 의존성까지 정확한 버전·무결성 해시를 고정. `npm ci`의 기준.

### 11.2 `vite.config.js`

```js
export default defineConfig({
  plugins: [react()],
  server: {
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    proxy: {
      '/api': { target: 'http://127.0.0.1:8080' },
    },
  },
})
```
- `plugins: [react()]` → JSX 변환, React Fast Refresh(HMR).
- `strictPort: true` → 포트 점유 시 다른 포트로 넘어가지 않고 실패. 실제로 잔존 Vite 프로세스 때문에 실행 실패가 발생했던 원인 중 하나 [검증].
- `proxy`는 **개발 서버에서만** 동작. `npm run build` 결과물(`dist/`)에는 프록시가 없다 → 운영은 Nginx 등이 필요 [예정].
- target을 `localhost`가 아닌 `127.0.0.1`로 둔 이유: 백엔드가 IPv4 `127.0.0.1`에만 바인딩되어 있어, `localhost`가 IPv6 `::1`로 해석되는 환경에서 연결 실패를 피하기 위함.

### 11.3 `index.html` → `main.jsx` → `App.jsx`

```html
<html lang="ko"> ... <title>Seulgae Odyssey</title>
<div id="root"></div>
<script type="module" src="/src/main.jsx"></script>
```
```jsx
// main.jsx
createRoot(document.getElementById('root')).render(
  <StrictMode><App /></StrictMode>,
)
```
```jsx
// app/App.jsx
<ThemeProvider theme={theme}>
  <CssBaseline />
  <BrowserRouter>
    <Routes>
      <Route element={<AppLayout />}>
        <Route index element={<HomePage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  </BrowserRouter>
</ThemeProvider>
```
- Vite는 `index.html`을 진입점으로 쓰고 `<script type="module">`부터 모듈 그래프를 따라간다.
- `StrictMode`: 개발 모드에서 effect를 의도적으로 두 번 실행해 정리(cleanup) 누락을 드러낸다.
- 라우팅: 레이아웃 라우트(`element={<AppLayout />}`, path 없음) 안에 index 라우트(홈) + 와일드카드(모든 미구현 경로 → `/`).
- `theme.js`: `palette.primary.main '#1f3a5f'`, `background.default '#f5f6f8'`, `shape.borderRadius 8`.

### 11.4 `components/AppLayout.jsx`, `components/navItems.js`

```js
// navItems.js
{ label: '홈',  path: '/',         icon: HomeOutlined,        ready: true  },
{ label: '지출', path: '/finance',  icon: ReceiptLongOutlined, ready: false },
{ label: '일정', path: '/planner',  icon: EventNoteOutlined,   ready: false },
{ label: '학습', path: '/learning', icon: MenuBookOutlined,    ready: false },
{ label: '더보기', path: '/more',   icon: MoreHorizOutlined,   ready: false },
```
- `AppLayout`: `AppBar`(브랜드 링크 + `md` 이상에서만 보이는 메뉴 버튼) / `Container component="main"` 안의 `<Outlet />` / `xs~sm`에서만 보이는 하단 고정 `BottomNavigation`.
- 반응형은 MUI `sx`의 breakpoint 객체로 구현: `display: { xs: 'none', md: 'flex' }`, `display: { xs: 'block', md: 'none' }`. `md` 기본값은 900px [일반].
- `ready: false` 메뉴는 `disabled` + 투명도 → 기능이 있는 것처럼 보이지 않게 함. `/finance` 등 경로는 라우트가 없어 직접 입력 시 `/`로 리다이렉트.
- 하단 네비 높이(56px)만큼 본문 하단 여백 확보.

### 11.5 `pages/HomePage.jsx`, `features/health/BackendStatusCard.jsx`

```jsx
// BackendStatusCard.jsx (핵심)
async function fetchStatus(signal) {
  try {
    const body = await getHealth({ signal })
    return body.status === 'UP' ? 'up' : 'error'
  } catch (error) {
    return error.name === 'AbortError' ? null : 'error'
  }
}

export default function BackendStatusCard() {
  const [status, setStatus] = useState('loading')
  const [checkedAt, setCheckedAt] = useState(null)

  const applyResult = useCallback((result) => {
    if (result === null) return
    setStatus(result)
    setCheckedAt(new Date())
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    fetchStatus(controller.signal).then(applyResult)
    return () => controller.abort()
  }, [applyResult])

  const handleRetry = () => {
    setStatus('loading')
    fetchStatus().then(applyResult)
  }
  ...
}
```
- 상태: `loading`(확인 중) / `up`(연결됨) / `error`(연결 실패) → `Chip` 색상 매핑.
- `fetchStatus`를 컴포넌트 밖 순수 함수로 분리한 이유: ESLint `react-hooks/set-state-in-effect` 규칙이 effect 본문에서 동기적으로 setState하는 함수 호출을 오류로 판단했다 [검증: lint 오류 → 수정 후 통과]. Promise 콜백 안의 setState는 허용된다.
- `AbortController`: 언마운트/StrictMode 재실행 시 진행 중 요청 취소. 취소는 `null`로 반환해 상태를 바꾸지 않는다.
- "다시 확인"은 취소 신호 없이 호출한다(재시도 중 언마운트되면 취소되지 않음 — 현재 단일 페이지라 영향 없음).

### 11.6 `api/client.js`, `api/health.js`

```js
export async function apiGet(path, { signal } = {}) {
  const response = await fetch(path, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    signal,
  })
  if (!response.ok) throw new Error(`HTTP ${response.status}`)
  return response.json()
}

export function getHealth(options) { return apiGet('/api/v1/health', options) }
```
- **상대 경로**만 사용 → 개발(Vite proxy)과 운영(Nginx 동일 Origin) 양쪽에서 코드 변경 없이 동작하도록 설계.
- `fetch`는 HTTP 4xx/5xx에서 reject하지 않는다 → `response.ok` 수동 확인 필요. 네트워크 오류일 때만 reject.

### 11.7 `styles/global.css`

```css
html, body, #root { height: 100%; }
```
- 전역 리셋은 MUI `CssBaseline`이 담당. 이 파일은 레이아웃 높이 확보만.

### 11.8 `eslint.config.js`

```js
export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{js,jsx}'],
    extends: [js.configs.recommended, reactHooks.configs.flat.recommended, reactRefresh.configs.vite],
    languageOptions: { globals: globals.browser, parserOptions: { ecmaFeatures: { jsx: true } } },
    rules: { 'no-unused-vars': ['error', { varsIgnorePattern: '^[A-Z_]' }] },
  },
])
```
- ESLint 9+ Flat Config(`.eslintrc` 아님).
- `react-hooks` 7: Hooks 규칙 + React Compiler 기반 규칙(`set-state-in-effect` 등).
- `react-refresh`: Fast Refresh가 깨지는 export 패턴 경고.
- 최신 create-vite 템플릿은 oxlint를 기본 제공하지만 확정 스택에 맞춰 ESLint로 교체했다.

### 11.9 없는 것 [예정]

상태관리 라이브러리, Axios, 프론트 테스트(Vitest 등), PWA(manifest, Service Worker), favicon, 인증 처리, 환경별 설정(`.env`), 홈 외 페이지.

---

## 12. 전체 HTTP 요청 흐름 분석

`GET /api/v1/health` 기준.

| 단계 | 실제 코드/설정 | 설명 |
|---|---|---|
| 1. 브라우저 | `http://127.0.0.1:5173/` | Vite가 `index.html` + 변환된 모듈 제공 |
| 2. React Component | `BackendStatusCard` `useEffect` | 마운트 시 `fetchStatus(controller.signal)` |
| 3. Fetch API | `api/client.js` `fetch('/api/v1/health', { headers: { Accept: 'application/json' }, signal })` | 상대 경로 → 현재 Origin(5173)으로 요청 |
| 4. Vite 개발 서버 | `vite.config.js` `server` | 5173에서 요청 수신 |
| 5. Vite Proxy | `proxy['/api'].target = 'http://127.0.0.1:8080'` | 경로 유지한 채 서버 측에서 8080으로 전달. 브라우저는 5173만 봄 → CORS 없음 |
| 6. 내장 웹서버 | Tomcat 11.0.27, `server.address 127.0.0.1`, `server.port 8080` | 요청 수신 |
| 7. Spring MVC | `DispatcherServlet` → `RequestMappingHandlerMapping` | `/api/v1` + `/health` 매핑 탐색 |
| 8. Controller | `HealthController.health()` | `Map.of("status","UP")` 반환. **DB 접근 없음** |
| 9. HTTP Response | `@ResponseBody` → Jackson 3 메시지 컨버터 | `200`, `{"status":"UP"}` |
| 10. React 상태 변경 | `fetchStatus` → `'up'` → `applyResult` → `setStatus('up')`, `setCheckedAt(new Date())` | |
| 11. 렌더링 | `STATUS_VIEW.up` → `Chip label="연결됨" color="success"` | |

### 정상 / 비정상 시나리오 [검증]

| 상황 | 관찰 결과 |
|---|---|
| 백엔드 실행 중 | `curl 5173/api/v1/health` → `{"status":"UP"}`, 화면 "연결됨" (모바일 375px·데스크톱 브라우저 확인, 콘솔 오류 없음) |
| 백엔드 중지 | Vite proxy가 **502** 반환 → `response.ok=false` → `throw` → `'error'` → 화면 "연결 실패" |
| 직접 호출 | `curl 8080/api/v1/health` 200, `/actuator/health` 200/503, `/actuator/env` 404 |

- 위 브라우저 검증은 백엔드를 **DB 미연결 검증 모드**(Hibernate 메타데이터 접근 비활성화 인자)로 띄운 상태에서 수행했다. 이후 사용자가 실DB 연결 상태로 백엔드·프론트를 실행해 정상 동작을 확인했고(사용자 보고), Navigator는 그 상태에서 `8080/api/v1/health`, `/actuator/health`를 직접 호출해 `UP`을 확인했다.

---

## 13. 데이터베이스 연결 흐름 분석

| 계층 | 역할 | 실제 설정 근거 | 일치 여부 |
|---|---|---|---|
| Spring Boot | 프로파일·환경변수로 접속 정보 결정 | `--spring.profiles.active=local`, `application-local.yml` `${DB_URL}` 등 | O |
| DataSource | Connection 획득 인터페이스 | 자동 설정 Bean | O (테스트) |
| HikariCP | 풀 관리 | `pool-name: odyssey-hikari`, `maximum-pool-size: 4` | O (로그 `odyssey-hikari - Start completed`) |
| PostgreSQL JDBC Driver 42.7.14 | 프로토콜·SCRAM 인증 | `runtimeOnly 'org.postgresql:postgresql'` | O (로그 `Database driver: PostgreSQL JDBC Driver`) |
| 로컬 SSH Tunnel | `127.0.0.1:25432` → 암호화 채널 | `ssh -N -L 127.0.0.1:25432:127.0.0.1:5432` | O (`netstat` LISTENING, 연결 성공) |
| Ubuntu 홈서버 | SSH 종단, loopback 5432 | Docker publish `127.0.0.1:5432->5432` | O |
| PostgreSQL 컨테이너 | DB 서버 18.7 | `postgres:18` | O (`Database version: 18.7`) |
| Database | `odyssey_dev` | JDBC URL 경로 | O (`current_database()` 테스트) |
| Schema | `odyssey` | Role `search_path` | O (`current_schema()` 테스트, Hibernate `odyssey_dev/odyssey`) |
| Role | `odyssey_dev_app` | `DB_USERNAME` | O (`current_user` 테스트) |

인증 흐름: 드라이버가 SCRAM-SHA-256 챌린지-응답 수행. 비밀번호가 비어 있으면 드라이버가 인증을 시도하기 전에 SQLState `08004`로 거부한다 [검증].

---

## 14. 테스트 코드 및 검증 결과 분석

### 14.1 백엔드 기본 테스트 — `HealthControllerTest`

```java
@WebMvcTest(HealthController.class)
class HealthControllerTest {
    @Autowired private MockMvcTester mvc;

    @Test
    void healthReturnsUp() {
        assertThat(mvc.get().uri("/api/v1/health"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.status").isEqualTo("UP");
    }
}
```

| 항목 | 내용 |
|---|---|
| 태스크 | `test` (태그 없음) |
| 목적 | 컨트롤러 매핑·JSON 응답 검증 |
| 사전 조건 | 없음 (DB, 네트워크 불필요) |
| 동작 | Web 슬라이스만 로딩(MVC 인프라 + 지정 컨트롤러), 실제 서버 없이 `MockMvc`로 요청 시뮬레이션. `MockMvcTester`는 AssertJ 스타일 API |
| 결과 | **성공** (1 test, 0 failure) |
| 확인되는 사실 | URL 매핑, HTTP 200, JSON `$.status == "UP"`, DB 없이 웹 계층이 독립적으로 뜬다는 것 |
| 확인되지 않는 사실 | 실제 Tomcat 바인딩, 프로파일 설정, Actuator, 필터 체인 전체 동작 |

### 14.2 PostgreSQL DB 통합 테스트 — `DatabaseConnectionTest`

```java
@Tag("db")
@SpringBootTest
@ActiveProfiles("local")
class DatabaseConnectionTest {
    @Autowired private DataSource dataSource;
    @Autowired private EntityManagerFactory entityManagerFactory;
    @Autowired private SqlSessionFactory sqlSessionFactory;
    ...
}
```
- 태스크: `dbTest`. 사전 조건: SSH Tunnel + `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` 환경변수.
- 실행: 사용자가 Terminal 탭에서 비밀번호를 SecureString으로 입력하는 스크립트로 실행. **결과: 5 tests, 0 failures, 0 errors, 0 skipped.**
- 전체 애플리케이션 컨텍스트(`@SpringBootTest`) + 실제 DB. 모든 SQL은 읽기 전용.

| 메서드 | 검증 조건 | 확인되는 사실 | 확인되지 않는 사실 |
|---|---|---|---|
| `dataSourceIsHikariAndPostgres` | `isInstanceOf(HikariDataSource)`, `DatabaseProductName == "PostgreSQL"`, major version 18, `SELECT 1 == 1` | 자동 설정이 Hikari를 선택, 실제 DB 접속·쿼리 성공 | 풀 크기 동작, 타임아웃 동작 |
| `connectsAsAppRoleWithoutDdlPrivilege` | `current_user = odyssey_dev_app`, `current_database() = odyssey_dev`, `current_schema() = odyssey`, `has_schema_privilege('odyssey','CREATE') = false`, DB CREATE false, TEMP false, `pg_has_role('odyssey_dev_owner','MEMBER') = false` | 애플리케이션이 최소 권한 계정으로 접속, DDL 불가, search_path 적용 | 실제 DML 권한(테이블 없음), DDL 시도 시 에러 동작 |
| `jpaUsesSameDataSource` | EMF의 DataSource `isSameAs(dataSource)`, native `SELECT 1` | JPA가 같은 풀 사용, Hibernate 경유 쿼리 성공 | Spring 관리 트랜잭션 참여, Entity 매핑 |
| `myBatisUsesSameDataSource` | `Configuration.getEnvironment().getDataSource()` `isSameAs`, `SELECT 1` | MyBatis가 같은 풀 사용 | `SqlSessionTemplate`/Mapper 경유 동작, Spring 트랜잭션 참여 |
| `dataSourceHealthIsUp` | `new DataSourceHealthIndicator(dataSource, "SELECT 1").health().getStatus() == UP` | DB 상태 점검 로직이 UP 판정 | **Actuator가 등록한 Bean**과 **HTTP 엔드포인트** 동작 (테스트에서 직접 `new`로 생성했기 때문) |

### 14.3 그 외 검증

| 항목 | 방법 | 결과 |
|---|---|---|
| Actuator HTTP Endpoint (실DB) | 사용자가 IntelliJ로 `local` 실행 → `curl http://127.0.0.1:8080/actuator/health` | **성공** `{"groups":["liveness","readiness"],"status":"UP"}` |
| Actuator HTTP Endpoint (DB 불가) | DB 미연결 모드 기동 → 동일 호출 | 503 `{"status":"DOWN"}` (상세 정보 비노출 확인) |
| Actuator 민감 Endpoint | `curl /actuator/env` | 404 |
| 프로파일/환경변수 누락 안전장치 | `java -jar`로 직접 실행 | 두 경우 모두 기동 실패 (05장 참조) |
| Frontend Lint | `npm run lint` | **성공** (0 problems, 수정 1회 후) |
| Frontend Build | `npm run build` | **성공** (`dist/assets/index-*.js` 약 415KB, gzip 133KB) |
| Vite Proxy | `curl http://127.0.0.1:5173/api/v1/health` | **성공** `{"status":"UP"}`, 백엔드 중지 시 502 |
| 화면 | 내장 브라우저 375×812 / 데스크톱 | **성공** 레이아웃·상태 표시 확인 |
| Gradle Wrapper 무결성 | SHA-256 비교 | 일치 |
| `clean test bootJar` | Gradle | **성공** |

### 14.4 테스트가 없는 영역

프론트엔드 단위/통합 테스트 없음, E2E 테스트 없음, 트랜잭션 테스트 없음, 실패 경로 테스트(DB 다운 시 앱 동작) 자동화 없음.

---

## 15. 로컬 개발 환경 직접 실행 가이드

> 경로는 사용자 개인 작업 디렉터리 `C:\IdeaProjects\seulgae-odyssey` 기준. 모든 명령은 PowerShell.

### 15.1 Git 상태 확인

```powershell
cd C:\IdeaProjects\seulgae-odyssey; git status; git branch --show-current; git worktree list
```
- `navigator`가 Claude worktree에서 checkout 중이면 개인 디렉터리에서 checkout할 수 없다. Claude 쪽을 detach하거나 개인 디렉터리를 다른 브랜치로 사용.

### 15.2 IntelliJ 설정

1. `backend/build.gradle` 우클릭 → **Link Gradle Project**
2. File → Project Structure → **Project SDK: corretto-17**
3. Settings → Build Tools → Gradle → **Gradle JVM: corretto-17**
4. Run Configuration (`OdysseyApplication`)
   - Active profiles: `local`
   - Environment variables: `DB_URL=jdbc:postgresql://127.0.0.1:25432/odyssey_dev;DB_USERNAME=odyssey_dev_app;DB_PASSWORD=<직접 입력>`

### 15.3 SSH Tunnel (별도 창에서 유지)

```powershell
ssh -N -o ServerAliveInterval=30 -L 127.0.0.1:25432:127.0.0.1:5432 <홈서버 SSH 별칭>
```

### 15.4 Backend 실행 (터미널)

```powershell
cd C:\IdeaProjects\seulgae-odyssey\backend; $env:JAVA_HOME = "$env:USERPROFILE\.jdks\corretto-17.0.21"; $env:DB_URL = "jdbc:postgresql://127.0.0.1:25432/odyssey_dev"; $env:DB_USERNAME = "odyssey_dev_app"; $env:DB_PASSWORD = Read-Host "DB password"; .\gradlew.bat bootRun --args='--spring.profiles.active=local'
```

### 15.5 Frontend 실행

```powershell
cd C:\IdeaProjects\seulgae-odyssey\frontend; npm install; npm run dev
```
- `npm start`가 아니라 `npm run dev`.
- 5173이 사용 중이면 `strictPort` 때문에 실패한다 → `Get-NetTCPConnection -LocalPort 5173`으로 점유 프로세스 확인.

### 15.6 확인

| 대상 | 방법 | 기대 결과 |
|---|---|---|
| 화면 | 브라우저 `http://127.0.0.1:5173` | 상태 카드 "연결됨" |
| API (proxy 경유) | `curl http://127.0.0.1:5173/api/v1/health` | `{"status":"UP"}` |
| API (직접) | `curl http://127.0.0.1:8080/api/v1/health` | `{"status":"UP"}` |
| Actuator | `curl http://127.0.0.1:8080/actuator/health` | `"status":"UP"` (Tunnel 끊으면 `DOWN`/503) |
| 모바일 레이아웃 | 브라우저 개발자도구 반응형 375px | 하단 네비 표시, 상단 메뉴 숨김 |

### 15.7 테스트

```powershell
cd C:\IdeaProjects\seulgae-odyssey\backend; $env:JAVA_HOME = "$env:USERPROFILE\.jdks\corretto-17.0.21"; .\gradlew.bat test
```
```powershell
# Tunnel + DB_* 환경변수가 설정된 같은 창에서
.\gradlew.bat dbTest --rerun
```
```powershell
cd C:\IdeaProjects\seulgae-odyssey\frontend; npm run lint; npm run build
```
- 결과 리포트: `backend/build/reports/tests/test/index.html`, `backend/build/reports/tests/dbTest/index.html`

### 15.8 종료

- Backend/Frontend: 실행 창에서 `Ctrl+C` (IntelliJ는 Stop 버튼)
- Tunnel: 해당 창에서 `Ctrl+C`
- 포트 해제 확인: `Get-NetTCPConnection -LocalPort 8080,5173,25432 -State Listen`

---

## 16. 소스코드 권장 분석 순서

| 분석 순서 | 파일 경로 | 확인할 코드 및 설정 | 이해해야 할 기술 | 직접 검증 방법 |
|---|---|---|---|---|
| 1 | `.gitignore`, `.gitattributes`, `.editorconfig` | 제외/예외 규칙, eol 규칙 | Git ignore 우선순위, 줄바꿈 정규화 | `git check-ignore -v backend/gradle/wrapper/gradle-wrapper.jar`, `git ls-files --eol` |
| 2 | `backend/settings.gradle`, `gradle/wrapper/gradle-wrapper.properties` | `rootProject.name`, `distributionUrl` | Gradle Wrapper | `.\gradlew.bat --version` |
| 3 | `backend/build.gradle` | plugins, toolchain, dependencies, `test`/`dbTest` | Gradle Plugin, BOM, configuration, JUnit 태그 | `.\gradlew.bat dependencies --configuration runtimeClasspath`, `.\gradlew.bat tasks --all` |
| 4 | `OdysseyApplication.java` | `@SpringBootApplication`, `run()` | Component Scan, Auto Configuration | `--debug` 실행 시 Condition Evaluation Report 확인 |
| 5 | `application.yml` | jpa, sql.init, mybatis, management | 외부 설정, Actuator 노출 | `/actuator/env` 404 확인 |
| 6 | `application-local.yml`, `.env.example` | `${DB_URL}`, hikari, server.address | Profile, PropertySource, placeholder | 프로파일 없이/환경변수 없이 실행해 실패 메시지 비교 |
| 7 | `global/health/HealthController.java` | `@RestController`, `@GetMapping` | Spring MVC, 메시지 컨버터 | `curl 8080/api/v1/health` |
| 8 | `HealthControllerTest.java` | `@WebMvcTest`, `MockMvcTester` | 슬라이스 테스트 | `.\gradlew.bat test` |
| 9 | `DatabaseConnectionTest.java` | 5개 메서드 | DataSource, Hikari, JPA/MyBatis 초기화, PG 권한 함수 | `.\gradlew.bat dbTest --rerun`, 로그의 Hikari/Hibernate 순서 확인 |
| 10 | `frontend/package.json`, `package-lock.json` | scripts, dependencies | npm, semver 범위 vs lock | `npm ls --depth=0` |
| 11 | `frontend/vite.config.js` | server, proxy | 개발 서버, 프록시, CORS | 백엔드 끄고 켜며 `curl 5173/api/v1/health` |
| 12 | `index.html` → `src/main.jsx` → `app/App.jsx` → `app/theme.js` | 진입점, StrictMode, Router, Theme | ESM, React 렌더링, 라우팅 | `/finance` 직접 입력 → `/` 리다이렉트 |
| 13 | `components/AppLayout.jsx`, `navItems.js` | breakpoint `sx`, `Outlet`, disabled 메뉴 | MUI 반응형, 레이아웃 라우트 | 창 너비 900px 전후 비교 |
| 14 | `api/client.js` → `api/health.js` | `fetch`, `response.ok` | Fetch API, 오류 처리 | 백엔드 중지 후 Network 탭 502 확인 |
| 15 | `features/health/BackendStatusCard.jsx`, `pages/HomePage.jsx` | `useEffect`, `AbortController`, 상태 머신 | React Hooks, effect cleanup | Network 탭에서 StrictMode 첫 요청 canceled 확인 |
| 16 | `frontend/eslint.config.js` | flat config, react-hooks 규칙 | ESLint | effect 안에서 setState 호출하도록 바꿔 `npm run lint` |
| 17 | `docs/phase-01-project-bootstrap.md` 7장 | 실행 SQL | PostgreSQL 권한 모델 | `psql`에서 `\du`, `\l+`, `\dn+`, `\ddp` |

---

## 17. 기술 학습 및 복습 대상 추출

### A: 현재 직접 적용하고 검증한 기술

| 기술 분류 | 세부 기술 | 관련 소스코드 및 설정 | 실제 적용 내용 | 검증 범위 | 학습 필요 내용 |
|---|---|---|---|---|---|
| Build | Gradle Wrapper | `gradlew*`, `gradle-wrapper.properties` | Gradle 9.9.2 고정 | 실행·체크섬 | Wrapper 동작, 배포 URL 검증 |
| Build | Java Toolchain | `build.gradle` `toolchain` | Java 17 | 로그 Java 17.0.21 | Launcher JVM vs Toolchain JVM |
| Build | BOM / dependency-management | `build.gradle` | 버전 없는 starter | dependency tree | BOM, 충돌 해결(`->`) |
| Build | Gradle configuration | `implementation`/`runtimeOnly`/`test*` | Driver runtimeOnly | 빌드 성공 | 컴파일/런타임 클래스패스 |
| Build | 커스텀 Test 태스크 | `dbTest` | 태그 기반 분리 | `test`/`dbTest` 각각 실행 | JUnit Platform 태그, Gradle Test API |
| Spring Boot | Auto Configuration | `@SpringBootApplication` | 수동 Bean 0개 | 기동·주입 성공 | `@Conditional`, back-off, imports 파일 |
| Spring Boot | Externalized Config / Profile | `application*.yml` | local 프로파일, 환경변수 | 누락 시 실패 확인 | PropertySource 우선순위, placeholder |
| Spring MVC | REST Controller | `HealthController` | `GET /api/v1/health` | MockMvc + curl | DispatcherServlet 흐름, 메시지 컨버터 |
| Spring Boot | Actuator | `management.*` | health만, details never | curl UP/DOWN/404 | HealthIndicator, 노출 정책, liveness/readiness |
| Data | DataSource / HikariCP | `spring.datasource.hikari.*` | pool 4, 이름 지정 | 테스트·로그 | 풀 동작, 프록시 Connection, 풀 크기 설계 |
| Data | PostgreSQL JDBC | `runtimeOnly`, JDBC URL | SCRAM 인증 | 접속 성공·08004 | JDBC Driver 로딩, URL 구조 |
| Data | JPA / Hibernate 초기화 | `ddl-auto`, `open-in-view` | EMF 생성, dialect 자동 감지 | 로그·테스트 | EMF 생성 과정, OSIV |
| Data | MyBatis 초기화 | mybatis starter, `map-underscore...` | SqlSessionFactory 생성 | 테스트 | MyBatis Auto Configuration, Mapper 스캔 |
| Test | `@WebMvcTest`, `MockMvcTester` | `HealthControllerTest` | 슬라이스 테스트 | 통과 | 슬라이스 vs `@SpringBootTest` |
| Test | `@SpringBootTest` + `@ActiveProfiles` + `@Tag` | `DatabaseConnectionTest` | 실DB 통합 테스트 | 5건 통과 | 컨텍스트 캐싱, 테스트 분리 전략 |
| DB | PostgreSQL Role/권한 | 08장 SQL | owner/migrator/app 분리 | 카탈로그·테스트 | GRANT/REVOKE, Default Privileges, PUBLIC, SET ROLE |
| Network | SSH Local Port Forwarding | Tunnel 명령 | 25432→5432 | 접속 성공 | `-L` 구조, agent, 보안 이점 |
| Frontend | Vite 개발 서버 / Proxy | `vite.config.js` | `/api` proxy, strictPort | curl·브라우저 | 개발 서버 vs 빌드 결과물, CORS 회피 원리 |
| Frontend | React Hooks | `BackendStatusCard.jsx` | useState/useEffect/useCallback, AbortController | 브라우저·lint | effect cleanup, StrictMode 이중 실행 |
| Frontend | React Router | `App.jsx` | 레이아웃 라우트, index, `*` → Navigate | 브라우저 | 중첩 라우트, Outlet |
| Frontend | MUI 반응형 | `AppLayout.jsx` | breakpoint `sx` | 375px/데스크톱 | breakpoint 체계, ThemeProvider |
| Frontend | Fetch API | `api/client.js` | 상대 경로, `response.ok` | 200/502 | fetch reject 조건 |
| Frontend | ESLint Flat Config | `eslint.config.js` | react-hooks 7 규칙 | lint 통과 | Flat Config, Compiler 기반 규칙 |
| Git | Worktree, amend, 실행 비트, eol | Git 설정 | 실제 사용 | 실제 발생/해결 | Worktree 제약, amend 위험성 |

### B: 현재 프레임워크 내부에서 사용되는 관련 기술

| 기술 분류 | 세부 기술 | 관련 소스코드 및 설정 | 실제 적용 내용 | 검증 범위 | 학습 필요 내용 |
|---|---|---|---|---|---|
| Spring Core | IoC Container, Bean 생명주기, 생성자 주입 | 전체 | 자동 설정 Bean 생성 | 간접(기동 성공) | `refresh()` 단계, BeanPostProcessor |
| Spring Core | Environment / PropertySource | `${DB_URL}` | 환경변수 바인딩 | 간접 | PropertySource 순서, Relaxed Binding |
| Spring MVC | DispatcherServlet, HandlerMapping, HttpMessageConverter | `HealthController` | JSON 응답 | 간접 | 요청 처리 파이프라인 |
| Web Server | Embedded Tomcat 11 | starter-webmvc | 8080 서빙 | 로그 | 서블릿 컨테이너, 스레드 풀 |
| Serialization | Jackson 3 (`tools.jackson`) | 응답 직렬화 | Map → JSON | 응답 확인 | Jackson 2 → 3 패키지 변화 |
| Transaction | `PlatformTransactionManager`(JpaTransactionManager) | 자동 설정 | 존재 [일반] | 미검증 | 트랜잭션 동기화, Connection 바인딩 |
| ORM | Hibernate Dialect, `DataSourceConnectionProvider` | 로그 | 자동 감지 | 로그 | Dialect 역할 |
| MyBatis | `SqlSessionTemplate`, `MapperScannerConfigurer` | 자동 설정 | 스캔 0건 경고 | 로그 | Spring 트랜잭션 연동 방식 |
| Observability | Micrometer | actuator 전이 | 포함만 됨 | 없음 | 메트릭 노출 방식 |
| JVM/Packaging | Spring Boot Loader (JarLauncher), fat jar | `bootJar` | jar 실행 | 실행 성공 | 중첩 jar 클래스 로딩 |
| Build/Front | ESM, Rolldown/esbuild 기반 번들링 | Vite | build 성공 | 결과물 | 개발 서버 ESM 제공 vs 번들 |
| React | React DOM `createRoot`, Reconciliation | `main.jsx` | 렌더링 | 브라우저 | 렌더/커밋 단계 |
| CSS-in-JS | Emotion | MUI 스타일 엔진 | `sx` 처리 | 간접 | 런타임 스타일 주입 |
| Security | SCRAM-SHA-256, `pg_hba.conf` | 서버 설정 | 비밀번호 인증 | 접속 성공·거부 | 챌린지-응답, MD5와 차이 |
| Container | Docker 포트 publish | `127.0.0.1:5432->5432` | loopback 공개 | `docker ps` | publish 주소 바인딩 의미 |

### C: 향후 구현 과정에서 학습할 기술

| 기술 분류 | 세부 기술 | 관련 소스코드 및 설정 | 실제 적용 내용 | 검증 범위 | 학습 필요 내용 |
|---|---|---|---|---|---|
| DB Migration | Flyway | (없음) | 미적용 | – | migrator + `init-sqls: SET ROLE`, 버전 관리 |
| ORM | Entity 매핑, 연관관계, 영속성 컨텍스트 | (없음) | 미적용 | – | 1차 캐시, 변경 감지, N+1 |
| Data | Spring Data JPA Repository | (없음) | 0개 | – | 쿼리 메서드, 페이징 |
| MyBatis | Mapper 인터페이스/XML, 동적 SQL | (없음) | 0개 | – | resultMap, `<if>`, `<foreach>` |
| Transaction | JPA+MyBatis 동일 트랜잭션 | (없음) | 미검증 | – | 전파, 격리수준, 롤백 |
| Security | Spring Security 7, JWT Access/Refresh | (없음) | 미적용 | – | 필터 체인, 토큰 저장 전략 |
| API | 공통 응답/예외, Bean Validation 사용 | starter-validation만 존재 | 미사용 | – | `@Valid`, `@RestControllerAdvice` |
| Deploy | Docker 이미지, Nginx Reverse Proxy, 운영 프로파일 | (없음) | 미적용 | – | 동일 Origin 서빙 |
| CI/CD | GitHub Actions 등 | (없음) | 미적용 | – | 빌드·테스트 자동화 |
| Frontend | PWA, Service Worker, Web Push, VAPID | (없음) | 미적용 | – | 캐싱 전략, 인증 응답 캐싱 금지 |
| Test | Testcontainers, Mockito, 프론트 테스트 | Mockito 전이만 존재 | 미사용 | – | 격리된 DB 테스트 |
| Batch/Messaging | Spring Scheduler, Batch, Kafka | (없음) | 미적용 | – | – |

---

## 18. 기술 면접 질문 도출

| # | 관련 기술 | 면접 질문 | 선정 이유 | 관련 파일/설정 | 핵심 개념 | 직접 검증 방법 |
|---|---|---|---|---|---|---|
| 1 | Auto Configuration | DataSource Bean을 직접 만들지 않았는데 어떻게 HikariDataSource가 생성되나요? | 수동 Bean 0개 구성 | `build.gradle`, `application-local.yml` | `@ConditionalOnClass`, `@ConditionalOnMissingBean`, back-off | `--debug`로 Condition Evaluation Report에서 DataSource 관련 항목 확인 |
| 2 | Auto Configuration | 사용자가 DataSource Bean을 직접 등록하면 자동 설정은 어떻게 되나요? | back-off 원리 | – | `@ConditionalOnMissingBean` | 테스트용 설정 클래스로 Bean 등록 후 `isInstanceOf` 변화 확인 |
| 3 | Gradle | `implementation`과 `runtimeOnly`의 차이와, JDBC Driver를 runtimeOnly로 둔 이유는? | 실제 선언 | `build.gradle` | 컴파일/런타임 클래스패스 | 코드에서 `org.postgresql.PGConnection` import 시 컴파일 오류 확인 |
| 4 | Gradle BOM | starter에 버전을 적지 않았는데 버전은 어떻게 결정되나요? | 실제 구성 | `build.gradle` | BOM, dependency-management | `dependencies`에서 `->` 표기 확인 |
| 5 | Gradle | Wrapper jar를 Git에 커밋하는 이유와 보안상 주의점은? | jar 커밋, 체크섬 검증 | `.gitignore`, wrapper | 재현 가능한 빌드, 공급망 | 공식 sha256과 비교 |
| 6 | Spring Profile | 기본 활성 프로파일을 두지 않은 이유는? 운영 사고를 어떻게 막나요? | 실제 설계 | `application*.yml` | PropertySource, fail-fast | 프로파일 없이 실행 |
| 7 | Externalized Config | `${DB_URL}`은 어디서 값을 가져오나요? 우선순위는? | 환경변수 주입 | `application-local.yml` | PropertySource 순서 | `--spring.datasource.url=` 인자로 덮어쓰기 |
| 8 | HikariCP | Connection Pool이 필요한 이유와 `close()` 시 실제 동작은? | try-with-resources 사용 | `DatabaseConnectionTest` | 풀링, 프록시 Connection | 로그 `Added connection` 횟수 관찰 |
| 9 | HikariCP | 풀 크기를 4로 정한 근거는? DB 연결 수 제한과의 관계는? | 실제 설계 | `application-local.yml`, Role LIMIT | 풀 크기 설계 | `bootRun` + `dbTest` 동시 실행 시 연결 수 조회 |
| 10 | JPA | `open-in-view`를 false로 둔 이유와 장단점은? | 실제 설정 | `application.yml` | OSIV, 지연로딩 | (Entity 도입 후) 컨트롤러에서 지연로딩 접근 시 예외 확인 |
| 11 | JPA | `ddl-auto`의 옵션별 차이와 운영에서 none/validate를 쓰는 이유는? | 실제 설정 | `application.yml` | 스키마 관리, Flyway | – |
| 12 | JPA/MyBatis | JPA와 MyBatis를 함께 쓸 때 트랜잭션은 어떻게 공유되나요? | 혼용 구조 | 10장 | JpaTransactionManager, Connection 바인딩 | (향후) 한 트랜잭션에서 양쪽 쓰기 후 예외로 롤백 확인 |
| 13 | 테스트 | 같은 DataSource를 쓴다는 것을 어떻게 증명했나요? 그것이 같은 트랜잭션을 의미하나요? | 실제 테스트 | `DatabaseConnectionTest` | `isSameAs`, 트랜잭션 동기화 | 10.3 표 |
| 14 | 테스트 | `@WebMvcTest`와 `@SpringBootTest`의 차이는? | 둘 다 사용 | 두 테스트 클래스 | 슬라이스, 컨텍스트 범위 | 로딩 시간 비교 (1.2s vs 5s) |
| 15 | 테스트 | DB에 의존하는 테스트를 어떻게 분리했나요? CI에서는? | `dbTest` | `build.gradle` | JUnit 태그, Testcontainers | `check`가 `dbTest`를 포함하지 않는 것 확인 |
| 16 | Spring MVC | `GET /api/v1/health` 요청이 컨트롤러까지 가는 과정은? | 실제 API | `HealthController` | DispatcherServlet, HandlerMapping, MessageConverter | 디버거로 `DispatcherServlet.doDispatch` 중단점 |
| 17 | Actuator | Actuator를 운영에서 노출할 때 위험과 대응은? | 노출 제한 설정 | `management.*` | 민감 엔드포인트, show-details | `/actuator/env` 404 확인 |
| 18 | Actuator | health가 DOWN이 되는 조건은? liveness/readiness 차이는? | 503 관찰 | – | HealthIndicator 집계 | Tunnel 끊고 호출 |
| 19 | PostgreSQL | 애플리케이션 계정에 DDL 권한을 주지 않는 이유는? | 권한 분리 | 08장 SQL | 최소 권한, 마이그레이션 분리 | app 계정으로 `CREATE TABLE` 시도 |
| 20 | PostgreSQL | `ALTER DEFAULT PRIVILEGES`가 필요한 이유와 함정은? | 실제 적용 | 08장 SQL | 생성 Role 기준 적용 | owner로 테이블 생성 후 app 권한 조회 |
| 21 | PostgreSQL | `INHERIT FALSE, SET TRUE` 멤버십의 의미는? | PG16+ 기능 사용 | 08장 SQL | Role 멤버십 옵션 | migrator로 접속해 SET ROLE 전후 DDL 비교 |
| 22 | PostgreSQL | PUBLIC Role이란? 새 DB를 만들면 어떤 권한이 열려 있나요? | 실제 발견한 문제 | 8.6 | 기본 권한 | `has_database_privilege` 조회 |
| 23 | 보안/네트워크 | DB 포트를 공개하지 않고 원격 DB에 접속하는 방법은? | SSH Tunnel 사용 | 8.7 | Local Port Forwarding | Tunnel 유무에 따른 접속 비교 |
| 24 | 보안 | 비밀번호를 소스코드에 넣지 않고 관리한 방법과 한계는? | 환경변수 방식 | `.env.example`, `.gitignore` | 외부 설정, 비밀 관리 도구 | `git log -p`로 비밀 미포함 확인 |
| 25 | 프론트/HTTP | Vite proxy를 쓰면 CORS가 왜 발생하지 않나요? 운영에서는? | 실제 구성 | `vite.config.js` | Same-Origin Policy | proxy 없이 8080 절대경로 호출 시 콘솔 오류 확인 |
| 26 | React | `useEffect` cleanup과 StrictMode 이중 실행의 관계는? | AbortController 사용 | `BackendStatusCard.jsx` | effect 생명주기 | Network 탭 canceled 요청 확인 |
| 27 | React/JS | `fetch`는 HTTP 500에서 reject되나요? | `response.ok` 처리 | `api/client.js` | Promise, fetch 사양 | 백엔드 중지 후 502 처리 경로 확인 |
| 28 | Git | Worktree에서 같은 브랜치를 동시에 checkout할 수 없는 이유는? | 실제 오류 | 04장 | HEAD/index | 오류 재현 |
| 29 | Git | `commit --amend`의 내부 동작과 push 후 amend의 문제는? | 실제 사용 | 04장 | 커밋 불변성, reflog | `git reflog`로 이전 해시 확인 |

---

## 19. 현재 제약사항 및 미검증 사항

### 19.1 확인되지 않은 기능/동작

- JPA·MyBatis의 **동일 트랜잭션 참여** (Entity/Mapper 없음)
- app Role의 실제 테이블 DML, Default Privileges의 실제 적용
- migrator의 `SET ROLE` 후 DDL 가능 / 전 DDL 불가 (접속 이력 없음)
- CONNECTION LIMIT 초과 시 동작, Hikari 풀 크기 설정의 실제 효과
- Actuator가 등록한 `DataSourceHealthIndicator` Bean 단위 테스트 (HTTP 호출로만 확인)
- `bootJar` 내부 구조(`jar tf` 미확인)
- Ubuntu 등 Linux에서의 `./gradlew` 실행 (실행 비트만 설정)
- SSH Tunnel 연결 리셋 원인
- IntelliJ Run Configuration은 사용자가 구성(설정 내용 미확인)

### 19.2 추가 검증이 필요한 설정

- `minimum-idle` 미설정 → 기본값(최대 풀과 동일)으로 항상 4개 연결 유지 여부
- `/actuator/health` 응답에 `groups`(liveness/readiness)가 노출되는 것이 의도에 맞는지
- MyBatis `No MyBatis mapper was found` 경고 — Mapper 추가 시 해소 예정
- `OdysseyApplication.java` 탭 들여쓰기 (`.editorconfig`와 불일치)

### 19.3 보안 및 권한

- 신규 LOGIN Role이 기존 DB 일부(`postgres`, `homeserver`, 기존 프로젝트 prod DB)에 CONNECT/TEMP 가능 (8.6). 데이터 접근은 불가.
- Spring Security 미적용 → 현재 환경을 외부 네트워크에 공개하면 안 됨 (백엔드·프론트 모두 `127.0.0.1` 바인딩으로 완화).
- 비밀번호는 OS 환경변수/IntelliJ 설정에 평문 저장 → 비밀 관리 방식은 운영 단계에서 결정.

### 19.4 구현하지 않은 기술

Flyway, Spring Security/JWT, Entity/Repository/Mapper, 공통 응답·예외, Bean Validation 사용 코드, 운영 프로파일/DB, Docker, Nginx, CI/CD, PWA/Web Push, 프론트 테스트, Testcontainers.

### 19.5 향후 개선 대상

- `.idea/`의 Git 관리 범위 결정 (현재 루트 `.iml`은 Gradle과 무관한 일반 모듈)
- `develop`에 `.gitignore`가 없어 브랜치 전환 시 생성물이 untracked로 보임 → `navigator` 반영 시 해소
- 사용자 디렉터리 `README.md` 끝 줄바꿈 미커밋 변경
- favicon 부재

### 19.6 Phase 02에서 결정할 사항

- Flyway 도입 시점과 migrator 연결 방식(`spring.flyway.user/password`, `init-sqls: SET ROLE odyssey_dev_owner`, `schemas: odyssey`)
- 회원 테이블 설계와 인증 방식(Spring Security 7, JWT Access/Refresh 저장 위치)
- `navigator` → `develop` 반영 방식(merge/PR)
- 기존 DB PUBLIC 권한 정리 여부
- 운영 DB(`odyssey_prod`)와 운영 Role 구성 시점
- Spring Boot 4.2 업그레이드 시점 (MyBatis Starter의 4.2 지원 이후)
