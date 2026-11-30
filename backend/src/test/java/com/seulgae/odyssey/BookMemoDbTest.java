package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 문제집 메모(채팅처럼 남기는 자유 메모)와 AI 채점 프롬프트·결과 반영을 실제 DB로 확인한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 메모
 * @see com.seulgae.odyssey.book.service.BookMemoService
 */
class BookMemoDbTest extends DbTestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private long subscribedBook(LoginMember me, String title) {
        return createBook(me, title, "LEARNING", true);
    }

    private long questionId(long bookId, int seq) {
        return count("SELECT question_id FROM tb_odsy_book_question WHERE book_id = ? AND seq = ?", bookId, seq);
    }

    private MvcTestResult memo(LoginMember me, long bookId, String body) {
        return send("POST", "/api/v1/books/" + bookId + "/memos", me, body);
    }

    private MvcTestResult apply(LoginMember me, long bookId, String raw) {
        return send("POST", "/api/v1/books/" + bookId + "/grades", me,
                "{\"rawText\":" + JSON.writeValueAsString(raw) + "}");
    }

    @Test
    void writeListAndDeleteMemos() {
        LoginMember me = signup("memo_a1");
        long bookId = subscribedBook(me, "메모 책");
        long q1 = questionId(bookId, 1);

        assertThat(memo(me, bookId, "{\"content\":\"1차 캐시가 뭔지 모르겠음\",\"chapterSeq\":1,\"questionId\":" + q1 + "}"))
                .hasStatus(201);
        assertThat(memo(me, bookId, "{\"content\":\"flush 는 언제?\",\"chapterSeq\":2}")).hasStatus(201);

        JsonNode list = json(get("/api/v1/books/" + bookId + "/memos", me));
        assertThat(list.size()).isEqualTo(2);
        assertThat(list.get(0).get("content").asString()).isEqualTo("1차 캐시가 뭔지 모르겠음");
        assertThat(list.get(0).get("chapterTitle").asString()).isEqualTo("1장. 기본");
        assertThat(list.get(0).get("questionSeq").asInt()).isEqualTo(1);
        assertThat(list.get(0).get("explanation").isNull()).isTrue();
        assertThat(json(get("/api/v1/books/" + bookId, me)).get("pendingMemoCount").asInt()).isEqualTo(2);

        long memoId = list.get(1).get("id").asLong();
        assertThat(send("DELETE", "/api/v1/books/memos/" + memoId, me, null)).hasStatus(204);
        assertThat(json(get("/api/v1/books/" + bookId + "/memos", me)).size()).isEqualTo(1);
    }

    @Test
    void memosArePrivateAndNeedSubscription() {
        LoginMember owner = signup("memo_b1");
        LoginMember other = signup("memo_b2");
        long bookId = subscribedBook(owner, "남의 메모");
        memo(owner, bookId, "{\"content\":\"내 메모\",\"chapterSeq\":1}");
        long memoId = json(get("/api/v1/books/" + bookId + "/memos", owner)).get(0).get("id").asLong();

        assertThat(memo(other, bookId, "{\"content\":\"구독 전 메모\",\"chapterSeq\":1}")).hasStatus(403);
        send("POST", "/api/v1/books/" + bookId + "/subscription", other, null);
        assertThat(json(get("/api/v1/books/" + bookId + "/memos", other)).size()).isZero();
        assertThat(send("DELETE", "/api/v1/books/memos/" + memoId, other, null)).hasStatus(404);
    }

    @Test
    void memoValidation() {
        LoginMember me = signup("memo_b3");
        long bookId = subscribedBook(me, "검증 책");

        assertThat(memo(me, bookId, "{\"content\":\"   \",\"chapterSeq\":1}")).hasStatus(400);
        assertThat(memo(me, bookId, "{\"content\":\"" + "가".repeat(2001) + "\",\"chapterSeq\":1}")).hasStatus(400);
        assertThat(memo(me, bookId, "{\"content\":\"없는 챕터\",\"chapterSeq\":9}")).hasStatus(400);
        assertThat(memo(me, bookId, "{\"content\":\"다른 책 문제\",\"chapterSeq\":1,\"questionId\":999999999}"))
                .hasStatus(400);
    }

    @Test
    void promptIncludesPendingMemosWithContextEvenWithoutEssays() {
        LoginMember me = signup("memo_c1");
        long bookId = subscribedBook(me, "프롬프트 책");
        long q1 = questionId(bookId, 1);
        memo(me, bookId, "{\"content\":\"dirty checking 이 뭐야\",\"chapterSeq\":1,\"questionId\":" + q1 + "}");

        JsonNode prompt = json(get("/api/v1/books/" + bookId + "/grading-prompt", me));

        assertThat(prompt.get("pendingCount").asInt()).isZero();
        assertThat(prompt.get("pendingMemoCount").asInt()).isEqualTo(1);
        long memoId = json(get("/api/v1/books/" + bookId + "/memos", me)).get(0).get("id").asLong();
        assertThat(prompt.get("prompt").asString())
                .contains("\"memoId\": " + memoId)
                .contains("dirty checking 이 뭐야")
                .contains("1장. 기본")
                .contains("1번 질문")
                .doesNotContain("ChatGPT");
    }

    @Test
    void applyNotesStoresExplanationAndRejectsForeignMemo() {
        LoginMember me = signup("memo_d1");
        LoginMember other = signup("memo_d2");
        long bookId = subscribedBook(me, "설명 책");
        send("POST", "/api/v1/books/" + bookId + "/subscription", other, null);
        memo(me, bookId, "{\"content\":\"영속성 컨텍스트?\",\"chapterSeq\":1}");
        memo(other, bookId, "{\"content\":\"남의 메모\",\"chapterSeq\":1}");
        long mine = json(get("/api/v1/books/" + bookId + "/memos", me)).get(0).get("id").asLong();
        long theirs = json(get("/api/v1/books/" + bookId + "/memos", other)).get(0).get("id").asLong();

        MvcTestResult foreign = apply(me, bookId, "{\"version\": 1, \"grades\": [], \"notes\": ["
                + "{\"memoId\": " + theirs + ", \"explanation\": \"x\"}]}");
        MvcTestResult ok = apply(me, bookId, "```json\n{\"version\": 1, \"notes\": ["
                + "{\"memoId\": " + mine + ", \"explanation\": \"엔티티를 관리하는 1차 캐시 공간\"}]}\n```");

        assertThat(foreign).hasStatus(400);
        assertThat(ok).hasStatusOk();
        assertThat(json(ok).get("explainedCount").asInt()).isEqualTo(1);
        JsonNode memo = json(get("/api/v1/books/" + bookId + "/memos", me)).get(0);
        assertThat(memo.get("explanation").asString()).isEqualTo("엔티티를 관리하는 1차 캐시 공간");
        assertThat(json(get("/api/v1/books/" + bookId, me)).get("pendingMemoCount").asInt()).isZero();
        assertThat(json(get("/api/v1/books/" + bookId + "/grading-prompt", me)).get("pendingMemoCount").asInt())
                .isZero();
    }

    @Test
    void unsubscribeDeletesMemos() {
        LoginMember me = signup("memo_e1");
        long bookId = subscribedBook(me, "취소 책");
        memo(me, bookId, "{\"content\":\"지워질 메모\",\"chapterSeq\":1}");

        send("DELETE", "/api/v1/books/" + bookId + "/subscription", me, null);

        assertThat(count("SELECT count(*) FROM tb_odsy_book_memo WHERE member_id = ?", me.memberId())).isZero();
    }
}
