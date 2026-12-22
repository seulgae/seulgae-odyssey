package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

/** 회사 지원 현황의 저장, 진행 단계, 회원 범위를 실제 PostgreSQL에서 확인한다. */
class JobApplicationFlowDbTest extends DbTestBase {
    private static final String PATH = "/api/v1/job-applications";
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
}
