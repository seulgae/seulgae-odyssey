package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 플래너의 계층과 할 일 연결이 회원 단위로 제한되는지 확인한다.
 * @author seulgae
 * @version 1.0, 플래너 등록과 연결 통합 테스트 추가
 * @see com.seulgae.odyssey.planner.PlannerController
 */
class PlannerFlowDbTest extends DbTestBase {
    /** 자신의 할 일만 연결할 수 있고 할 일 삭제 시 연결도 제거되는지 검증한다. */
    @Test
    void linksOnlyOwnedTodoAndRemovesLinkOnTodoDeletion() {
        var member = signup("plan_owner");
        var other = signup("plan_other");
        String path = "/api/v1/planner";
        assertThat(send("POST", path, member, """
            {"title":"월간 목표","dueDate":"2027-01-31"}
            """)).hasStatus(201);
        long month = json(get(path, member)).get("plans").get(0).get("id").asLong();
        String weekly = """
            {"title":"주간 과제","dueDate":"2027-01-28","parentId":%d}
            """.formatted(month);
        assertThat(send("POST", path, other, weekly)).hasStatus(404);
        assertThat(send("POST", path, member, weekly)).hasStatus(201);
        long week = json(get(path, member)).get("plans").get(0).get("id").asLong();
        var task = send("POST", "/api/v1/todos", member, "{\"title\":\"기존 할 일\"}");
        assertThat(task).hasStatus(201);
        long todo = json(task).get("id").asLong();
        String link = path + "/" + week + "/todos/" + todo;
        assertThat(send("PUT", link, other, "{}")).hasStatus(404);
        assertThat(send("PUT", link, member, "{}")).hasStatus(204);
        assertThat(json(get(path, member)).get("links").get(0).get("todoId").asLong()).isEqualTo(todo);
        assertThat(send("DELETE", "/api/v1/todos/" + todo, member, null)).hasStatus(204);
        entityManager.flush();
        assertThat(json(get(path, member)).get("links").size()).isZero();
    }
}
