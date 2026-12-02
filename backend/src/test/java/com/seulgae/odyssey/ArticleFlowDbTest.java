package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 업계 기사: 후보 미리보기 → 하나 골라 스크랩 → 코멘트 → 토론(내 생각·AI 답변) → 삭제.
 *
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.controller.ArticleController
 */
class ArticleFlowDbTest extends DbTestBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String AI_ANSWER = """
            ```json
            {"version": 1, "articles": [
              {"title": "AI 코딩 도구와 주니어 채용", "url": "https://news.example.com/a/1?utm_source=chatgpt",
               "source": "예시일보", "publishedAt": "2026-11-28", "summary": "요약 1", "whyItMatters": "중요 1",
               "tags": ["AI", "채용 시장"]},
              {"title": "Spring Boot 4 도입 현황", "url": "https://news.example.com/a/2"},
              {"title": "링크 빠진 기사"}
            ]}
            ```
            """;

    private static String body(Object... nameValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < nameValues.length; i += 2) {
            map.put((String) nameValues[i], nameValues[i + 1]);
        }
        return JSON.writeValueAsString(map);
    }

    @Test
    void scrapCommentDiscussAndDelete() {
        LoginMember me = signup("article_me");
        LoginMember other = signup("article_other");

        JsonNode preview = json(send("POST", "/api/v1/articles/preview", me, body("rawText", AI_ANSWER)));
        assertThat(preview.get("candidates")).hasSize(2);
        assertThat(preview.get("errors")).hasSize(1);
        assertThat(preview.get("candidates").get(0).get("duplicate").asBoolean()).isFalse();

        var picked = send("POST", "/api/v1/articles", me, body("rawText", AI_ANSWER, "number", 1));
        assertThat(picked).hasStatus(201);
        long id = json(picked).get("id").asLong();
        assertThat(json(picked).get("tags")).hasSize(2);

        // 같은 기사(추적 파라미터만 다름)는 다시 담을 수 없고, 미리보기에서 "이미 스크랩" 으로 보인다
        assertThat(send("POST", "/api/v1/articles", me, body("rawText", AI_ANSWER, "number", 1))).hasStatus(409);
        JsonNode again = json(send("POST", "/api/v1/articles/preview", me, body("rawText", AI_ANSWER)));
        assertThat(again.get("candidates").get(0).get("duplicate").asBoolean()).isTrue();
        // 형식이 틀린 후보·없는 번호는 고를 수 없다
        assertThat(send("POST", "/api/v1/articles", me, body("rawText", AI_ANSWER, "number", 3))).hasStatus(400);
        assertThat(send("POST", "/api/v1/articles", me, body("rawText", AI_ANSWER, "number", 9))).hasStatus(400);

        // 찾기 프롬프트에 이미 스크랩한 링크가 제외 목록으로 들어간다
        String findPrompt = json(send("POST", "/api/v1/articles/find-prompt", me,
                body("keywords", List.of("Kafka"), "days", 7))).get("prompt").asString();
        assertThat(findPrompt).contains("- Kafka", "최근 7일", "https://news.example.com/a/1?utm_source=chatgpt");

        send("PUT", "/api/v1/articles/" + id + "/comment", me, body("comment", "  주니어도 리뷰 역량이 중요해질 듯  "));
        String firstPrompt = json(get("/api/v1/articles/" + id + "/discussion-prompt", me)).get("prompt").asString();
        assertThat(firstPrompt).contains("논점 5가지", "주니어도 리뷰 역량이 중요해질 듯", "AI 코딩 도구와 주니어 채용");

        send("POST", "/api/v1/articles/" + id + "/ai-reply", me,
                body("rawText", "```json\n{\"version\": 1, \"reply\": \"1. 논점\\n면접 팁: 경험으로\"}\n```"));
        send("POST", "/api/v1/articles/" + id + "/messages", me, body("content", "나는 반대로 생각해"));
        String nextPrompt = json(get("/api/v1/articles/" + id + "/discussion-prompt", me)).get("prompt").asString();
        assertThat(nextPrompt).contains("내 마지막 메시지", "[AI]\n1. 논점", "[나]\n나는 반대로 생각해");

        JsonNode detail = json(get("/api/v1/articles/" + id, me));
        assertThat(detail.get("myComment").asString()).isEqualTo("주니어도 리뷰 역량이 중요해질 듯");
        assertThat(detail.get("messages")).hasSize(2);
        assertThat(detail.get("messages").get(0).get("role").asString()).isEqualTo("AI");

        JsonNode list = json(get("/api/v1/articles", me));
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get("messageCount").asLong()).isEqualTo(2);

        // 남의 기사는 보이지도, 고쳐지지도, 지워지지도 않는다
        assertThat(get("/api/v1/articles/" + id, other)).hasStatus(404);
        assertThat(send("POST", "/api/v1/articles/" + id + "/messages", other, body("content", "x"))).hasStatus(404);
        assertThat(send("DELETE", "/api/v1/articles/" + id, other, null)).hasStatus(404);
        assertThat(json(get("/api/v1/articles", other))).isEmpty();

        assertThat(send("DELETE", "/api/v1/articles/" + id, me, null)).hasStatus(204);
        assertThat(count("SELECT count(*) FROM tb_odsy_article_message WHERE article_id = ?", id)).isZero();
    }

    @Test
    void deleteDiscussionMessage() {
        LoginMember me = signup("article_msg_del");
        LoginMember other = signup("article_msg_other");
        long id = json(send("POST", "/api/v1/articles", me, body("rawText", AI_ANSWER, "number", 1))).get("id").asLong();
        long otherId = json(send("POST", "/api/v1/articles", other, body("rawText", AI_ANSWER, "number", 2)))
                .get("id").asLong();
        send("POST", "/api/v1/articles/" + id + "/messages", me, body("content", "잘못 붙여넣은 글"));
        JsonNode detail = json(send("POST", "/api/v1/articles/" + id + "/messages", me, body("content", "남길 글")));
        long wrong = detail.get("messages").get(0).get("id").asLong();

        // 남이 지우거나, 다른 기사 경로로 지울 수 없다
        assertThat(send("DELETE", "/api/v1/articles/" + id + "/messages/" + wrong, other, null)).hasStatus(404);
        assertThat(send("DELETE", "/api/v1/articles/" + otherId + "/messages/" + wrong, other, null)).hasStatus(404);

        JsonNode after = json(send("DELETE", "/api/v1/articles/" + id + "/messages/" + wrong, me, null));
        assertThat(after.get("messages")).hasSize(1);
        assertThat(after.get("messages").get(0).get("content").asString()).isEqualTo("남길 글");
        String prompt = json(get("/api/v1/articles/" + id + "/discussion-prompt", me)).get("prompt").asString();
        assertThat(prompt).doesNotContain("잘못 붙여넣은 글");
    }

    @Test
    void brokenAiReplyIsRejected() {
        LoginMember me = signup("article_bad");
        long id = json(send("POST", "/api/v1/articles", me, body("rawText", AI_ANSWER, "number", 2)))
                .get("id").asLong();
        assertThat(send("POST", "/api/v1/articles/" + id + "/ai-reply", me, body("rawText", "그냥 문장")))
                .hasStatus(400);
        assertThat(count("SELECT count(*) FROM tb_odsy_article_message WHERE article_id = ?", id)).isZero();
    }
}
