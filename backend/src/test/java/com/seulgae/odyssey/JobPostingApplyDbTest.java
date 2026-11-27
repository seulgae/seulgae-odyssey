package com.seulgae.odyssey;

import static com.seulgae.odyssey.JobPostingFlowDbTest.TODAY;
import static com.seulgae.odyssey.JobPostingFlowDbTest.posting;
import static com.seulgae.odyssey.JobPostingFlowDbTest.raw;
import static com.seulgae.odyssey.JobPostingFlowDbTest.rawBody;
import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;

/**
 * 채용 공고에서 회사 지원 현황 등록(체크)·해제를 실제 DB로 확인한다.
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.service.JobPostingService
 */
class JobPostingApplyDbTest extends DbTestBase {

    private long createPosting(LoginMember as, String company, String url, String extra) {
        assertThat(send("POST", "/api/v1/job-postings", as, rawBody(raw(posting(company, url, extra))))).hasStatus(201);
        return card(as, company).get("id").asLong();
    }

    private JsonNode card(LoginMember as, String company) {
        for (JsonNode item : json(getWithParams("/api/v1/job-postings", as, "q", company, "includeClosed", "true"))
                .get("items")) {
            if (item.get("companyName").asString().equals(company)) {
                return item;
            }
        }
        throw new AssertionError("공고 없음: " + company);
    }

    private JsonNode myApplication(LoginMember as, String company) {
        for (JsonNode job : json(get("/api/v1/job-applications", as))) {
            if (job.get("companyName").asString().equals(company)) {
                return job;
            }
        }
        return null;
    }

    private MvcTestResult apply(LoginMember as, long postingId, String status) {
        return send("POST", "/api/v1/job-postings/" + postingId + "/application", as, "{\"status\":\"" + status + "\"}");
    }

    @Test
    void applyCreatesLinkedApplication() {
        LoginMember me = signup("apply_a1");
        long id = createPosting(me, "Zr 등록", "https://zr-apply.example/1",
                "\"source\": \"원티드\", \"deadlineDate\": \"" + TODAY.plusDays(10) + "\"");

        MvcTestResult result = apply(me, id, "APPLIED");

        assertThat(result).hasStatusOk();
        assertThat(json(result).get("applicationStatus").asString()).isEqualTo("APPLIED");
        JsonNode job = myApplication(me, "Zr 등록");
        assertThat(job.get("positionTitle").asString()).isEqualTo("백엔드 개발자");
        assertThat(job.get("postingUrl").asString()).isEqualTo("https://zr-apply.example/1");
        assertThat(job.get("channel").asString()).isEqualTo("원티드");
        assertThat(job.get("deadlineDate").asString()).isEqualTo(TODAY.plusDays(10).toString());
        assertThat(job.get("appliedDate").asString()).isEqualTo(TODAY.toString());
        assertThat(job.get("jobPostingId").asLong()).isEqualTo(id);
        assertThat(card(me, "Zr 등록").get("applicationId").asLong()).isEqualTo(job.get("id").asLong());
        assertThat(apply(me, id, "INTERESTED")).hasStatus(409);
    }

    @Test
    void applyLinksExistingManualRowWithSameUrl() {
        LoginMember me = signup("apply_a2");
        assertThat(send("POST", "/api/v1/job-applications", me,
                "{\"companyName\":\"Zr 수동\",\"postingUrl\":\"https://zr-manual.example/j/1/\",\"status\":\"INTERESTED\"}"))
                .hasStatus(201);
        long id = createPosting(me, "Zr 수동", "https://zr-manual.example/j/1", null);

        apply(me, id, "APPLIED");

        assertThat(count("SELECT count(*) FROM tb_odsy_job_application WHERE member_id = ?", me.memberId())).isEqualTo(1);
        assertThat(myApplication(me, "Zr 수동").get("jobPostingId").asLong()).isEqualTo(id);
        assertThat(myApplication(me, "Zr 수동").get("status").asString()).isEqualTo("APPLIED");
    }

    @Test
    void linkingKeepsProgressedStatusAndUncheckOnlyUnlinks() {
        LoginMember me = signup("apply_a3");
        assertThat(send("POST", "/api/v1/job-applications", me,
                "{\"companyName\":\"Zr 면접중\",\"postingUrl\":\"https://zr-progressed.example/j/9\","
                        + "\"status\":\"INTERVIEW\",\"memo\":\"2차 면접 준비\"}")).hasStatus(201);
        long id = createPosting(me, "Zr 면접중", "https://zr-progressed.example/j/9", null);

        MvcTestResult applied = apply(me, id, "INTERESTED");

        assertThat(json(applied).get("applicationStatus").asString()).isEqualTo("INTERVIEW");
        assertThat(myApplication(me, "Zr 면접중").get("status").asString()).isEqualTo("INTERVIEW");
        assertThat(send("DELETE", "/api/v1/job-postings/" + id + "/application", me, null)).hasStatus(204);
        JsonNode kept = myApplication(me, "Zr 면접중");
        assertThat(kept).isNotNull();
        assertThat(kept.get("memo").asString()).isEqualTo("2차 면접 준비");
        assertThat(kept.get("jobPostingId").isNull()).isTrue();
    }

    @Test
    void uncheckLinkedManualRowUnlinksOnly() {
        LoginMember me = signup("apply_a4");
        assertThat(send("POST", "/api/v1/job-applications", me,
                "{\"companyName\":\"Zr 내기록\",\"postingUrl\":\"https://zr-mine.example/j/1\","
                        + "\"status\":\"INTERESTED\",\"memo\":\"직접 적은 메모\"}")).hasStatus(201);
        long id = createPosting(me, "Zr 내기록", "https://zr-mine.example/j/1", null);
        apply(me, id, "APPLIED");

        assertThat(send("DELETE", "/api/v1/job-postings/" + id + "/application", me, null)).hasStatus(204);

        JsonNode kept = myApplication(me, "Zr 내기록");
        assertThat(kept).isNotNull();
        assertThat(kept.get("memo").asString()).isEqualTo("직접 적은 메모");
        assertThat(card(me, "Zr 내기록").get("applicationId").isNull()).isTrue();
    }

    @Test
    void uncheckDeletesEarlyStage() {
        LoginMember me = signup("apply_b1");
        long id = createPosting(me, "Zr 해제", "https://zr-uncheck.example/1", null);
        apply(me, id, "INTERESTED");

        assertThat(send("DELETE", "/api/v1/job-postings/" + id + "/application", me, null)).hasStatus(204);

        assertThat(myApplication(me, "Zr 해제")).isNull();
        assertThat(card(me, "Zr 해제").get("applicationId").isNull()).isTrue();
    }

    @Test
    void uncheckKeepsProgressedApplication() {
        LoginMember me = signup("apply_b2");
        long id = createPosting(me, "Zr 진행", "https://zr-progress.example/1", null);
        apply(me, id, "APPLIED");
        long jobId = myApplication(me, "Zr 진행").get("id").asLong();
        assertThat(send("PATCH", "/api/v1/job-applications/" + jobId + "/status", me,
                "{\"status\":\"DOCUMENT_PASSED\"}")).hasStatusOk();

        MvcTestResult result = send("DELETE", "/api/v1/job-postings/" + id + "/application", me, null);

        assertThat(result).hasStatus(409);
        assertThat(myApplication(me, "Zr 진행")).isNotNull();
    }

    @Test
    void deletingApplicationUnchecks() {
        LoginMember me = signup("apply_c1");
        long id = createPosting(me, "Zr 지원삭제", "https://zr-appdel.example/1", null);
        apply(me, id, "INTERESTED");
        long jobId = myApplication(me, "Zr 지원삭제").get("id").asLong();

        assertThat(send("DELETE", "/api/v1/job-applications/" + jobId, me, null)).hasStatus(204);

        assertThat(card(me, "Zr 지원삭제").get("applicationId").isNull()).isTrue();
    }

    @Test
    void deletingPostingKeepsApplication() {
        LoginMember me = signup("apply_c2");
        long id = createPosting(me, "Zr 공고삭제", "https://zr-postdel.example/1", null);
        apply(me, id, "APPLIED");

        assertThat(send("DELETE", "/api/v1/job-postings/" + id, me, null)).hasStatus(204);

        JsonNode job = myApplication(me, "Zr 공고삭제");
        assertThat(job).isNotNull();
        assertThat(job.get("jobPostingId").isNull()).isTrue();
    }

    @Test
    void otherMembersDoNotSeeMyCheck() {
        LoginMember a = signup("apply_d1");
        LoginMember b = signup("apply_d2");
        long id = createPosting(a, "Zr 남의체크", "https://zr-other.example/1", null);
        apply(a, id, "APPLIED");

        assertThat(card(b, "Zr 남의체크").get("applicationId").isNull()).isTrue();
        assertThat(card(a, "Zr 남의체크").get("applicationId").isNull()).isFalse();
    }

    @Test
    void applyRejectsOtherStatus() {
        LoginMember me = signup("apply_d3");
        long id = createPosting(me, "Zr 상태", "https://zr-status.example/1", null);

        assertThat(apply(me, id, "OFFER")).hasStatus(400);
        assertThat(apply(me, 999_999_999L, "APPLIED")).hasStatus(404);
    }
}
