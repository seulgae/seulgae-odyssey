package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 채용 공고: 프롬프트 조건 저장, 붙여넣기 등록(중복 판단), 목록 필터·정렬·삭제를 실제 DB로 확인한다.
 * 테스트 데이터는 회사명 접두어 "Zp" 로 구분해 q=zp 로 조회한다.
 *
 * @author seulgae
 * @version 1.0, 10건 단위 공고 페이징 및 범위 보정 검증
 * @see com.seulgae.odyssey.posting.controller.JobPostingController
 */
class JobPostingFlowDbTest extends DbTestBase {

    static final JsonMapper JSON = JsonMapper.builder().build();
    static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Seoul"));

    static String posting(String company, String url, String extra) {
        return "{\"companyName\": \"" + company + "\", \"positionTitle\": \"백엔드 개발자\", \"postingUrl\": \"" + url + "\""
                + (extra == null || extra.isBlank() ? "" : ", " + extra) + "}";
    }

    static String raw(String... postings) {
        return "```json\n{\"version\": 1, \"postings\": [" + String.join(",", postings) + "]}\n```";
    }

    static String rawBody(String raw) {
        return "{\"rawText\":" + JSON.writeValueAsString(raw) + "}";
    }

    MvcTestResult importRaw(LoginMember as, String raw) {
        return send("POST", "/api/v1/job-postings", as, rawBody(raw));
    }

    /** 조회 달의 양쪽 경계와 마감일이 없는 공고의 제외 여부를 확인한다. */
    @Test
    void calendarDeadlinesOnlyIncludeRequestedMonth() {
        LoginMember me = signup("post_calendar");
        LocalDate start = TODAY.plusMonths(2).withDayOfMonth(1);
        LocalDate end = start.plusMonths(1);
        assertThat(importRaw(me, raw(
                posting("Zp 달력 첫날", "https://zp-calendar.example/job/1", "\"deadlineDate\": \"" + start + "\""),
                posting("Zp 달력 마지막 날", "https://zp-calendar.example/job/2", "\"deadlineDate\": \"" + end.minusDays(1) + "\""),
                posting("Zp 달력 다음 달", "https://zp-calendar.example/job/3", "\"deadlineDate\": \"" + end + "\""),
                posting("Zp 달력 마감일 없음", "https://zp-calendar.example/job/4", null)))).hasStatus(201);

        MvcTestResult response = getWithParams("/api/v1/job-postings/deadlines", me, "monthStart", start.toString());
        assertThat(response).hasStatusOk();
        List<String> calendarCompanies = new ArrayList<>();
        for (JsonNode item : json(response)) {
            String name = item.get("companyName").asString();
            if (name.startsWith("Zp 달력")) calendarCompanies.add(name);
        }
        assertThat(calendarCompanies).containsExactly("Zp 달력 첫날", "Zp 달력 마지막 날");
    }

    @Test
    void filterSavedByPrompt() {
        LoginMember me = signup("post_f1");

        MvcTestResult prompt = send("POST", "/api/v1/job-postings/prompt", me,
                "{\"keywords\": [\"Java\"], \"minRating\": 3.5, \"companyTypes\": [\"STARTUP\"], \"count\": 5}");
        JsonNode saved = json(get("/api/v1/job-postings/filter", me));

        assertThat(prompt).hasStatusOk();
        assertThat(json(prompt).get("prompt").asString()).contains("잡플래닛 평점 3.5 이상").contains("5건")
                .contains("기업 형태: 스타트업");
        assertThat(saved.get("keywords").get(0).asString()).isEqualTo("Java");
        assertThat(saved.get("minRating").decimalValue()).isEqualByComparingTo("3.5");
        assertThat(saved.get("count").asInt()).isEqualTo(5);
    }

    @Test
    void emptyFilterWhenNothingSaved() {
        LoginMember me = signup("post_f2");

        JsonNode filter = json(get("/api/v1/job-postings/filter", me));

        assertThat(filter.get("keywords").size()).isZero();
        assertThat(filter.get("count").asInt()).isEqualTo(10);
    }

    @Test
    void promptRejectsInvalidFilter() {
        LoginMember me = signup("post_f3");

        assertThat(send("POST", "/api/v1/job-postings/prompt", me, "{\"minRating\": 6}")).hasStatus(400);
        assertThat(send("POST", "/api/v1/job-postings/prompt", me, "{\"count\": 30}")).hasStatus(400);
    }

    @Test
    void promptExcludesKnownUrls() {
        LoginMember me = signup("post_f4");
        importRaw(me, raw(posting("Zp 제외", "https://zp-exclude.example/job/1", null)));

        String prompt = json(send("POST", "/api/v1/job-postings/prompt", me, "{}")).get("prompt").asString();

        assertThat(prompt).contains("- https://zp-exclude.example/job/1");
    }

    @Test
    void previewMarksDuplicateByNormalizedUrl() {
        LoginMember me = signup("post_i1");
        importRaw(me, raw(posting("Zp 원본", "https://zp-dup.example/job/1", null)));

        JsonNode preview = json(send("POST", "/api/v1/job-postings/preview", me,
                rawBody(raw(posting("Zp 원본", "HTTPS://ZP-DUP.example/job/1/?utm_source=gpt", null),
                        posting("Zp 새것", "https://zp-dup.example/job/2", null)))));

        assertThat(preview.get("rows").get(0).get("action").asString()).isEqualTo("DUPLICATE");
        assertThat(preview.get("rows").get(1).get("action").asString()).isEqualTo("NEW");
        assertThat(preview.get("newCount").asInt()).isEqualTo(1);
        assertThat(preview.get("duplicateCount").asInt()).isEqualTo(1);
    }

    @Test
    void sameUrlTwiceInOnePasteCreatesOne() {
        LoginMember me = signup("post_i2");

        MvcTestResult result = importRaw(me, raw(posting("Zp 같은", "https://zp-same.example/1", null),
                posting("Zp 같은", "https://zp-same.example/1/", null)));

        assertThat(result).hasStatus(201);
        assertThat(json(result).get("createdCount").asInt()).isEqualTo(1);
        assertThat(json(result).get("duplicateCount").asInt()).isEqualTo(1);
    }

    @Test
    void importSkipsErrorRows() {
        LoginMember me = signup("post_i3");

        MvcTestResult mixed = importRaw(me, raw(posting("Zp 하나", "https://zp-err.example/1", null),
                posting("Zp 둘", "https://zp-err.example/2", null),
                posting("Zp 셋", "ftp://zp-err.example/3", null)));
        MvcTestResult onlyErrors = importRaw(me, raw(posting("Zp 넷", "ftp://zp-err.example/4", null)));

        assertThat(json(mixed).get("createdCount").asInt()).isEqualTo(2);
        assertThat(json(mixed).get("errorCount").asInt()).isEqualTo(1);
        assertThat(onlyErrors).hasStatus(400);
    }

    @Test
    void listFiltersByRatingTypeCareerRegion() {
        LoginMember me = signup("post_l1");
        importRaw(me, raw(
                posting("Zp 알파", "https://zp-list.example/1",
                        "\"jobplanetRating\": 4.0, \"companyType\": \"STARTUP\", \"careerLevel\": \"JUNIOR\", \"location\": \"서울 강남구\""),
                posting("Zp 베타", "https://zp-list.example/2",
                        "\"jobplanetRating\": 3.0, \"companyType\": \"LARGE\", \"careerLevel\": \"SENIOR\", \"location\": \"부산\""),
                posting("Zp 감마", "https://zp-list.example/3",
                        "\"careerLevel\": \"ANY\", \"location\": \"서울 마포구\"")));

        assertThat(companies(getWithParams("/api/v1/job-postings", me, "q", "zp", "minRating", "3.5")))
                .containsExactlyInAnyOrder("Zp 알파", "Zp 감마");
        assertThat(companies(getWithParams("/api/v1/job-postings", me, "q", "zp", "companyTypes", "STARTUP")))
                .containsExactly("Zp 알파");
        assertThat(companies(getWithParams("/api/v1/job-postings", me, "q", "zp", "careerLevels", "JUNIOR")))
                .containsExactlyInAnyOrder("Zp 알파", "Zp 감마");
        assertThat(companies(getWithParams("/api/v1/job-postings", me, "q", "zp", "regions", "서울")))
                .containsExactlyInAnyOrder("Zp 알파", "Zp 감마");
    }

    @Test
    void closedHiddenByDefault() {
        LoginMember me = signup("post_l2");
        importRaw(me, raw(
                posting("Zp 마감됨", "https://zp-closed.example/1", "\"deadlineDate\": \"" + TODAY.minusDays(1) + "\""),
                posting("Zp 상시", "https://zp-closed.example/2", null)));

        assertThat(companies(getWithParams("/api/v1/job-postings", me, "q", "zp", "sort", "latest")))
                .contains("Zp 상시").doesNotContain("Zp 마감됨");
        assertThat(companies(getWithParams("/api/v1/job-postings", me, "q", "zp", "includeClosed", "true")))
                .contains("Zp 마감됨", "Zp 상시");
    }

    /** 페이지당 10건과 범위를 벗어난 페이지의 보정을 검증한다. */
    @Test
    void sortAndPaging() {
        LoginMember me = signup("post_l3");
        List<String> postings = new ArrayList<>();
        for (int i = 1; i <= 13; i++) {
            postings.add(posting("Zq 공고" + i, "https://zq-page.example/" + i,
                    "\"deadlineDate\": \"" + TODAY.plusDays(14 - i) + "\""));
        }
        importRaw(me, raw(postings.toArray(String[]::new)));

        JsonNode page0 = json(getWithParams("/api/v1/job-postings", me, "q", "zq", "sort", "deadline"));
        JsonNode page1 = json(getWithParams("/api/v1/job-postings", me, "q", "zq", "sort", "deadline", "page", "1"));
        JsonNode last = json(getWithParams("/api/v1/job-postings", me, "q", "zq", "sort", "deadline", "page", "2"));

        assertThat(page0.get("items").size()).isEqualTo(10);
        assertThat(page0.get("totalPages").asInt()).isEqualTo(2);
        assertThat(page1.get("items").size()).isEqualTo(3);
        assertThat(last.get("page").asInt()).isEqualTo(1);
        assertThat(last.get("items")).isEqualTo(page1.get("items"));
        assertThat(page0.get("items").get(0).get("companyName").asString()).isEqualTo("Zq 공고13");
    }

    @Test
    void onlyRegistrantDeletes() {
        LoginMember owner = signup("post_d1");
        LoginMember other = signup("post_d2");
        importRaw(owner, raw(posting("Zp 삭제", "https://zp-del.example/1", null)));
        long id = json(getWithParams("/api/v1/job-postings", owner, "q", "zp 삭제")).get("items").get(0).get("id").asLong();

        assertThat(send("DELETE", "/api/v1/job-postings/" + id, other, null)).hasStatus(403);
        assertThat(send("DELETE", "/api/v1/job-postings/" + id, owner, null)).hasStatus(204);
        assertThat(count("SELECT count(*) FROM tb_odsy_job_posting WHERE job_posting_id = ?", id)).isZero();
    }

    static List<String> companies(MvcTestResult result) {
        List<String> names = new ArrayList<>();
        for (JsonNode item : json(result).get("items")) {
            names.add(item.get("companyName").asString());
        }
        return names;
    }
}
