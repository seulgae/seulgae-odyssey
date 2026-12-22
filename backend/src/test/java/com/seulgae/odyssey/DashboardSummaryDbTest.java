package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/**
 * 대시보드의 할 일과 지원 현황 요약을 확인한다.
 *
 * @author seulgae
 * @version 1.2, 회사 지원 현황의 집계와 최근 내역 추가
 * @see com.seulgae.odyssey.dashboard.repository.DashboardRepository
 */
class DashboardSummaryDbTest extends DbTestBase {

    private long todo(LoginMember me, String title, LocalDate due) {
        String body = due == null ? "{\"title\":\"" + title + "\"}"
                : "{\"title\":\"" + title + "\",\"dueDate\":\"" + due + "\"}";
        return json(send("POST", "/api/v1/todos", me, body)).get("id").asLong();
    }

    @Test
    void countsTodosAndHeld() {
        LoginMember me = signup("dash_split");
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        todo(me, "오늘 마감", today);
        todo(me, "기한 지남", today.minusDays(2));
        long held = todo(me, "보류할 일", null);
        long done = todo(me, "끝낸 일", null);
        send("PATCH", "/api/v1/todos/" + held + "/hold", me, "{\"held\":true,\"reason\":\"다른 작업 대기\"}");
        send("PATCH", "/api/v1/todos/" + done + "/completed", me, "{\"completed\":true}");
        entityManager.flush();

        JsonNode dashboard = json(get("/api/v1/dashboard", me));

        JsonNode todo = dashboard.get("todo");
        assertThat(todo.get("openCount").asInt()).isEqualTo(3);
        assertThat(todo.get("dueTodayCount").asInt()).isEqualTo(1);
        assertThat(todo.get("overdueCount").asInt()).isEqualTo(1);
        assertThat(todo.get("heldCount").asInt()).isEqualTo(1);
        assertThat(todo.get("completedCount").asInt()).isEqualTo(1);

        assertThat(dashboard.has("devAssignment")).isFalse();
        assertThat(dashboard.get("upcomingTodos").size()).isEqualTo(3);
    }

    @Test
    void countsOnlyMyApplicationsAndShowsFiveMostRecentlyUpdated() {
        LoginMember member = signup("dash_jobs_owner");
        LoginMember other = signup("dash_jobs_other");
        String path = "/api/v1/job-applications";
        for (int number = 1; number <= 6; number++) {
            assertThat(send("POST", path, member, """
                    {"companyName":"회사 %d","status":"%s"}
                    """.formatted(number, number == 6 ? "INTERVIEW" : "APPLIED"))).hasStatus(201);
        }
        assertThat(send("POST", path, other, """
                {"companyName":"다른 회원의 회사","status":"INTERVIEW"}
                """)).hasStatus(201);

        JsonNode dashboard = json(get("/api/v1/dashboard", member));
        JsonNode counts = dashboard.get("jobStatusCounts");
        assertThat(counts.get("APPLIED").asInt()).isEqualTo(5);
        assertThat(counts.get("INTERVIEW").asInt()).isEqualTo(1);
        JsonNode recent = dashboard.get("recentJobApplications");
        assertThat(recent.size()).isEqualTo(5);
        assertThat(recent.get(0).get("companyName").asString()).isEqualTo("회사 6");
        assertThat(recent.get(4).get("companyName").asString()).isEqualTo("회사 2");
    }
}
