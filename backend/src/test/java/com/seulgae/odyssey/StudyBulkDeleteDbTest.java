package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/**
 * 학습 진도 선택 삭제: 일반 학습은 삭제, 문제집 학습은 구독 취소 → 그 문제집의 내 답안·메모·오답 노트·구독이 모두 지워진다.
 *
 * @author seulgae
 * @version 1.0, 학습 진도 선택 삭제·구독 취소
 * @see com.seulgae.odyssey.study.controller.StudyController
 */
class StudyBulkDeleteDbTest extends DbTestBase {

    private long questionId(long bookId, int seq) {
        return count("SELECT question_id FROM tb_odsy_book_question WHERE book_id = ? AND seq = ?", bookId, seq);
    }

    @Test
    void bulkDeleteUnsubscribesBooksAndClearsTheirData() {
        LoginMember me = signup("study_bulk_me");
        LoginMember other = signup("study_bulk_other");
        long plain = json(send("POST", "/api/v1/studies", me, "{\"title\":\"JPA 책\",\"totalAmount\":10}")).get("id").asLong();
        long theirs = json(send("POST", "/api/v1/studies", other, "{\"title\":\"남의 책\",\"totalAmount\":5}")).get("id").asLong();
        long bookId = createBook(me, "선택 삭제 문제집", "LEARNING", true);
        long q1 = questionId(bookId, 1);
        send("PUT", "/api/v1/books/questions/" + q1 + "/answer", me, "{\"choiceNo\":3}");
        send("POST", "/api/v1/books/" + bookId + "/memos", me, "{\"content\":\"메모\",\"chapterSeq\":1}");
        send("PUT", "/api/v1/books/" + bookId + "/wrong-notes/" + q1, me, "{\"note\":\"오답 노트\"}");
        long bookStudy = 0;
        for (JsonNode study : json(get("/api/v1/studies", me))) {
            if (!study.get("bookId").isNull()) {
                bookStudy = study.get("id").asLong();
            }
        }
        assertThat(bookStudy).isPositive();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_wrong_note WHERE member_id = ?", me.memberId())).isEqualTo(1);

        JsonNode result = json(send("POST", "/api/v1/studies/bulk-delete", me,
                "{\"ids\":[" + plain + "," + bookStudy + "," + theirs + "]}"));
        assertThat(result.get("deletedCount").asInt()).isEqualTo(2);
        assertThat(result.get("unsubscribedCount").asInt()).isEqualTo(1);

        assertThat(json(get("/api/v1/studies", me))).isEmpty();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_subscription WHERE member_id = ?", me.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_answer WHERE member_id = ?", me.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_memo WHERE member_id = ?", me.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_wrong_note WHERE member_id = ?", me.memberId())).isZero();
        // 남의 학습은 그대로, 공개 문제집 자체도 남는다
        assertThat(count("SELECT count(*) FROM tb_odsy_study WHERE study_id = ?", theirs)).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM tb_odsy_book WHERE book_id = ?", bookId)).isEqualTo(1);

        assertThat(send("POST", "/api/v1/studies/bulk-delete", me, "{\"ids\":[]}")).hasStatus(400);
    }
}
