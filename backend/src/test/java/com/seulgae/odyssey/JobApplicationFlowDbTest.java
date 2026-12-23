package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

/** 회사 지원 현황의 저장, 진행 단계, 회원 범위를 실제 PostgreSQL에서 확인한다. */
class JobApplicationFlowDbTest extends DbTestBase {
    private static final String PATH = "/api/v1/job-applications";
    private static final String BULK = PATH + "/bulk-posting-update";
    private static final String APPLICATION = """
            {"companyName":"  오디세이  ","positionTitle":"백엔드 개발자","channel":"채용 홈페이지",
             "postingUrl":"https://example.com/job","deadlineDate":"2027-01-10","memo":"포트폴리오 준비"}
            """;

    @Test
    void registersEditsChangesStatusAndDeletes() {
        var member = signup("job_flow_owner");
        var created = send("POST", PATH, member, APPLICATION);
        assertThat(created).hasStatus(201);
        var initial = json(created);
        String item = PATH + "/" + initial.get("id").asLong();
        assertThat(initial.get("companyName").asString()).isEqualTo("오디세이");
        assertThat(initial.get("positionTitle").asString()).isEqualTo("백엔드 개발자");
        assertThat(initial.get("status").asString()).isEqualTo("INTERESTED");
        assertThat(initial.get("appliedDate").isNull()).isTrue();
        assertThat(initial.get("deadlineDate").asString()).isEqualTo("2027-01-10");
        assertThat(initial.get("postingUrl").asString()).isEqualTo("https://example.com/job");

        var applied = send("PATCH", item + "/status", member, """
                {"status":"APPLIED"}
                """);
        assertThat(applied).hasStatusOk();
        assertThat(json(applied).get("appliedDate").asString())
                .isEqualTo(LocalDate.now(ZoneId.of("Asia/Seoul")).toString());
        assertThat(json(applied).get("memo").asString()).isEqualTo("포트폴리오 준비");

        var updated = send("PUT", item, member, """
                {"companyName":"오디세이","positionTitle":"플랫폼 개발자","status":"INTERVIEW",
                 "appliedDate":"2026-12-01","memo":"면접 일정 확인"}
                """);
        assertThat(updated).hasStatusOk();
        var listing = get(PATH, member);
        assertThat(listing).hasStatusOk();
        var saved = json(listing).get(0);
        assertThat(saved.get("positionTitle").asString()).isEqualTo("플랫폼 개발자");
        assertThat(saved.get("status").asString()).isEqualTo("INTERVIEW");
        assertThat(saved.get("appliedDate").asString()).isEqualTo("2026-12-01");
        assertThat(saved.get("memo").asString()).isEqualTo("면접 일정 확인");

        assertThat(send("DELETE", item, member, null)).hasStatus(204);
        assertThat(json(get(PATH, member)).size()).isZero();
    }

    @Test
    void requiresLoginAndScopesEveryOperationToTheOwner() {
        var owner = signup("job_private_owner");
        var other = signup("job_private_other");
        var created = send("POST", PATH, owner, APPLICATION);
        assertThat(created).hasStatus(201);
        String item = PATH + "/" + json(created).get("id").asLong();

        assertThat(mvc.get().uri(PATH)).hasStatus(401);
        assertThat(json(get(PATH, other)).size()).isZero();
        assertThat(send("PUT", item, other, APPLICATION)).hasStatus(404);
        assertThat(send("PATCH", item + "/status", other, """
                {"status":"REJECTED"}
                """)).hasStatus(404);
        assertThat(send("DELETE", item, other, null)).hasStatus(404);
        assertThat(json(get(PATH, owner)).get(0).get("status").asString()).isEqualTo("INTERESTED");
    }

    @Test
    void recordsInterviewNoShowAsItsOwnStatus() {
        var member = signup("job_no_show_owner");
        var created = send("POST", PATH, member, """
                {"companyName":"오디세이","status":"INTERVIEW","appliedDate":"2026-12-21","memo":"면접 일정"}
                """);
        assertThat(created).hasStatus(201);
        String item = PATH + "/" + json(created).get("id").asLong();
        assertThat(send("PATCH", item + "/status", member, """
                {"status":"INTERVIEW_NO_SHOW"}
                """)).hasStatusOk();
        var saved = json(get(PATH, member)).get(0);
        assertThat(saved.get("status").asString()).isEqualTo("INTERVIEW_NO_SHOW");
        assertThat(saved.get("appliedDate").asString()).isEqualTo("2026-12-21");
        assertThat(saved.get("memo").asString()).isEqualTo("면접 일정");
    }

    @Test
    void recordsAndClearsResumeViewDateWithoutChangingApplicationStatus() {
        var member = signup("job_resume_view_owner");
        var created = send("POST", PATH, member, APPLICATION);
        assertThat(created).hasStatus(201);
        assertThat(json(created).get("resumeViewedDate").isNull()).isTrue();
        long id = json(created).get("id").asLong();
        String item = PATH + "/" + id;
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        LocalDate viewed = today.minusDays(3);
        String recordView = """
                {"companyName":"오디세이","status":"APPLIED","appliedDate":"2026-12-01",
                 "resumeViewed":true,"resumeViewedDate":"%s"}
                """;
        assertThat(send("PUT", item, member, recordView.formatted(today.plusDays(1)))).hasStatus(400);
        assertThat(send("PUT", item, member, """
                {"companyName":"오디세이","resumeViewed":true}
                """)).hasStatus(400);
        assertThat(send("PUT", item, member, recordView.formatted(viewed))).hasStatusOk();
        assertThat(send("PUT", item, member, """
                {"companyName":"오디세이","status":"APPLIED","appliedDate":"2026-12-01","memo":"전화 대기"}
                """)).hasStatusOk();
        assertThat(send("POST", BULK, member, """
                {"updates":[{"id":%d,"positionTitle":"플랫폼 개발"}]}
                """.formatted(id))).hasStatus(204);
        var saved = json(get(PATH, member)).get(0);
        assertThat(saved.get("resumeViewedDate").asString()).isEqualTo(viewed.toString());
        assertThat(saved.get("status").asString()).isEqualTo("APPLIED");
        assertThat(saved.get("appliedDate").asString()).isEqualTo("2026-12-01");

        assertThat(send("PUT", item, member, """
                {"companyName":"오디세이","status":"APPLIED","appliedDate":"2026-12-01","resumeViewed":false}
                """)).hasStatusOk();
        assertThat(json(get(PATH, member)).get(0).get("resumeViewedDate").isNull()).isTrue();
    }

    @Test
    void listsLatestApplicationDatesFirstAndUndatedApplicationsLast() {
        var member = signup("job_sort_owner");
        assertThat(send("POST", PATH, member, """
                {"companyName":"최근 지원","status":"APPLIED","appliedDate":"2026-12-22"}
                """)).hasStatus(201);
        assertThat(send("POST", PATH, member, """
                {"companyName":"이전 지원","status":"APPLIED","appliedDate":"2026-11-23"}
                """)).hasStatus(201);
        assertThat(send("POST", PATH, member, """
                {"companyName":"관심 공고"}
                """)).hasStatus(201);

        var listing = get(PATH, member);
        assertThat(listing).hasStatusOk();
        var jobs = json(listing);
        assertThat(jobs.get(0).get("companyName").asString()).isEqualTo("최근 지원");
        assertThat(jobs.get(1).get("companyName").asString()).isEqualTo("이전 지원");
        assertThat(jobs.get(2).get("companyName").asString()).isEqualTo("관심 공고");
    }

    @Test
    void updatesSelectedPostingDetailsAndReplacesOnlyTheGeneratedMemo() {
        var member = signup("job_bulk_owner");
        var selected = send("POST", PATH, member, """
                {"companyName":"수정할 회사","positionTitle":"이전 직무","channel":"잡코리아",
                 "status":"APPLIED","appliedDate":"2026-12-21","postingUrl":"https://example.com/post","memo":"면접 준비"}
                """);
        assertThat(selected).hasStatus(201);
        long id = json(selected).get("id").asLong();
        var second = send("POST", PATH, member, """
                {"companyName":"두 번째 회사","status":"APPLIED","appliedDate":"2026-12-20"}
                """);
        assertThat(second).hasStatus(201);
        long secondId = json(second).get("id").asLong();
        assertThat(send("POST", PATH, member, APPLICATION)).hasStatus(201);

        assertThat(send("POST", BULK, member, """
                {"updates":[{"id":%d,"positionTitle":"플랫폼 개발","memo":"이전 AI 정리"},
                            {"id":%d,"positionTitle":"서버 개발"}]}
                """.formatted(id, secondId))).hasStatus(204);
        assertThat(send("POST", BULK, member, """
                {"updates":[{"id":%d,"deadlineDate":"2027-01-15","memo":"최신 AI 정리"}]}
                """.formatted(id))).hasStatus(204);

        var jobs = json(get(PATH, member));
        var saved = jobs.get(0);
        assertThat(saved.get("companyName").asString()).isEqualTo("수정할 회사");
        assertThat(saved.get("positionTitle").asString()).isEqualTo("플랫폼 개발");
        assertThat(saved.get("channel").asString()).isEqualTo("잡코리아");
        assertThat(saved.get("deadlineDate").asString()).isEqualTo("2027-01-15");
        assertThat(saved.get("appliedDate").asString()).isEqualTo("2026-12-21");
        assertThat(saved.get("postingUrl").asString()).isEqualTo("https://example.com/post");
        assertThat(saved.get("status").asString()).isEqualTo("APPLIED");
        assertThat(saved.get("memo").asString()).startsWith("면접 준비\n\n").contains("최신 AI 정리").doesNotContain("이전 AI 정리");
        assertThat(jobs.get(1).get("positionTitle").asString()).isEqualTo("서버 개발");
        assertThat(jobs.get(2).get("memo").asString()).isEqualTo("포트폴리오 준비");
    }

    @Test
    void rejectsBatchWithAnotherMembersRecordOrDuplicateIds() {
        var owner = signup("job_bulk_scope_owner");
        var other = signup("job_bulk_scope_other");
        long ownedId = json(send("POST", PATH, owner, APPLICATION)).get("id").asLong();
        long foreignId = json(send("POST", PATH, other, APPLICATION)).get("id").asLong();
        String request = """
                {"updates":[{"id":%d,"positionTitle":"변경"},{"id":%d,"positionTitle":"변경"}]}
                """;

        assertThat(send("POST", BULK, owner, request.formatted(ownedId, foreignId))).hasStatus(404);
        assertThat(send("POST", BULK, owner, request.formatted(ownedId, ownedId))).hasStatus(400);
        assertThat(json(get(PATH, owner)).get(0).get("positionTitle").asString()).isEqualTo("백엔드 개발자");
        assertThat(json(get(PATH, other)).get(0).get("positionTitle").asString()).isEqualTo("백엔드 개발자");
    }
}
