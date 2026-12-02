package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/**
 * 대시보드 할 일 집계: 일반 할 일과 개발 과제를 나누고, 보류 건수를 센다.
 *
 * @author seulgae
 * @version 1.0, 대시보드 개발 과제 분리·보류 건수
 * @see com.seulgae.odyssey.dashboard.repository.DashboardRepository
 */
class DashboardSummaryDbTest extends DbTestBase {

    private long todo(LoginMember me, String title, LocalDate due) {
        String body = due == null ? "{\"title\":\"" + title + "\"}"
                : "{\"title\":\"" + title + "\",\"dueDate\":\"" + due + "\"}";
        return json(send("POST", "/api/v1/todos", me, body)).get("id").asLong();
    }

    private void devAssignment(LoginMember me, String title, LocalDate start, LocalDate due, boolean completed) {
        jdbc.update("""
                INSERT INTO tb_odsy_todo(member_id, title, development_assignment, start_date, due_date, completed, completed_at)
                VALUES (?, ?, true, ?, ?, ?, CASE WHEN ? THEN now() END)
                """, me.memberId(), title, start, due, completed, completed);
    }

    @Test
    void separatesDevelopmentAssignmentsAndCountsHeld() {
        LoginMember me = signup("dash_split");
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        todo(me, "오늘 마감", today);
        todo(me, "기한 지남", today.minusDays(2));
        long held = todo(me, "보류할 일", null);
        long done = todo(me, "끝낸 일", null);
        send("PATCH", "/api/v1/todos/" + held + "/hold", me, "{\"held\":true,\"reason\":\"다른 작업 대기\"}");
        send("PATCH", "/api/v1/todos/" + done + "/completed", me, "{\"completed\":true}");
        entityManager.flush();
        devAssignment(me, "진행 중 과제", today.minusDays(1), today.plusDays(3), false);
        devAssignment(me, "지난 과제", today.minusDays(5), today.minusDays(1), false);
        devAssignment(me, "예정 과제", today.plusDays(2), today.plusDays(6), false);
        devAssignment(me, "끝낸 과제", today.minusDays(5), today.minusDays(2), true);

        JsonNode dashboard = json(get("/api/v1/dashboard", me));

        JsonNode todo = dashboard.get("todo");
        assertThat(todo.get("openCount").asInt()).isEqualTo(3);
        assertThat(todo.get("dueTodayCount").asInt()).isEqualTo(1);
        assertThat(todo.get("overdueCount").asInt()).isEqualTo(1);
        assertThat(todo.get("heldCount").asInt()).isEqualTo(1);
        assertThat(todo.get("completedCount").asInt()).isEqualTo(1);

        JsonNode dev = dashboard.get("devAssignment");
        assertThat(dev.get("openCount").asInt()).isEqualTo(3);
        assertThat(dev.get("inProgressCount").asInt()).isEqualTo(1);
        assertThat(dev.get("overdueCount").asInt()).isEqualTo(1);
        assertThat(dev.get("completedCount").asInt()).isEqualTo(1);

        for (JsonNode upcoming : dashboard.get("upcomingTodos")) {
            assertThat(upcoming.get("developmentAssignment").asBoolean()).isFalse();
        }
    }
}
