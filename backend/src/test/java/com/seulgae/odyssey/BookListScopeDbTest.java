package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/**
 * 학습 목록 탭: 전체는 아직 구독하지 않은 책만, 내 구독은 구독한 책만, 내가 등록은 내가 올린 책 전부.
 *
 * @author seulgae
 * @version 1.0, 전체 탭에서 구독한 책 제외
 * @see com.seulgae.odyssey.book.repository.BookRepository#search
 */
class BookListScopeDbTest extends DbTestBase {

    private List<String> titles(LoginMember as, String scope) {
        List<String> titles = new ArrayList<>();
        for (JsonNode item : json(getWithParams("/api/v1/books", as, "scope", scope, "q", "탭확인")).get("items")) {
            titles.add(item.get("title").asString());
        }
        return titles;
    }

    @Test
    void allTabHidesSubscribedBooks() {
        LoginMember me = signup("scope_me");
        LoginMember other = signup("scope_other");
        createBook(me, "탭확인 구독한 내 책", "LEARNING", true);
        createBook(me, "탭확인 구독 안 한 내 책", "LEARNING", false);
        createBook(other, "탭확인 남의 책", "LEARNING", true);

        assertThat(titles(me, "all")).containsExactlyInAnyOrder("탭확인 구독 안 한 내 책", "탭확인 남의 책");
        assertThat(titles(me, "subscribed")).containsExactly("탭확인 구독한 내 책");
        assertThat(titles(me, "mine")).containsExactlyInAnyOrder("탭확인 구독한 내 책", "탭확인 구독 안 한 내 책");
        // 다른 사람에게는 구독 여부가 각자 기준이다
        assertThat(titles(other, "all")).containsExactlyInAnyOrder("탭확인 구독한 내 책", "탭확인 구독 안 한 내 책");
    }
}
