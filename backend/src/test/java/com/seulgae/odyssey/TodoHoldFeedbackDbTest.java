package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 할 일 보류(사유)·완료 내용·AI 피드백 프롬프트와 결과 반영을 실제 DB로 확인한다.
 *
 * @author seulgae
 * @version 1.0, 할 일 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.service.TodoFeedbackService
 */
class TodoHoldFeedbackDbTest extends DbTestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private long todo(LoginMember me, String title) {
        return json(send("POST", "/api/v1/todos", me, "{\"title\":\"" + title + "\"}")).get("id").asLong();
    }

    private MvcTestResult hold(LoginMember me, long id, String body) {
        return send("PATCH", "/api/v1/todos/" + id + "/hold", me, body);
    }

    private MvcTestResult complete(LoginMember me, long id, boolean completed) {
        return send("PATCH", "/api/v1/todos/" + id + "/completed", me, "{\"completed\":" + completed + "}");
    }

    private MvcTestResult note(LoginMember me, long id, String note) {
        return send("PUT", "/api/v1/todos/" + id + "/completion-note", me,
                "{\"note\":" + JSON.writeValueAsString(note) + "}");
    }

    @Test
    void holdNeedsReasonAndCompletingReleasesHold() {
        LoginMember me = signup("todo_h1");
        long id = todo(me, "배포 스크립트 정리");

        assertThat(hold(me, id, "{\"held\":true,\"reason\":\"  \"}")).hasStatus(400);
        JsonNode held = json(hold(me, id, "{\"held\":true,\"reason\":\"인프라 작업이랑 같이 해야 함\"}"));
        assertThat(held.get("held").asBoolean()).isTrue();
        assertThat(held.get("holdReason").asString()).isEqualTo("인프라 작업이랑 같이 해야 함");
        assertThat(held.get("heldAt").isNull()).isFalse();

        JsonNode done = json(complete(me, id, true));
        assertThat(done.get("held").asBoolean()).isFalse();
        assertThat(done.get("holdReason").isNull()).isTrue();
        assertThat(hold(me, id, "{\"held\":true,\"reason\":\"다시 보류\"}")).hasStatus(400);
    }

    @Test
    void releaseHoldClearsReasonAndOthersCannotTouch() {
        LoginMember me = signup("todo_h2");
        LoginMember other = signup("todo_h3");
        long id = todo(me, "리뷰 반영");
        hold(me, id, "{\"held\":true,\"reason\":\"리뷰어 답변 대기\"}");

        assertThat(hold(other, id, "{\"held\":false}")).hasStatus(404);
        JsonNode released = json(hold(me, id, "{\"held\":false}"));
        assertThat(released.get("held").asBoolean()).isFalse();
        assertThat(released.get("holdReason").isNull()).isTrue();
    }

    @Test
    void completionNoteOnlyForCompletedTodo() {
        LoginMember me = signup("todo_n1");
        long id = todo(me, "API 문서 작성");

        assertThat(note(me, id, "다 썼음")).hasStatus(400);
        complete(me, id, true);
        assertThat(note(me, id, "가".repeat(2001))).hasStatus(400);
        JsonNode saved = json(note(me, id, "엔드포인트 12개 정리, 예시 요청 추가"));
        assertThat(saved.get("completionNote").asString()).isEqualTo("엔드포인트 12개 정리, 예시 요청 추가");
        assertThat(json(note(me, id, "  ")).get("completionNote").isNull()).isTrue();
    }

    @Test
    void feedbackPromptHasTodaysDoneWithNotesAndHeldReasons() {
        LoginMember me = signup("todo_f1");
        long done = todo(me, "로그인 버그 수정");
        long held = todo(me, "결제 연동");
        long open = todo(me, "그냥 할 일");
        complete(me, done, true);
        note(me, done, "세션 만료 처리 누락이 원인이었음");
        hold(me, held, "{\"held\":true,\"reason\":\"PG 계약 끝나야 가능\"}");

        JsonNode prompt = json(get("/api/v1/todos/feedback-prompt", me));

        assertThat(prompt.get("completedCount").asInt()).isEqualTo(1);
        assertThat(prompt.get("heldCount").asInt()).isEqualTo(1);
        assertThat(prompt.get("prompt").asString())
                .contains("\"todoId\": " + done).contains("로그인 버그 수정").contains("세션 만료 처리 누락이 원인이었음")
                .contains("\"todoId\": " + held).contains("PG 계약 끝나야 가능")
                .doesNotContain("그냥 할 일")
                .contains(LocalDate.now(ZoneId.of("Asia/Seoul")).toString())
                .doesNotContain("ChatGPT");
        assertThat(open).isPositive();
    }

    @Test
    void feedbackPromptIsEmptyWhenNothingToReview() {
        LoginMember me = signup("todo_f2");
        todo(me, "아직 안 함");

        JsonNode prompt = json(get("/api/v1/todos/feedback-prompt", me));

        assertThat(prompt.get("completedCount").asInt()).isZero();
        assertThat(prompt.get("prompt").asString()).isEmpty();
    }

    @Test
    void applyFeedbackStoresPerTodoAndRejectsForeignTodo() {
        LoginMember me = signup("todo_f3");
        LoginMember other = signup("todo_f4");
        long mine = todo(me, "테스트 작성");
        long theirs = todo(other, "남의 할 일");
        complete(me, mine, true);

        MvcTestResult foreign = send("POST", "/api/v1/todos/feedback", me, "{\"rawText\":"
                + JSON.writeValueAsString("{\"version\":1,\"feedbacks\":[{\"todoId\":" + theirs + ",\"feedback\":\"x\"}]}")
                + "}");
        MvcTestResult ok = send("POST", "/api/v1/todos/feedback", me, "{\"rawText\":"
                + JSON.writeValueAsString("```json\n{\"version\":1,\"feedbacks\":[{\"todoId\":" + mine
                + ",\"feedback\":\"경계값 테스트도 추가해 보세요\"}]}\n```") + "}");

        assertThat(foreign).hasStatus(400);
        assertThat(ok).hasStatusOk();
        assertThat(json(ok).get("savedCount").asInt()).isEqualTo(1);
        JsonNode list = json(get("/api/v1/todos", me));
        JsonNode saved = null;
        for (JsonNode t : list) {
            if (t.get("id").asLong() == mine) {
                saved = t;
            }
        }
        assertThat(saved).isNotNull();
        assertThat(saved.get("aiFeedback").asString()).isEqualTo("경계값 테스트도 추가해 보세요");
    }
}
