package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.incident.IncidentSamples;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 장애 과제: 출제 프롬프트 → 티켓 등록(개발 과제 생성) → 단계·보고서·힌트 → 검증(보완 → 통과) → 해설 공개.
 *
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see com.seulgae.odyssey.incident.controller.DevIncidentController
 */
class DevIncidentFlowDbTest extends DbTestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static String body(Object... nameValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < nameValues.length; i += 2) {
            map.put((String) nameValues[i], nameValues[i + 1]);
        }
        return JSON.writeValueAsString(map);
    }

    @Test
    void incidentLifecycle() {
        LoginMember me = signup("incident_me");
        LoginMember other = signup("incident_other");
        String raw = IncidentSamples.ticket(IncidentSamples.seal(IncidentSamples.ANSWER));

        var created = send("POST", "/api/v1/dev-incidents", me, body("type", "SLOW_QUERY", "difficulty", "NORMAL", "rawText", raw));
        assertThat(created).hasStatus(201);
        JsonNode incident = json(created);
        long id = incident.get("id").asLong();
        long todoId = incident.get("todoId").asLong();
        assertThat(incident.get("stage").asString()).isEqualTo("RECEIVED");
        assertThat(incident.get("hints")).isEmpty();
        assertThat(incident.get("answer").isNull()).isTrue();
        // 정답은 응답 어디에도 나오지 않는다
        assertThat(incident.toString()).doesNotContain("키셋 페이징");

        // 개발 과제(할 일)로 함께 만들어진다: 제목 앞머리, 개발 과제, 보통 난이도 = 5일
        assertThat(count("""
                SELECT count(*) FROM tb_odsy_todo WHERE todo_id = ? AND member_id = ? AND development_assignment
                  AND title = '[장애] 공지사항 목록 조회 지연 민원' AND due_date - start_date = 5
                """, todoId, me.memberId())).isEqualTo(1);

        // 출제 프롬프트에 이미 낸 과제 제목이 들어간다
        String createPrompt = json(send("POST", "/api/v1/dev-incidents/create-prompt", me,
                body("type", "N_PLUS_ONE", "difficulty", "HARD", "focus", "게시판으로"))).get("prompt").asString();
        assertThat(createPrompt).contains("N+1 조회", "어려움", "게시판으로", "공지사항 목록 조회 지연 민원");

        // 단계: 완료로는 직접 옮길 수 없다
        assertThat(send("PATCH", "/api/v1/dev-incidents/" + id + "/stage", me, body("stage", "DONE"))).hasStatus(400);
        send("PATCH", "/api/v1/dev-incidents/" + id + "/stage", me, body("stage", "ANALYZED"));

        // 힌트는 순서대로 3개까지
        for (int n = 1; n <= 3; n++) {
            JsonNode opened = json(send("POST", "/api/v1/dev-incidents/" + id + "/hints", me, null));
            assertThat(opened.get("hints")).hasSize(n);
        }
        assertThat(send("POST", "/api/v1/dev-incidents/" + id + "/hints", me, null)).hasStatus(409);

        send("PUT", "/api/v1/dev-incidents/" + id + "/report", me,
                body("symptom", "8초", "cause", "OFFSET", "fix", "키셋", "measure", " "));

        // 검증 프롬프트: 정답은 Base64 그대로, 보고서·브랜치·커밋이 들어간다
        String verifyPrompt = json(get("/api/v1/dev-incidents/" + id + "/verify-prompt", me)).get("prompt").asString();
        String sealed = Base64.getEncoder().encodeToString(
                JSON.readTree(IncidentSamples.ANSWER).toString().getBytes(StandardCharsets.UTF_8));
        assertThat(verifyPrompt).contains(sealed, "incident/20261202-notice-list", "git diff abc1234", "원인: OFFSET",
                "전후 수치: (아직 쓰지 않았다)");
        assertThat(verifyPrompt).doesNotContain("키셋 페이징 + 인덱스");

        // 보완 판정: 조치 단계로 돌아가고 해설은 닫혀 있다
        JsonNode rework = json(send("POST", "/api/v1/dev-incidents/" + id + "/verification", me,
                body("rawText", IncidentSamples.verification("REWORK"))));
        assertThat(rework.get("stage").asString()).isEqualTo("FIXED");
        assertThat(rework.get("verification").get("verdict").asString()).isEqualTo("REWORK");
        assertThat(rework.get("answer").isNull()).isTrue();

        // 통과 판정: 완료, 해설 공개, 개발 과제도 완료
        JsonNode pass = json(send("POST", "/api/v1/dev-incidents/" + id + "/verification", me,
                body("rawText", IncidentSamples.verification("PASS"))));
        assertThat(pass.get("stage").asString()).isEqualTo("DONE");
        assertThat(pass.get("answer").get("fixDirection").asString()).isEqualTo("키셋 페이징 + 인덱스");
        assertThat(pass.get("report").get("measure").isNull()).isTrue();
        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE todo_id = ? AND completed", todoId)).isEqualTo(1);
        // 완료 뒤에는 단계를 옮길 수 없다
        assertThat(send("PATCH", "/api/v1/dev-incidents/" + id + "/stage", me, body("stage", "FIXED"))).hasStatus(400);

        // 남의 과제는 보이지 않는다
        assertThat(get("/api/v1/dev-incidents/by-todo/" + todoId, other)).hasStatus(404);
        assertThat(send("POST", "/api/v1/dev-incidents/" + id + "/hints", other, null)).hasStatus(404);
        assertThat(json(get("/api/v1/dev-incidents/by-todo/" + todoId, me)).get("id").asLong()).isEqualTo(id);

        // 개발 과제를 지우면 장애 과제도 지워진다
        send("POST", "/api/v1/todos/bulk-delete", me, "{\"ids\":[" + todoId + "]}");
        assertThat(count("SELECT count(*) FROM tb_odsy_dev_incident WHERE incident_id = ?", id)).isZero();
    }

    @Test
    void incidentFromAssignmentDefinition() {
        LoginMember me = signup("incident_src");
        LoginMember other = signup("incident_src_other");
        long source = jdbc.queryForObject("""
                INSERT INTO tb_odsy_todo(member_id, title, memo, development_assignment, start_date, due_date)
                VALUES (?, '주문 목록 N+1 개선', '## 목표\n주문 상세를 반복 조회하지 않게 한다', true, current_date, current_date + 3)
                RETURNING todo_id
                """, Long.class, me.memberId());
        String raw = IncidentSamples.ticket(IncidentSamples.seal(IncidentSamples.ANSWER));

        // 출제 프롬프트에 과제 정의서가 들어간다 (없으면 자유 주제)
        String prompt = json(send("POST", "/api/v1/dev-incidents/create-prompt", me,
                body("type", "ANY", "difficulty", "EASY", "sourceTodoId", source))).get("prompt").asString();
        assertThat(prompt).contains("제목: 주문 목록 N+1 개선", "주문 상세를 반복 조회하지 않게 한다").doesNotContain("{{SOURCE}}");
        assertThat(json(send("POST", "/api/v1/dev-incidents/create-prompt", me, body("type", "ANY", "difficulty", "EASY")))
                .get("prompt").asString()).contains("자유롭게 고른다");

        // 남의 과제는 바탕이 될 수 없다
        assertThat(send("POST", "/api/v1/dev-incidents/create-prompt", other,
                body("type", "ANY", "difficulty", "EASY", "sourceTodoId", source))).hasStatus(404);

        JsonNode incident = json(send("POST", "/api/v1/dev-incidents", me,
                body("type", "ANY", "difficulty", "EASY", "rawText", raw, "sourceTodoId", source)));
        assertThat(incident.get("sourceTodoId").asLong()).isEqualTo(source);
        assertThat(incident.get("sourceTitle").asString()).isEqualTo("주문 목록 N+1 개선");

        JsonNode linked = json(get("/api/v1/dev-incidents/by-source/" + source, me));
        assertThat(linked).hasSize(1);
        assertThat(linked.get(0).get("todoId").asLong()).isEqualTo(incident.get("todoId").asLong());
        assertThat(json(get("/api/v1/dev-incidents/by-source/" + source, other))).isEmpty();

        // 장애 과제는 다시 바탕이 될 수 없다
        assertThat(send("POST", "/api/v1/dev-incidents/create-prompt", me,
                body("type", "ANY", "difficulty", "EASY", "sourceTodoId", incident.get("todoId").asLong()))).hasStatus(400);

        // 원본 과제를 지워도 장애 과제는 남고 연결만 끊긴다
        send("POST", "/api/v1/todos/bulk-delete", me, "{\"ids\":[" + source + "]}");
        entityManager.clear();
        JsonNode after = json(get("/api/v1/dev-incidents/by-todo/" + incident.get("todoId").asLong(), me));
        assertThat(after.get("sourceTodoId").isNull()).isTrue();
    }

    @Test
    void brokenTicketCreatesNothing() {
        LoginMember me = signup("incident_bad");
        var result = send("POST", "/api/v1/dev-incidents", me,
                body("type", "ANY", "difficulty", "EASY", "rawText", IncidentSamples.ticket("not base64 !!")));
        assertThat(result).hasStatus(400);
        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE member_id = ?", me.memberId())).isZero();
    }
}
