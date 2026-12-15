package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/**
 * 대시보드 할 일 집계: 남은·오늘 마감·기한 지남·보류·완료 건수를 센다.
 *
 * @author seulgae
 * @version 1.1, 개발 과제 제거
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
}
