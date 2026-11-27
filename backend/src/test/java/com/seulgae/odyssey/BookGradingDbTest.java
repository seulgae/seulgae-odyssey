package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * GPT 채점 프롬프트 생성과 채점 결과 반영을 실제 DB로 확인한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookGradingService
 */
class BookGradingDbTest extends BookDbTestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** 서술형 2개가 있는 책 (1장: 서술형 2, 2장: 객관식 1) */
    private static String essayMd(String title) {
        return """
                # %s
                ## 1장
                ```question
                {"type": "essay", "question": "서술 1", "modelAnswer": "모범 1", "criteria": ["기준 A"]}
                ```
                ```question
                {"type": "essay", "question": "서술 2", "modelAnswer": "모범 2"}
                ```
                ## 2장
                ```question
                {"type": "choice", "question": "객관식", "options": ["a", "b"], "answer": 1}
                ```
                """.formatted(title);
    }

    @Test
    void promptContainsOnlyPendingEssays() {
        LoginMember me = signup("grade_a1");
        long bookId = createEssayBook(me, "채점 프롬프트");
        submit(me, questionId(bookId, 1), "{\"text\":\"내 답 하나\"}");
        submit(me, questionId(bookId, 2), "{\"text\":\"내 답 둘\"}");
        submit(me, questionId(bookId, 3), "{\"choiceNo\":1}");
        applyGrades(me, bookId, grades(questionId(bookId, 2), 70, "좋음"));

        JsonNode prompt = json(get("/api/v1/books/" + bookId + "/grading-prompt", me));

        assertThat(prompt.get("pendingCount").asInt()).isEqualTo(1);
        String text = prompt.get("prompt").asString();
        assertThat(text).contains("\"questionId\": " + questionId(bookId, 1)).contains("내 답 하나")
                .contains("모범 1").contains("기준 A")
                .doesNotContain("내 답 둘").doesNotContain("객관식");
        assertThat(json(get("/api/v1/books/" + bookId + "/grading-prompt?chapter=2", me)).get("pendingCount").asInt())
                .isZero();
    }

    @Test
    void applyGrades() {
        LoginMember me = signup("grade_b1");
        long bookId = createEssayBook(me, "채점 반영");
        long q1 = questionId(bookId, 1);
        long q2 = questionId(bookId, 2);
        submit(me, q1, "{\"text\":\"답 1\"}");
        submit(me, q2, "{\"text\":\"답 2\"}");
        String raw = "채점 결과입니다.\n```json\n{\"version\": 1, \"grades\": ["
                + "{\"questionId\": " + q1 + ", \"score\": 80, \"feedback\": \"잘함\"},"
                + "{\"questionId\": " + q2 + ", \"score\": 40, \"feedback\": \"부족\"}]}\n```";

        MvcTestResult result = applyGrades(me, bookId, raw);

        assertThat(result).hasStatusOk();
        assertThat(json(result).get("gradedCount").asInt()).isEqualTo(2);
        JsonNode questions = json(get("/api/v1/books/" + bookId + "/chapters/1", me)).get("questions");
        assertThat(questions.get(0).get("myAnswer").get("score").asInt()).isEqualTo(80);
        assertThat(questions.get(0).get("myAnswer").get("feedback").asString()).isEqualTo("잘함");
        assertThat(questions.get(0).get("myAnswer").get("correct").asBoolean()).isTrue();
        assertThat(questions.get(1).get("myAnswer").get("correct").asBoolean()).isFalse();
        assertThat(json(get("/api/v1/books/" + bookId, me)).get("pendingGradeCount").asInt()).isZero();
    }

    @Test
    void gradesRejectForeignQuestion() {
        LoginMember a = signup("grade_c1");
        LoginMember b = signup("grade_c2");
        long bookId = createEssayBook(a, "남의 답안");
        send("POST", "/api/v1/books/" + bookId + "/subscription", b, null);
        long q1 = questionId(bookId, 1);
        long q2 = questionId(bookId, 2);
        submit(a, q1, "{\"text\":\"A의 답\"}");
        submit(b, q2, "{\"text\":\"B의 답\"}");

        String raw = "{\"version\": 1, \"grades\": ["
                + "{\"questionId\": " + q1 + ", \"score\": 90, \"feedback\": \"ok\"},"
                + "{\"questionId\": " + q2 + ", \"score\": 90, \"feedback\": \"남의 것\"}]}";
        MvcTestResult result = applyGrades(a, bookId, raw);

        assertThat(result).hasStatus(400);
        assertThat(count("SELECT count(*) FROM tb_odsy_book_answer WHERE score IS NOT NULL AND question_id IN (?, ?)",
                q1, q2)).isZero();
    }

    @Test
    void gradesRejectOutOfRange() {
        LoginMember me = signup("grade_d1");
        long bookId = createEssayBook(me, "점수 범위");
        long q1 = questionId(bookId, 1);
        submit(me, q1, "{\"text\":\"답\"}");

        assertThat(applyGrades(me, bookId, grades(q1, 120, "x"))).hasStatus(400);
        assertThat(applyGrades(me, bookId, "점수는 80점입니다")).hasStatus(400);
    }

    private long createEssayBook(LoginMember as, String title) {
        MvcTestResult result = send("POST", "/api/v1/books", as, bookBody(essayMd(title), true));
        assertThat(result).hasStatus(201);
        return json(result).get("bookId").asLong();
    }

    private void submit(LoginMember as, long questionId, String body) {
        assertThat(send("PUT", "/api/v1/books/questions/" + questionId + "/answer", as, body)).hasStatusOk();
    }

    private MvcTestResult applyGrades(LoginMember as, long bookId, String raw) {
        return send("POST", "/api/v1/books/" + bookId + "/grades", as,
                "{\"rawText\":" + JSON.writeValueAsString(raw) + "}");
    }

    private static String grades(long questionId, int score, String feedback) {
        return "{\"version\": 1, \"grades\": [{\"questionId\": " + questionId + ", \"score\": " + score
                + ", \"feedback\": \"" + feedback + "\"}]}";
    }

    private long questionId(long bookId, int seq) {
        return count("SELECT question_id FROM tb_odsy_book_question WHERE book_id = ? AND seq = ?", bookId, seq);
    }
}
