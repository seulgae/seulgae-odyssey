package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 문제집 오답 노트: 틀린 문제 모으기, 노트 쓰기, AI 보완 프롬프트·저장, 다시 풀어 맞힘, 구독 취소 시 삭제.
 * 샘플 책: 1번 객관식(정답 2), 2번 서술형, 3번 객관식(정답 1).
 *
 * @author seulgae
 * @version 1.0, 문제집 오답 노트
 * @see com.seulgae.odyssey.book.controller.BookWrongNoteController
 */
class BookWrongNoteDbTest extends DbTestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private long questionId(long bookId, int seq) {
        return count("SELECT question_id FROM tb_odsy_book_question WHERE book_id = ? AND seq = ?", bookId, seq);
    }

    private void submit(LoginMember as, long questionId, String body) {
        assertThat(send("PUT", "/api/v1/books/questions/" + questionId + "/answer", as, body)).hasStatusOk();
    }

    private static String raw(String text) {
        return "{\"rawText\":" + JSON.writeValueAsString(text) + "}";
    }

    @Test
    void wrongNoteLifecycle() {
        LoginMember me = signup("wrong_me");
        LoginMember other = signup("wrong_other");
        long bookId = createBook(me, "오답 책", "LEARNING", true);
        long q1 = questionId(bookId, 1);
        long q2 = questionId(bookId, 2);
        long q3 = questionId(bookId, 3);
        String base = "/api/v1/books/" + bookId + "/wrong-notes";

        submit(me, q1, "{\"choiceNo\":3}");
        submit(me, q2, "{\"text\":\"잘 모르겠음\"}");
        submit(me, q3, "{\"choiceNo\":1}");
        send("POST", "/api/v1/books/" + bookId + "/memos", me,
                "{\"content\":\"보기 3이 왜 틀렸지\",\"chapterSeq\":1,\"questionId\":" + q1 + "}");

        // 서술형은 채점 전에는 오답이 아니다
        JsonNode view = json(get(base, me));
        assertThat(view.get("wrongCount").asInt()).isEqualTo(1);
        assertThat(view.get("items").get(0).get("questionId").asLong()).isEqualTo(q1);
        assertThat(view.get("items").get(0).get("myChoiceNo").asInt()).isEqualTo(3);
        assertThat(view.get("items").get(0).get("answerNo").asInt()).isEqualTo(2);
        assertThat(view.get("memos")).hasSize(1);

        // 서술형 40점 → 오답에 들어온다
        send("POST", "/api/v1/books/" + bookId + "/grades", me, raw(
                "{\"version\": 1, \"grades\": [{\"questionId\": " + q2 + ", \"score\": 40, \"feedback\": \"핵심 누락\"}]}"));
        view = json(get(base, me));
        assertThat(view.get("wrongCount").asInt()).isEqualTo(2);
        assertThat(view.get("pendingSupplementCount").asInt()).isEqualTo(2);

        // 노트 쓰기 (맞힌 문제에는 못 쓴다)
        view = json(send("PUT", base + "/" + q1, me, "{\"note\":\"정답은 2번, 개념 혼동\"}"));
        assertThat(view.get("items").get(0).get("note").asString()).isEqualTo("정답은 2번, 개념 혼동");
        assertThat(send("PUT", base + "/" + q3, me, "{\"note\":\"x\"}")).hasStatus(404);

        // AI 보완 프롬프트: 문제·내 답·정답·노트·관련 메모가 들어간다
        String prompt = json(get(base + "/supplement-prompt", me)).get("prompt").asString();
        assertThat(prompt).contains("\"questionId\": " + q1, "내 답: 3번", "정답: 2번", "정답은 2번, 개념 혼동",
                "관련 메모: 보기 3이 왜 틀렸지", "\"questionId\": " + q2, "점수: 40점", "핵심 누락", "(아직 안 씀)");

        // 오답이 아닌 문제가 섞이면 아무것도 저장하지 않는다
        assertThat(send("POST", base + "/supplement", me, raw("{\"version\":1,\"supplements\":["
                + "{\"questionId\":" + q1 + ",\"supplement\":\"보완1\"},{\"questionId\":" + q3 + ",\"supplement\":\"x\"}]}")))
                .hasStatus(400);
        assertThat(count("SELECT count(*) FROM tb_odsy_book_wrong_note WHERE ai_supplement IS NOT NULL")).isZero();

        assertThat(json(send("POST", base + "/supplement", me, raw("```json\n{\"version\":1,\"supplements\":["
                + "{\"questionId\":" + q1 + ",\"supplement\":\"보완1\"},{\"questionId\":" + q2 + ",\"supplement\":\"보완2\"}]}\n```")))
                .get("savedCount").asInt()).isEqualTo(2);
        view = json(get(base, me));
        assertThat(view.get("pendingSupplementCount").asInt()).isZero();
        assertThat(view.get("items").get(1).get("aiSupplement").asString()).isEqualTo("보완2");
        assertThat(json(get(base + "/supplement-prompt", me)).get("itemCount").asInt()).isZero();
        assertThat(json(get(base + "/supplement-prompt?all=true", me)).get("itemCount").asInt()).isEqualTo(2);

        // 보완 뒤 노트를 고치면 다시 보완 대상
        send("PUT", base + "/" + q1, me, "{\"note\":\"고친 노트\"}");
        assertThat(json(get(base, me)).get("pendingSupplementCount").asInt()).isEqualTo(1);

        // 다시 풀어 맞히면 노트는 "맞힘" 으로 남고 틀린 수에서 빠진다
        submit(me, q1, "{\"choiceNo\":2}");
        view = json(get(base, me));
        assertThat(view.get("wrongCount").asInt()).isEqualTo(1);
        assertThat(view.get("items").get(0).get("resolved").asBoolean()).isTrue();

        // 구독하지 않은 사람은 볼 수 없다
        assertThat(get(base, other)).hasStatus(403);

        // 구독 취소하면 오답 노트도 지워진다
        send("DELETE", "/api/v1/books/" + bookId + "/subscription", me, null);
        assertThat(count("SELECT count(*) FROM tb_odsy_book_wrong_note WHERE member_id = ?", me.memberId())).isZero();
    }
}
