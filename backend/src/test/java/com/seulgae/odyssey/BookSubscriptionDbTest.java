package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;

/**
 * 문제집 구독·답 제출과 학습 진도 연동을 실제 DB로 확인한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 등록 순서와 독립된 학습 진도 구독 순서 검증
 * @see com.seulgae.odyssey.book.service.BookSubscriptionService
 */
class BookSubscriptionDbTest extends DbTestBase {

    @Test
    void subscribeCreatesStudy() {
        LoginMember me = signup("sub_a1");
        long bookId = createBook(me, "구독 테스트", "LEARNING", false);

        MvcTestResult result = send("POST", "/api/v1/books/" + bookId + "/subscription", me, null);

        assertThat(result).hasStatusOk();
        assertThat(json(result).get("subscribed").asBoolean()).isTrue();
        assertThat(json(result).get("subscriberCount").asInt()).isEqualTo(1);
        JsonNode study = linkedStudy(me, bookId);
        assertThat(study.get("title").asString()).isEqualTo("구독 테스트");
        assertThat(study.get("unit").asString()).isEqualTo("문제");
        assertThat(study.get("totalAmount").asInt()).isEqualTo(3);
        assertThat(study.get("currentAmount").asInt()).isZero();
        assertThat(send("POST", "/api/v1/books/" + bookId + "/subscription", me, null)).hasStatus(409);
    }

    /** 문제집 등록 순서와 상관없이 먼저 구독한 항목이 앞에 표시되는지 검증한다. */
    @Test
    void studiesUseSubscriptionOrderEvenAfterUpdates() {
        LoginMember me = signup("sub_order");
        long second = createBook(me, "두 번째 구독", "LEARNING", false);
        long first = createBook(me, "첫 번째 구독", "LEARNING", false);
        assertThat(send("POST", "/api/v1/books/" + first + "/subscription", me, null)).hasStatusOk();
        assertThat(send("POST", "/api/v1/books/" + second + "/subscription", me, null)).hasStatusOk();
        entityManager.flush();
        jdbc.update("UPDATE tb_odsy_study SET updated_at = now() + interval '1 day' WHERE study_id = ?",
                linkedStudy(me, second).get("id").asLong());
        entityManager.clear();

        JsonNode studies = json(get("/api/v1/studies", me));
        assertThat(studies.get(0).get("bookId").asLong()).isEqualTo(first);
        assertThat(studies.get(1).get("bookId").asLong()).isEqualTo(second);
    }

    @Test
    void createWithSubscribe() {
        LoginMember me = signup("sub_a2");

        long bookId = createBook(me, "바로 구독", "LEARNING", true);

        assertThat(json(get("/api/v1/books/" + bookId, me)).get("subscribed").asBoolean()).isTrue();
        assertThat(linkedStudy(me, bookId)).isNotNull();
    }

    @Test
    void submitUpdatesProgressOnce() {
        LoginMember me = signup("sub_b1");
        long bookId = createBook(me, "제출 테스트", "LEARNING", true);
        long choiceId = questionId(bookId, 1);

        MvcTestResult right = answer(me, choiceId, "{\"choiceNo\":2}");
        assertThat(right).hasStatusOk();
        assertThat(json(right).get("correct").asBoolean()).isTrue();
        assertThat(linkedStudy(me, bookId).get("currentAmount").asInt()).isEqualTo(1);

        MvcTestResult wrong = answer(me, choiceId, "{\"choiceNo\":1}");
        assertThat(json(wrong).get("correct").asBoolean()).isFalse();
        assertThat(linkedStudy(me, bookId).get("currentAmount").asInt()).isEqualTo(1);
    }

    @Test
    void submitValidatesAnswer() {
        LoginMember me = signup("sub_b2");
        long bookId = createBook(me, "검증 테스트", "LEARNING", true);

        assertThat(answer(me, questionId(bookId, 1), "{\"choiceNo\":4}")).hasStatus(400);
        assertThat(answer(me, questionId(bookId, 2), "{\"text\":\"  \"}")).hasStatus(400);
        assertThat(answer(me, 999_999_999L, "{\"choiceNo\":1}")).hasStatus(404);
    }

    @Test
    void essayResubmitClearsGrade() {
        LoginMember me = signup("sub_b3");
        long bookId = createBook(me, "서술형 테스트", "LEARNING", true);
        long essayId = questionId(bookId, 2);

        assertThat(answer(me, essayId, "{\"text\":\"첫 답안\"}")).hasStatusOk();
        count("SELECT 1");
        jdbc.update("UPDATE tb_odsy_book_answer SET score = 80, correct = true WHERE question_id = ? AND member_id = ?",
                essayId, me.memberId());
        entityManager.clear();

        MvcTestResult again = answer(me, essayId, "{\"text\":\"고친 답안\"}");

        assertThat(json(again).get("text").asString()).isEqualTo("고친 답안");
        assertThat(json(again).get("score").isNull()).isTrue();
        assertThat(linkedStudy(me, bookId).get("currentAmount").asInt()).isEqualTo(1);
    }

    @Test
    void submitRequiresSubscription() {
        LoginMember owner = signup("sub_c1");
        LoginMember other = signup("sub_c2");
        long bookId = createBook(owner, "미구독 제출", "LEARNING", false);

        assertThat(answer(other, questionId(bookId, 1), "{\"choiceNo\":2}")).hasStatus(403);
    }

    @Test
    void chapterShowsOnlyMyAnswers() {
        LoginMember a = signup("sub_d1");
        LoginMember b = signup("sub_d2");
        long bookId = createBook(a, "내 답만", "LEARNING", true);
        answer(a, questionId(bookId, 1), "{\"choiceNo\":2}");
        send("POST", "/api/v1/books/" + bookId + "/subscription", b, null);

        JsonNode forB = json(get("/api/v1/books/" + bookId + "/chapters/1", b));
        JsonNode forA = json(get("/api/v1/books/" + bookId + "/chapters/1", a));

        assertThat(forB.get("questions").get(0).get("myAnswer").isNull()).isTrue();
        assertThat(forA.get("questions").get(0).get("myAnswer").get("choiceNo").asInt()).isEqualTo(2);
    }

    @Test
    void unsubscribeDeletesStudyAndAnswers() {
        LoginMember me = signup("sub_e1");
        long bookId = createBook(me, "취소 테스트", "LEARNING", true);
        answer(me, questionId(bookId, 1), "{\"choiceNo\":2}");

        assertThat(send("DELETE", "/api/v1/books/" + bookId + "/subscription", me, null)).hasStatusOk();

        assertThat(count("SELECT count(*) FROM tb_odsy_book_subscription WHERE member_id = ?", me.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_study WHERE member_id = ?", me.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_answer WHERE member_id = ?", me.memberId())).isZero();
        assertThat(json(get("/api/v1/books/" + bookId, me)).get("subscriberCount").asInt()).isZero();
    }

    @Test
    void linkedStudyProgressLocked() {
        LoginMember me = signup("sub_f1");
        long bookId = createBook(me, "잠금 테스트", "LEARNING", true);
        long studyId = linkedStudy(me, bookId).get("id").asLong();

        assertThat(send("PATCH", "/api/v1/studies/" + studyId + "/progress", me, "{\"currentAmount\":2}"))
                .hasStatus(409);
        MvcTestResult put = send("PUT", "/api/v1/studies/" + studyId, me,
                "{\"title\":\"내 이름\",\"totalAmount\":99,\"currentAmount\":50,\"unit\":\"강\",\"memo\":\"메모\"}");

        assertThat(put).hasStatusOk();
        assertThat(json(put).get("title").asString()).isEqualTo("내 이름");
        assertThat(json(put).get("memo").asString()).isEqualTo("메모");
        assertThat(json(put).get("totalAmount").asInt()).isEqualTo(3);
        assertThat(json(put).get("currentAmount").asInt()).isZero();
        assertThat(json(put).get("unit").asString()).isEqualTo("문제");
    }

    @Test
    void deletingLinkedStudyUnsubscribes() {
        LoginMember me = signup("sub_f2");
        long bookId = createBook(me, "진도 삭제", "LEARNING", true);
        long studyId = linkedStudy(me, bookId).get("id").asLong();

        assertThat(send("DELETE", "/api/v1/studies/" + studyId, me, null)).hasStatus(204);

        assertThat(count("SELECT count(*) FROM tb_odsy_book_subscription WHERE member_id = ?", me.memberId())).isZero();
        assertThat(json(get("/api/v1/books/" + bookId, me)).get("subscriberCount").asInt()).isZero();
    }

    @Test
    void importSkipsLinkedStudy() {
        LoginMember me = signup("sub_g1");
        long bookId = createBook(me, "가져오기 제외", "LEARNING", true);
        String raw = "{\\\"version\\\":1,\\\"studies\\\":[{\\\"title\\\":\\\"가져오기 제외\\\",\\\"currentAmount\\\":2}]}";

        MvcTestResult preview = send("POST", "/api/v1/imports/preview?target=STUDY", me, "{\"rawText\":\"" + raw + "\"}");
        send("POST", "/api/v1/imports?target=STUDY", me, "{\"rawText\":\"" + raw + "\"}");

        assertThat(json(preview).get("rows").get(0).get("action").asString()).isEqualTo("SKIPPED");
        assertThat(linkedStudy(me, bookId).get("currentAmount").asInt()).isZero();
    }

    @Test
    void hiddenBookDeletedWhenLastSubscriberLeaves() {
        LoginMember owner = signup("sub_h1");
        LoginMember reader = signup("sub_h2");
        long bookId = createBook(owner, "마지막 구독자", "LEARNING", false);
        send("POST", "/api/v1/books/" + bookId + "/subscription", reader, null);

        assertThat(send("DELETE", "/api/v1/books/" + bookId, owner, null)).hasStatus(204);
        assertThat(count("SELECT count(*) FROM tb_odsy_book WHERE book_id = ? AND hidden", bookId)).isEqualTo(1);
        assertThat(get("/api/v1/books/" + bookId + "/chapters/1", reader)).hasStatusOk();

        send("DELETE", "/api/v1/books/" + bookId + "/subscription", reader, null);

        assertThat(count("SELECT count(*) FROM tb_odsy_book WHERE book_id = ?", bookId)).isZero();
    }

    @Test
    void deleteChecksRealSubscriptionsNotCounter() {
        LoginMember owner = signup("sub_h5");
        LoginMember reader = signup("sub_h6");
        long bookId = createBook(owner, "카운터 어긋남", "LEARNING", false);
        send("POST", "/api/v1/books/" + bookId + "/subscription", reader, null);
        count("SELECT 1");
        jdbc.update("UPDATE tb_odsy_book SET subscriber_count = 0 WHERE book_id = ?", bookId);
        entityManager.clear();

        assertThat(send("DELETE", "/api/v1/books/" + bookId, owner, null)).hasStatus(204);

        assertThat(count("SELECT count(*) FROM tb_odsy_book WHERE book_id = ? AND hidden", bookId)).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM tb_odsy_book_subscription WHERE book_id = ?", bookId)).isEqualTo(1);
    }

    @Test
    void hiddenBookCannotBeNewlySubscribed() {
        LoginMember owner = signup("sub_h3");
        LoginMember other = signup("sub_h4");
        long bookId = createBook(owner, "숨김 구독", "LEARNING", false);
        send("PATCH", "/api/v1/books/" + bookId, owner, "{\"hidden\":true}");

        assertThat(send("POST", "/api/v1/books/" + bookId + "/subscription", other, null)).hasStatus(404);
    }

    private MvcTestResult answer(LoginMember as, long questionId, String body) {
        return send("PUT", "/api/v1/books/questions/" + questionId + "/answer", as, body);
    }

    private long questionId(long bookId, int seq) {
        return count("SELECT question_id FROM tb_odsy_book_question WHERE book_id = ? AND seq = ?", bookId, seq);
    }

    private JsonNode linkedStudy(LoginMember as, long bookId) {
        for (JsonNode study : json(get("/api/v1/studies", as))) {
            if (study.hasNonNull("bookId") && study.get("bookId").asLong() == bookId) {
                return study;
            }
        }
        return null;
    }
}
