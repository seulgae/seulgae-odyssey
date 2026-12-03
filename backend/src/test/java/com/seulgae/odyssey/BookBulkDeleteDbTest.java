package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/**
 * 내가 등록한 문제집 선택 삭제: 내 구독은 취소(내 기록 삭제), 남이 구독 중이면 숨김, 남의 책은 무시.
 *
 * @author seulgae
 * @version 1.0, 내가 등록한 문제집 선택 삭제
 * @see com.seulgae.odyssey.book.service.BookService#deleteSelected
 */
class BookBulkDeleteDbTest extends DbTestBase {

    private long questionId(long bookId) {
        return count("SELECT question_id FROM tb_odsy_book_question WHERE book_id = ? AND seq = 1", bookId);
    }

    private List<Long> mineIds(LoginMember as) {
        List<Long> ids = new ArrayList<>();
        for (JsonNode id : json(getWithParams("/api/v1/books/mine-ids", as, "q", "일괄삭제"))) {
            ids.add(id.asLong());
        }
        return ids;
    }

    @Test
    void bulkDeleteRemovesMyBooksAndKeepsOthersRecords() {
        LoginMember me = signup("book_bulk_me");
        LoginMember other = signup("book_bulk_other");
        long subscribedByMe = createBook(me, "일괄삭제 내가 구독", "LEARNING", true);
        long plain = createBook(me, "일괄삭제 구독 없음", "LEARNING", false);
        long sharedWithOther = createBook(me, "일괄삭제 남이 구독", "LEARNING", false);
        long othersBook = createBook(other, "일괄삭제 남의 책", "LEARNING", false);
        send("POST", "/api/v1/books/" + sharedWithOther + "/subscription", other, "");
        long q1 = questionId(subscribedByMe);
        send("PUT", "/api/v1/books/questions/" + q1 + "/answer", me, "{\"choiceNo\":3}");
        send("PUT", "/api/v1/books/" + subscribedByMe + "/wrong-notes/" + q1, me, "{\"note\":\"오답\"}");

        // 전체 선택은 모든 페이지의 내 책 ID (남의 책은 없음)
        assertThat(mineIds(me)).containsExactlyInAnyOrder(subscribedByMe, plain, sharedWithOther);

        List<Long> ids = new ArrayList<>(mineIds(me));
        ids.add(othersBook);
        JsonNode result = json(send("POST", "/api/v1/books/bulk-delete", me, "{\"ids\":" + ids + "}"));
        assertThat(result.get("deletedCount").asInt()).isEqualTo(2);
        assertThat(result.get("hiddenCount").asInt()).isEqualTo(1);

        assertThat(count("SELECT count(*) FROM tb_odsy_book WHERE book_id IN (?, ?)", subscribedByMe, plain)).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_subscription WHERE member_id = ?", me.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_answer WHERE member_id = ?", me.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_wrong_note WHERE member_id = ?", me.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_study WHERE member_id = ?", me.memberId())).isZero();
        // 남이 구독 중인 책은 숨김으로 남고, 그 사람의 구독도 그대로
        assertThat(count("SELECT count(*) FROM tb_odsy_book WHERE book_id = ? AND hidden = true", sharedWithOther))
                .isEqualTo(1);
        assertThat(count("SELECT count(*) FROM tb_odsy_book_subscription WHERE member_id = ?", other.memberId()))
                .isEqualTo(1);
        // 남의 책은 그대로
        assertThat(count("SELECT count(*) FROM tb_odsy_book WHERE book_id = ? AND hidden = false", othersBook))
                .isEqualTo(1);

        assertThat(send("POST", "/api/v1/books/bulk-delete", me, "{\"ids\":[]}")).hasStatus(400);
    }
}
