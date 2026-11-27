package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;

/**
 * 문제집 등록·검색·조회·관리 API를 실제 DB로 확인한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.controller.BookController
 */
class BookFlowDbTest extends BookDbTestBase {

    @Test
    void promptIsServed() {
        LoginMember me = signup("book_p1");

        JsonNode body = json(get("/api/v1/books/prompt", me));

        assertThat(body.get("prompt").asString()).contains("```question").contains("```book");
    }

    @Test
    void previewReportsCountsAndErrors() {
        LoginMember me = signup("book_v1");

        MvcTestResult ok = send("POST", "/api/v1/books/preview", me,
                "{\"markdown\":" + quote(sampleMd("미리보기", "LEARNING")) + "}");
        MvcTestResult bad = send("POST", "/api/v1/books/preview", me, "{\"markdown\":\"## 1장\\n본문\"}");

        assertThat(ok).hasStatusOk();
        assertThat(json(ok).get("chapterCount").asInt()).isEqualTo(2);
        assertThat(json(ok).get("questionCount").asInt()).isEqualTo(3);
        assertThat(json(ok).get("errors").size()).isZero();
        assertThat(bad).hasStatusOk();
        assertThat(json(bad).get("errors").size()).isPositive();
    }

    @Test
    void createRejectsInvalidMarkdown() {
        LoginMember me = signup("book_c1");

        MvcTestResult result = send("POST", "/api/v1/books", me, bookBody("## 제목 없음", false));

        assertThat(result).hasStatus(400);
        assertThat(count("SELECT count(*) FROM tb_odsy_book WHERE owner_member_id = ?", me.memberId())).isZero();
    }

    @Test
    void createAndReadChapter() {
        LoginMember me = signup("book_r1");
        long bookId = createBook(me, "읽기 테스트", "INTERVIEW", false);

        JsonNode detail = json(get("/api/v1/books/" + bookId, me));
        JsonNode chapter = json(get("/api/v1/books/" + bookId + "/chapters/1", me));

        assertThat(detail.get("title").asString()).isEqualTo("읽기 테스트");
        assertThat(detail.get("category").asString()).isEqualTo("INTERVIEW");
        assertThat(detail.get("mine").asBoolean()).isTrue();
        assertThat(detail.get("introMd").asString()).contains("책 소개 문단");
        assertThat(detail.get("chapters").size()).isEqualTo(2);
        assertThat(detail.get("chapters").get(0).get("questionCount").asInt()).isEqualTo(2);
        assertThat(chapter.get("title").asString()).isEqualTo("1장. 기본");
        assertThat(chapter.get("hasPrev").asBoolean()).isFalse();
        assertThat(chapter.get("hasNext").asBoolean()).isTrue();
        assertThat(chapter.get("questions").size()).isEqualTo(2);
        JsonNode first = chapter.get("questions").get(0);
        assertThat(first.get("type").asString()).isEqualTo("CHOICE");
        assertThat(first.get("options").size()).isEqualTo(3);
        assertThat(first.get("answerNo").asInt()).isEqualTo(2);
        assertThat(first.get("myAnswer").isNull()).isTrue();
        assertThat(chapter.get("questions").get(1).get("criteria").get(0).asString()).isEqualTo("기준1");
        assertThat(get("/api/v1/books/" + bookId + "/chapters/3", me)).hasStatus(404);
    }

    @Test
    void searchAndPaging() {
        LoginMember me = signup("book_s1");
        for (int i = 1; i <= 7; i++) {
            createBook(me, "Zq JPA " + i, "LEARNING", false);
        }
        for (int i = 1; i <= 6; i++) {
            createBook(me, "Zq Spring " + i, i == 1 ? "INTERVIEW" : "LEARNING", false);
        }

        JsonNode page0 = json(get("/api/v1/books?scope=mine&page=0", me));
        JsonNode page1 = json(get("/api/v1/books?scope=mine&page=1", me));
        JsonNode jpa = json(get("/api/v1/books?scope=mine&q=jpa", me));
        JsonNode interview = json(get("/api/v1/books?scope=mine&category=INTERVIEW", me));

        assertThat(page0.get("items").size()).isEqualTo(12);
        assertThat(page0.get("totalPages").asInt()).isEqualTo(2);
        assertThat(page0.get("totalElements").asLong()).isEqualTo(13);
        assertThat(page1.get("items").size()).isEqualTo(1);
        assertThat(page0.get("items").get(0).get("title").asString()).isEqualTo("Zq Spring 6");
        assertThat(jpa.get("totalElements").asLong()).isEqualTo(7);
        assertThat(interview.get("totalElements").asLong()).isEqualTo(1);
    }

    @Test
    void searchEscapesLikeWildcards() {
        LoginMember me = signup("book_s2");
        createBook(me, "Wq 100% 정리", "LEARNING", false);
        createBook(me, "Wq 100 정리", "LEARNING", false);

        // URL 문자열에 %25 를 직접 쓰면 MockMvc 가 한 번 더 인코딩하므로 파라미터로 넘긴다
        JsonNode percent = json(mvc.get().uri("/api/v1/books").param("scope", "mine").param("q", "100%")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(me))
                .exchange());
        JsonNode underscore = json(mvc.get().uri("/api/v1/books").param("scope", "mine").param("q", "_")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(me))
                .exchange());

        assertThat(percent.get("totalElements").asLong()).isEqualTo(1);
        assertThat(underscore.get("totalElements").asLong()).isZero();
    }

    @Test
    void onlyOwnerCanEditOrDelete() {
        LoginMember owner = signup("book_o1");
        LoginMember other = signup("book_o2");
        long bookId = createBook(owner, "권한 테스트", "LEARNING", false);

        assertThat(send("PATCH", "/api/v1/books/" + bookId, other, "{\"title\":\"남이 바꿈\"}")).hasStatus(403);
        assertThat(send("DELETE", "/api/v1/books/" + bookId, other, null)).hasStatus(403);

        MvcTestResult renamed = send("PATCH", "/api/v1/books/" + bookId, owner,
                "{\"title\":\"새 제목\",\"description\":\"새 설명\",\"tags\":[\"A\",\"B\"]}");
        assertThat(renamed).hasStatusOk();
        assertThat(json(renamed).get("title").asString()).isEqualTo("새 제목");
        assertThat(json(renamed).get("tags").size()).isEqualTo(2);
    }

    @Test
    void longTagsRejectedWithMessage() {
        LoginMember owner = signup("book_t1");
        long bookId = createBook(owner, "태그 길이", "LEARNING", false);
        String longTag = "t".repeat(60);
        StringBuilder tags = new StringBuilder("[");
        for (int i = 0; i < 10; i++) {
            tags.append(i == 0 ? "" : ",").append("\"").append(longTag).append(i).append("\"");
        }
        tags.append("]");

        MvcTestResult result = send("PATCH", "/api/v1/books/" + bookId, owner, "{\"tags\":" + tags + "}");

        assertThat(result).hasStatus(400);
        assertThat(json(result).get("detail").asString()).contains("태그");
    }

    @Test
    void hiddenBookInvisibleToOthers() {
        LoginMember owner = signup("book_h1");
        LoginMember other = signup("book_h2");
        long bookId = createBook(owner, "Hq 숨길 책", "LEARNING", false);

        assertThat(send("PATCH", "/api/v1/books/" + bookId, owner, "{\"hidden\":true}")).hasStatusOk();

        assertThat(json(get("/api/v1/books?q=hq", other)).get("totalElements").asLong()).isZero();
        assertThat(get("/api/v1/books/" + bookId, other)).hasStatus(404);
        JsonNode mine = json(get("/api/v1/books?scope=mine&q=hq", owner));
        assertThat(mine.get("totalElements").asLong()).isEqualTo(1);
        assertThat(mine.get("items").get(0).get("hidden").asBoolean()).isTrue();
    }

    @Test
    void deleteWithoutSubscribersRemovesRows() {
        LoginMember owner = signup("book_d1");
        long bookId = createBook(owner, "지울 책", "LEARNING", false);

        assertThat(send("DELETE", "/api/v1/books/" + bookId, owner, null)).hasStatus(204);

        assertThat(count("SELECT count(*) FROM tb_odsy_book WHERE book_id = ?", bookId)).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_chapter WHERE book_id = ?", bookId)).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_book_question WHERE book_id = ?", bookId)).isZero();
    }

    private static String quote(String text) {
        return tools.jackson.databind.json.JsonMapper.builder().build().writeValueAsString(text);
    }
}
