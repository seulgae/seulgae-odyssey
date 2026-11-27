# 채용 공고(공용) + 필터 기반 프롬프트 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 필터(`JobFilter`)로 GPT 웹 검색 프롬프트를 동적으로 만들고, 붙여넣은 결과로 공용 채용 공고를 쌓아, 공고에서 바로 내 회사 지원 현황에 등록(체크)한다.

**Architecture:** 새 도메인 `posting`(controller/dto/entity/repository/service+impl). 필터 모델 하나를 프롬프트 빌더(`JobPostingPromptBuilder`)와 목록 검색(JPA Specification)이 공유한다. 지원 현황(`tb_odsy_job_application`)에 `job_posting_id`를 붙여 연결하고, 체크 여부는 연결된 행의 존재로 계산한다. 프론트는 `/postings` 목록 + "GPT로 공고 찾기" 팝업 + 모바일 하단 가운데 오디세이 버튼(학습 목록 / 채용 공고 시트).

**Tech Stack:** Spring Boot 4.1 / Java 17 / JPA(Specification) / Flyway / PostgreSQL 18, React 19 / MUI 9

**Spec:** `docs/superpowers/specs/2026-11-27-job-posting-design.md`

## Global Constraints

- 패키지 `com.seulgae.odyssey.posting.{controller,dto,entity,repository,service,service.impl}`, DTO record `*DTO`, 서비스 인터페이스 + `impl/*ServiceImpl`, Javadoc 규칙(@author seulgae / @version 1.0, 채용 공고 / @param name (Type)), `gradlew javadoc` 통과.
- 마이그레이션 `V7__create_job_posting.sql` 하나. 테이블·제약 이름 `tb_odsy_*`, `fk_odsy_*`, `ck_odsy_*`, `ux_odsy_*`, `ix_odsy_*`, 한국어 COMMENT.
- `JobFilter` 값 범위: keywords·regions 각 ≤10개·각 ≤30자, minRating 0.0~5.0, minEmployees ≥0, count 1~20(기본 10), careerLevels ⊂ {NEW, JUNIOR, MID, SENIOR}, companyTypes ⊂ {LARGE, MIDSIZE, SMALL, STARTUP, PUBLIC, FOREIGN}, remoteOk boolean.
- 공고 careerLevel 값 {NEW, JUNIOR, MID, SENIOR, ANY}. 목록 경력 필터는 ANY 공고를 항상 포함. 평점·직원 수를 모르는(null) 공고는 필터에 포함.
- 프롬프트에 들어가는 사용자 입력(키워드·지역)은 줄바꿈·백틱(`)·중괄호 `{}`·`#` 제거 후 strip.
- 프롬프트 제외 목록: 최근 등록 공고 URL 최대 50개.
- URL 정규화(`url_key`): 스킴·호스트 소문자, 기본 포트 제거, fragment 제거, `utm_*`·`fbclid`·`gclid`·`ref` 파라미터 제거, 남은 파라미터 이름순, 끝 `/` 제거. http(s)만 허용.
- 목록 페이지 12건, 정렬 `deadline`(마감일 오름차순, null 뒤, id desc) | `latest`(created_at desc, id desc) | `rating`(평점 desc nulls last, id desc). 기본 `includeClosed=false`(마감일 < 오늘 제외, null 포함).
- 지원 현황 등록 상태는 INTERESTED | APPLIED만. 체크 해제는 연결 행 상태가 INTERESTED/APPLIED일 때만 삭제, 그 외 409 "진행 중인 지원은 회사 지원 현황에서 정리해 주세요."
- 화면 문구 한국어.
- DB 테스트는 `@Tag("db")` + 기존 `BookDbTestBase`와 같은 방식(공통 도우미를 `DbTestBase`로 일반화해 재사용).

## Review Focus

1. **필터가 비었을 때** 프롬프트에 "null", "0명 이상", 빈 "직무 키워드:" 줄이 생기지 않아야 한다 → Task 2 `emptyFilterRendersNoConditionLines`.
2. **키워드에 줄바꿈·```·`{`** 를 넣어도 프롬프트 출력 규칙(코드 블록·JSON 형식)이 깨지지 않아야 한다 → Task 2 `userInputCannotBreakPrompt`.
3. **같은 공고의 URL이 추적 파라미터·대소문자·끝 슬래시만 다를 때** 중복으로 걸러져야 한다 → Task 1 `UrlKeyTest`, Task 3 `previewMarksDuplicateByNormalizedUrl`.
4. **한 붙여넣기 안에 같은 공고가 두 번** 있으면 한 건만 등록돼야 한다 → Task 3 `sameUrlTwiceInOnePasteCreatesOne`.
5. **진행 중(서류 합격 이후) 지원 기록의 체크 해제**가 기록을 지우지 않아야 한다 → Task 5 `uncheckKeepsProgressedApplication`.

---

### Task 1: 스키마·엔티티·URL 정규화

**Files:**
- Create: `backend/src/main/resources/db/migration/V7__create_job_posting.sql`
- Create: `posting/entity/{JobPosting,JobSearchFilter,CareerLevel,CompanyType}.java`, `posting/repository/{JobPostingRepository,JobSearchFilterRepository}.java`, `posting/service/impl/UrlKey.java`
- Modify: `job/entity/JobApplication.java`(+ `Long jobPostingId`, `linkPosting(Long)`), `job/dto/JobApplicationViewDTO.java`(+ `Long jobPostingId`), `job/repository/JobApplicationRepository.java`
- Test: `backend/src/test/java/com/seulgae/odyssey/posting/UrlKeyTest.java`, `backend/src/test/java/com/seulgae/odyssey/JobPostingSchemaDbTest.java`; Rename `BookDbTestBase` → `DbTestBase`(Book 테스트 3개 extends 변경)

**Interfaces:**
- Produces:
  - V7: `tb_odsy_job_posting`(스펙 7장 컬럼, `url_key` unique, `career_level` CHECK 5값, `company_type` CHECK 6값, `jobplanet_rating NUMERIC(2,1) CHECK 0~5`, `employee_count CHECK >=0`, `registered_by` FK SET NULL, `ix_odsy_job_posting_created`, `ix_odsy_job_posting_deadline`), `tb_odsy_job_search_filter(member_id PK FK CASCADE, filter_json JSONB NOT NULL, created_at, updated_at)`, `ALTER TABLE tb_odsy_job_application ADD job_posting_id BIGINT REFERENCES tb_odsy_job_posting ON DELETE SET NULL`, `ux_odsy_job_application_posting UNIQUE(member_id, job_posting_id)`, `ALTER COLUMN position_title TYPE VARCHAR(200)`.
  - `enum CareerLevel { NEW, JUNIOR, MID, SENIOR, ANY }`, `enum CompanyType { LARGE, MIDSIZE, SMALL, STARTUP, PUBLIC, FOREIGN }` (각 `label()`: 신입, 1~3년, 3~5년, 5년 이상, 무관 / 대기업, 중견, 중소, 스타트업, 공기업, 외국계).
  - `JobPosting(Long registeredBy, String companyName, String positionTitle, String postingUrl, String urlKey, String source, String location, boolean remote, CareerLevel careerLevel, String employmentType, LocalDate deadlineDate, BigDecimal jobplanetRating, Integer employeeCount, CompanyType companyType, String evidenceUrl, String summary, List<String> tags)` + getters, `tagList()`, `isRegisteredBy(Long)`.
  - `JobSearchFilter(Long memberId, String filterJson)`, `change(String filterJson)` — jsonb는 `@ColumnTransformer(write="?::jsonb")`(문제집과 같은 방식).
  - `JobPostingRepository extends JpaRepository<JobPosting, Long>, JpaSpecificationExecutor<JobPosting>`: `Optional<JobPosting> findByUrlKey(String)`, `List<JobPosting> findByUrlKeyIn(Collection<String>)`, `List<String> findRecentUrls(Pageable)`(`select p.postingUrl ... order by p.createdAt desc`).
  - `JobApplicationRepository`: `List<JobApplication> findByMemberIdAndJobPostingIdIn(Long, Collection<Long>)`, `Optional<JobApplication> findByMemberIdAndJobPostingId(Long, Long)`, `List<JobApplication> findByMemberIdAndJobPostingIdIsNull(Long)`.
  - `final class UrlKey { static Optional<String> of(String url) }` — 정규화 실패(빈 값, http(s) 아님, 파싱 불가)는 empty.

- [ ] **Step 1: Write failing tests**
  - `UrlKeyTest`: `"HTTPS://Www.Saramin.co.kr/zf_user/jobs/view?rec_idx=123&utm_source=x#top"` → `"https://www.saramin.co.kr/zf_user/jobs/view?rec_idx=123"`; `"https://a.com/x/"` == `"https://a.com/x"`; 파라미터 순서 `?b=2&a=1` → `?a=1&b=2`; `"https://a.com:443/x"` → `"https://a.com/x"`; `"ftp://a.com"`, `"javascript:alert(1)"`, `""`, `null` → empty.
  - `JobPostingSchemaDbTest.jobPostingTablesOwnedWithAppDml`: V7 success, 두 새 테이블 owner `odyssey_dev_owner` + DML 권한, `tb_odsy_job_application.job_posting_id` 컬럼 존재, `position_title` 길이 200.
- [ ] **Step 2: Run** `./gradlew test --tests '*UrlKeyTest'` → FAIL(클래스 없음)
- [ ] **Step 3: Implement** 마이그레이션·엔티티·리포지토리·UrlKey, `BookDbTestBase`→`DbTestBase` 이름 변경
- [ ] **Step 4: Run** `./gradlew test javadoc` → PASS (DB 테스트는 배치 실행)
- [ ] **Step 5: Commit** `feat(posting): 채용 공고 테이블과 URL 정규화 추가`

### Task 2: 필터 모델과 프롬프트 빌더 (중심)

**Files:**
- Create: `posting/dto/JobFilterDTO.java`, `posting/service/impl/JobPostingPromptBuilder.java`, `backend/src/main/resources/prompts/job-posting.md`
- Test: `backend/src/test/java/com/seulgae/odyssey/posting/JobPostingPromptBuilderTest.java`

**Interfaces:**
- Produces:
  - `record JobFilterDTO(List<String> keywords, List<CareerLevel> careerLevels, BigDecimal minRating, Integer minEmployees, List<CompanyType> companyTypes, List<String> regions, Boolean remoteOk, Integer count)` + bean validation(`@Size(max=10)`, `@DecimalMin("0.0") @DecimalMax("5.0")`, `@Min(0)`, `@Min(1) @Max(20)`), `JobFilterDTO normalized()`(키워드·지역 정리: 위 Global 규칙 + 30자 자르기 + 빈 값·중복 제거, null 목록 → 빈 목록, count null → 10, careerLevels에서 ANY 제거), `static JobFilterDTO empty()`.
  - `@Component JobPostingPromptBuilder`: `String build(JobFilterDTO filter, LocalDate today, List<String> excludeUrls)`.
    - 템플릿 자리표시자 `{{TODAY}}`(YYYY-MM-DD), `{{COUNT}}`, `{{CONDITIONS}}`, `{{EXCLUDE_URLS}}`.
    - CONDITIONS는 조건마다 `- ` 한 줄, 고정 순서: 직무 키워드 → 경력 → 기업 형태 → 잡플래닛 평점 → 직원 수 → 근무 지역 → 재택. 빈 조건은 줄 없음. 모두 비면 `- (특별한 조건 없음: 국내 IT 개발 직군 공고)`.
    - 문장: `- 직무 키워드: Java, Spring 중 하나 이상과 관련된 공고`, `- 경력: 신입, 1~3년 (경력 무관 공고도 포함)`, `- 기업 형태: 중견, 스타트업`, `- 잡플래닛 평점 3.5 이상 (평점을 확인하지 못하면 제외하지 말고 jobplanetRating 을 비워 둔다)`, `- 직원 수 100명 이상 (확인하지 못하면 제외하지 말고 employeeCount 를 비워 둔다)`, `- 근무 지역: 서울, 경기`, `- 재택·원격 근무 가능한 공고를 우선한다`.
    - EXCLUDE_URLS: 비면 `- (없음)`, 있으면 URL 한 줄씩 `- https://...`.
  - `prompts/job-posting.md`: 역할(채용 공고 조사원), "웹 검색으로 오늘({{TODAY}}) 기준 **모집 중인** 공고만 {{COUNT}}건", 조건 섹션, 제외 목록 섹션, 출력 규칙(```json 블록 하나, 스펙 6장 형식, careerLevel·companyType 코드표, 날짜 형식, 모르는 값은 생략, 공고 원문 URL 필수, 같은 공고 중복 금지), 예시 1건.

- [ ] **Step 1: Write failing tests** (`JobPostingPromptBuilderTest`, `today = 2026-11-27`)
  - `allConditionsRendered`: 모든 필드 채운 필터 → 결과에 위 7개 문장이 모두, 그 순서로 포함; `"10건"`; `"2026-11-27"`.
  - `emptyFilterRendersNoConditionLines`: `JobFilterDTO.empty()` → `"특별한 조건 없음"` 포함, `"null"`·`"직무 키워드"`·`"명 이상"`·`"평점"` 줄 없음(조건 섹션 기준).
  - `userInputCannotBreakPrompt`: keywords `["Java\n```json", "{x}", "# 제목"]` → 결과의 조건 섹션에 "```"·"{x}"·"# 제목" 없음, "Java json"·"x"·"제목"은 있음.
  - `countDefaultsAndExcludeList`: count null → `"10건"`; excludeUrls 2개 → 두 URL이 `- ` 줄로 포함; 빈 목록 → `"- (없음)"`.
  - `normalizedTrimsAndDedupes`: keywords `[" java ", "java", "", "a".repeat(40)]` → `["java", "a"×30]`.
- [ ] **Step 2: Run** `./gradlew test --tests '*JobPostingPromptBuilderTest'` → FAIL
- [ ] **Step 3: Implement**
- [ ] **Step 4: Run** → PASS
- [ ] **Step 5: Commit** `feat(posting): 필터로 채용 공고 GPT 프롬프트 생성`

### Task 3: 필터 저장·붙여넣기 가져오기 API

**Files:**
- Create: `posting/dto/{JobPostingImportItemDTO,JobPostingPreviewDTO,JobPostingPreviewRowDTO,JobPostingImportResultDTO,PromptResultDTO,RawTextRequestDTO}.java`, `posting/service/{JobPostingService}.java`, `posting/service/impl/{JobPostingServiceImpl,JobPostingImportParser}.java`, `posting/controller/JobPostingController.java`
- Test: `backend/src/test/java/com/seulgae/odyssey/posting/JobPostingImportParserTest.java`, `backend/src/test/java/com/seulgae/odyssey/JobPostingFlowDbTest.java`

**Interfaces:**
- Consumes: Task 1 엔티티·`UrlKey`, Task 2 `JobFilterDTO`, `JobPostingPromptBuilder.build`.
- Produces:
  - `JobPostingImportParser.parse(String rawText)` → `List<ParsedPosting>` + errors (```json 블록 또는 바깥 `{}`; `postings` 배열; 항목 오류 "공고 #n: …"). 검증: companyName(필수 ≤100), positionTitle(필수 ≤200), postingUrl(필수, `UrlKey.of` 성공), source ≤50, location ≤100, careerLevel enum(없으면 ANY), companyType enum(없으면 null), jobplanetRating 0~5(소수 첫째 자리 반올림), employeeCount ≥0, deadlineDate YYYY-MM-DD, evidenceUrl http(s)|null, summary ≤2000, tags ≤10.
  - `JobPostingService`:
    - `JobFilterDTO loadFilter(Long memberId)` (없으면 `empty()`)
    - `PromptResultDTO prompt(Long memberId, JobFilterDTO filter)` → `(String prompt)`; `normalized()` 저장(upsert) 후 build(today=Asia/Seoul, exclude=최근 50 URL)
    - `JobPostingPreviewDTO preview(String rawText)` → `(List<JobPostingPreviewRowDTO> rows, List<String> errors, int newCount, int duplicateCount)`; row `(int index, String action /*NEW|DUPLICATE*/, String companyName, String positionTitle, String postingUrl, LocalDate deadlineDate)`
    - `JobPostingImportResultDTO importPostings(Long memberId, String rawText)` → `(int createdCount, int duplicateCount, int errorCount)`; 오류 행은 건너뛰고 NEW만 저장. 새 행이 0이고 오류만 있으면 `InvalidRequestException`.
  - Controller: `GET /api/v1/job-postings/filter`, `POST /api/v1/job-postings/prompt`(body JobFilterDTO, `@Valid`), `POST /api/v1/job-postings/preview`, `POST /api/v1/job-postings`(201) — body `RawTextRequestDTO(@NotBlank @Size(max=100_000) String rawText)`.

- [ ] **Step 1: Write failing tests**
  - `JobPostingImportParserTest`: `parsesJsonBlockWithChatter`(앞뒤 문장 + ```json → 2건), `missingRequiredReportsIndex`("공고 #2: companyName이 필요합니다"), `badEnumAndRange`(careerLevel "X" → 오류, rating 5.5 → 오류, rating 3.84 → 3.8), `nonHttpUrlRejected`.
  - `JobPostingFlowDbTest`:
    - `filterSavedByPrompt`: POST prompt(keywords ["Java"], minRating 3.5) → 응답 prompt에 "잡플래닛 평점 3.5 이상" → GET filter 응답 keywords ["Java"], minRating 3.5.
    - `promptExcludesKnownUrls`: 공고 1건 등록 후 prompt 응답에 그 URL 포함.
    - `previewMarksDuplicateByNormalizedUrl`: 등록된 `https://a.com/job/1` 에 대해 `HTTPS://A.com/job/1/?utm_source=gpt` → DUPLICATE.
    - `sameUrlTwiceInOnePasteCreatesOne`: 같은 URL 2건 → createdCount 1, duplicateCount 1.
    - `importSkipsErrorRows`: 유효 2 + 오류 1 → createdCount 2, errorCount 1; 오류만 → 400.
- [ ] **Step 2: Run** unit → FAIL; DB는 배치
- [ ] **Step 3: Implement**
- [ ] **Step 4: Run** `./gradlew test javadoc` → PASS
- [ ] **Step 5: Commit** `feat(posting): 프롬프트 조건 저장과 채용 공고 붙여넣기 등록`

### Task 4: 목록 검색(같은 필터)·삭제

**Files:**
- Create: `posting/dto/{JobPostingCardDTO,JobPostingPageDTO}.java`, `posting/repository/JobPostingSpecs.java`
- Modify: `JobPostingService(+Impl)`, `JobPostingController`
- Test: `JobPostingFlowDbTest` (추가)

**Interfaces:**
- Produces:
  - `JobPostingSpecs.matching(JobFilterDTO f, String q, boolean includeClosed, LocalDate today)` → `Specification<JobPosting>`: q·keywords(OR) → company/position/summary/tags 소문자 LIKE(이스케이프), careerLevels → `in(levels) or ANY`, companyTypes → in, minRating → `rating >= x or rating is null`, minEmployees → `employees >= n or employees is null`, regions(OR) → location LIKE, remoteOk true → remote = true, includeClosed false → `deadline >= today or deadline is null`.
  - `JobPostingPageDTO list(Long memberId, JobFilterDTO filter, String q, boolean includeClosed, String sort, int page)` → `(List<JobPostingCardDTO> items, int page, int totalPages, long totalElements)`; card = 공고 필드 + `boolean mine`(등록자) + `Long applicationId`(내 연결 지원 현황, 없으면 null) + `JobApplicationStatus applicationStatus`.
  - `void delete(Long memberId, Long postingId)` — 등록자만(아니면 `ForbiddenException`), 없으면 404.
  - Controller: `GET /api/v1/job-postings` — 쿼리 `q, keywords, careerLevels, minRating, minEmployees, companyTypes, regions, remoteOk, includeClosed=false, sort=deadline, page=0` (목록 파라미터는 콤마 구분 또는 반복 키); `DELETE /api/v1/job-postings/{id}`(204).

- [ ] **Step 1: Write failing tests** (`JobPostingFlowDbTest`, 테스트 데이터는 회사명 접두어 `Zp`로 구분하고 q=zp 로 조회)
  - `listFiltersByRatingTypeCareerRegion`: 4건(평점 4.0/3.0/null, STARTUP/LARGE, JUNIOR/SENIOR/ANY, 서울/부산) → minRating 3.5 → 4.0 + null만; companyTypes STARTUP; careerLevels JUNIOR → JUNIOR + ANY; regions 서울.
  - `closedHiddenByDefault`: 어제 마감 공고 → 기본 목록 제외, includeClosed=true 포함, 마감일 null은 기본 포함.
  - `sortAndPaging`: 13건 → page0 12건, totalPages 2; sort=deadline 첫 항목이 가장 이른 마감.
  - `onlyRegistrantDeletes`: 남 → 403, 등록자 → 204.
- [ ] **Step 2–4:** 위와 같은 RED → 구현 → `./gradlew test javadoc` PASS
- [ ] **Step 5: Commit** `feat(posting): 채용 공고 목록 필터·정렬·삭제`

### Task 5: 지원 현황 등록(체크)·해제

**Files:**
- Create: `posting/dto/ApplyRequestDTO.java`
- Modify: `JobPostingService(+Impl)`, `JobPostingController`, `job/service/impl/JobApplicationServiceImpl.java`(findAll·update 시 `jobPostingId` 유지, ViewDTO에 포함)
- Test: `backend/src/test/java/com/seulgae/odyssey/JobPostingApplyDbTest.java`

**Interfaces:**
- Produces:
  - `ApplyRequestDTO(@NotNull JobApplicationStatus status)` — INTERESTED/APPLIED 외 400.
  - `JobPostingCardDTO apply(Long memberId, Long postingId, JobApplicationStatus status)`: 이미 연결 있으면 409; 내 지원 현황 중 같은 `UrlKey`의 미연결 행이 있으면 그 행에 `linkPosting` + 상태 변경, 없으면 공고 값 복사로 생성(company, position, status, channel=source, postingUrl, appliedDate = APPLIED면 오늘(Asia/Seoul) 아니면 null, deadlineDate, memo=null).
  - `void unapply(Long memberId, Long postingId)`: 연결 없으면 404; 상태 INTERESTED/APPLIED면 행 삭제, 아니면 `ConflictException("진행 중인 지원은 회사 지원 현황에서 정리해 주세요.")`.
  - Controller: `POST /api/v1/job-postings/{id}/application`(200, 카드 반환), `DELETE /api/v1/job-postings/{id}/application`(204).

- [ ] **Step 1: Write failing tests** (`JobPostingApplyDbTest`)
  - `applyCreatesLinkedApplication`: APPLIED → `/job-applications` 목록에 회사·포지션·링크·마감·channel=source, appliedDate=오늘, jobPostingId; 목록 카드 applicationId·applicationStatus 채워짐; 다시 apply → 409.
  - `applyLinksExistingManualRowWithSameUrl`: 수동 지원 현황(링크 `https://a.com/j/1/`) → 공고(`https://a.com/j/1`) apply → 행 수 그대로 1, jobPostingId 연결.
  - `uncheckDeletesEarlyStage`: INTERESTED → unapply 204 → 행 0, 카드 applicationId null.
  - `uncheckKeepsProgressedApplication`: apply 후 상태 DOCUMENT_PASSED로 변경 → unapply 409, 행 유지.
  - `deletingApplicationUnchecks`: `/job-applications/{id}` DELETE → 카드 applicationId null.
  - `deletingPostingKeepsApplication`: 등록자가 공고 삭제 → 내 지원 현황 행 유지, jobPostingId null.
  - `otherMembersDoNotSeeMyCheck`: A apply → B 목록 카드 applicationId null.
  - `applyRejectsOtherStatus`: status OFFER → 400.
- [ ] **Step 2–4:** RED → 구현 → `./gradlew test javadoc` PASS, DB 배치 실행(`dbTest` 전체 통과)
- [ ] **Step 5: Commit** `feat(posting): 채용 공고에서 회사 지원 현황 등록·해제`

### Task 6: 프론트 — 내비게이션(가운데 오디세이 버튼)

**Files:**
- Modify: `frontend/src/components/layout/navItems.js`, `frontend/src/components/layout/MobileNav.jsx`, `frontend/src/app/App.jsx`
- Create: `frontend/src/components/layout/ExploreSheet.jsx`

**Interfaces:**
- Produces:
  - navItems: 데스크톱 기록 그룹 = 해야 할 일 · 학습 목록 · 학습 진도 · 채용 공고(`/postings`, `CampaignOutlined`) · 회사 지원 현황. `mobileItems` = 홈 · 할 일 · `{ center: true }` · 학습 · 지원. `exploreItems` = 학습 목록(`/books`) · 채용 공고(`/postings`).
  - MobileNav: 가운데 칸은 지름 56px 원형 버튼(위로 12px 띄움, `/icons/icon.svg` 이미지, aria-label "탐색"), 현재 경로가 exploreItems 중 하나면 테두리 강조. 누르면 `ExploreSheet` 열림.
  - `ExploreSheet({ open, onClose })`: MUI `Drawer anchor="bottom"`, 두 큰 항목(아이콘·제목·한 줄 설명: "GPT로 만든 문제집 풀기" / "조건에 맞는 공고 모아 보기"), 누르면 이동 후 닫힘.
  - 라우트 `postings` → `JobPostingsPage`(Task 7, 이 Task에서는 자리만).
- [ ] **Step 1: Implement**
- [ ] **Step 2: Verify** `npm run lint && npm run build` PASS; 브라우저 375px: 하단 5칸, 가운데 원형 오디세이 버튼, 누르면 시트 → 각 항목 이동; 데스크톱 사이드바 순서
- [ ] **Step 3: Commit** `feat(frontend): 모바일 하단 가운데 오디세이 버튼과 탐색 시트`

### Task 7: 프론트 — 채용 공고 목록·필터·GPT 찾기·등록 체크

**Files:**
- Create: `frontend/src/pages/JobPostingsPage.jsx`, `frontend/src/features/posting/{JobFilterForm.jsx,JobPostingCard.jsx,FindPostingsDialog.jsx,postingMeta.js}`
- Modify: `frontend/src/api/odyssey.js`, `frontend/src/features/job/JobCard.jsx`(jobPostingId 있으면 "공고" 칩), `frontend/src/features/job/JobFormDialog.jsx`(삭제 확인 문구는 그대로)

**Interfaces:**
- Consumes: Task 3·4·5 API.
- Produces:
  - api: `fetchJobPostings(params)`, `fetchJobFilter()`, `createJobPrompt(filter)`, `previewJobPostings(rawText)`, `importJobPostings(rawText)`, `deleteJobPosting(id)`, `applyJobPosting(id, status)`, `unapplyJobPosting(id)`.
  - `postingMeta.js`: `CAREER_LEVEL`, `COMPANY_TYPE` 라벨, `filterToParams(filter)` / `paramsToFilter(searchParams)`.
  - `<JobFilterForm value onChange showCount />`: 키워드·지역은 입력 후 Enter로 칩 추가(최대 10), 경력·기업 형태는 토글 칩(복수), 평점 Select(없음/3.0/3.5/4.0/4.5), 최소 직원 수 Select(없음/10/50/100/300/1000), 재택 Switch, (showCount일 때) 건수 1~20.
  - `FindPostingsDialog`: ① `JobFilterForm`(초기값 = `fetchJobFilter()`) + [프롬프트 만들기·복사] ② 결과 붙여넣기 → 미리보기 표(신규/중복, 오류 목록) → [신규 n건 등록] → 목록 새로고침.
  - `JobPostingsPage` `/postings`: 상단 검색 + [필터] 버튼(적용된 조건 칩 요약, Drawer에 `JobFilterForm showCount={false}`) + 마감 지난 공고 Switch + 정렬 Select + [GPT로 공고 찾기]; 카드 그리드(xs 1열, md 2열); `Pagination`; 상태는 URL 쿼리.
  - `JobPostingCard`: 회사·포지션, 기업 형태·직원 수·평점 칩("GPT 조사" 툴팁 + evidenceUrl), 지역·경력·마감 D-day, 요약 2줄, 태그, [원문 보기](새 탭 noopener), 등록 버튼: 미등록 → 메뉴(관심 / 지원 완료) → 체크; 등록됨 → "✓ 지원 현황에 있음 (상태)" + 해제(확인, 409면 안내 표시); 내가 등록한 공고면 삭제 메뉴.
- [ ] **Step 1: Implement**
- [ ] **Step 2: Verify** `npm run lint && npm run build` PASS; 브라우저: 필터 입력 → 프롬프트 복사 내용에 조건 반영 → 샘플 결과 붙여넣기 → 미리보기(신규·중복) → 등록 → 목록 필터·정렬 → 관심 등록 체크 → 회사 지원 현황에 "공고" 항목 → 체크 해제
- [ ] **Step 3: Commit** `feat(frontend): 채용 공고 목록·필터·GPT 찾기·지원 현황 등록`

### Task 8: 마무리

- [ ] **Step 1:** `./gradlew test dbTest javadoc`, `npm run lint && npm run build` 전부 PASS
- [ ] **Step 2:** 작업 기록 `docs/worklog/2026-11-27-13-job-posting.md`(요청 / 바뀐 동작 / 구현 / 왜 이렇게 했나 / 확인 / 개념 복습)
- [ ] **Step 3: Commit** `docs(worklog): 채용 공고 작업 기록 추가`
