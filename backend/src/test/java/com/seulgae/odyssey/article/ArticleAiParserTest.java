package com.seulgae.odyssey.article;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.article.service.impl.ArticleAiParser;
import com.seulgae.odyssey.global.error.InvalidRequestException;
import org.junit.jupiter.api.Test;

/**
 * 기사 후보·토론 답변 JSON 읽기.
 *
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see ArticleAiParser
 */
class ArticleAiParserTest {

    private final ArticleAiParser parser = new ArticleAiParser();

    @Test
    void readsCandidatesAndKeepsBrokenOnesAsErrors() {
        List<ArticleAiParser.Candidate> result = parser.parseCandidates("""
                찾은 기사입니다.
                ```json
                {"version": 1, "articles": [
                  {"title": "AI 와 채용", "url": "https://News.com/a/1?utm_source=gpt", "source": "예시일보",
                   "publishedAt": "2026-11-28", "summary": "요약", "whyItMatters": "중요", "tags": ["AI", "AI", "채용, 시장"]},
                  {"title": "링크 없음"},
                  {"title": "날짜 틀림", "url": "https://b.com/2", "publishedAt": "11월 3일"}
                ]}
                ```
                """);

        assertThat(result).hasSize(3);
        ArticleAiParser.Candidate first = result.get(0);
        assertThat(first.errors()).isEmpty();
        assertThat(first.urlKey()).isEqualTo("https://news.com/a/1");
        assertThat(first.draft().publishedOn()).isEqualTo(LocalDate.of(2026, 11, 28));
        assertThat(first.draft().tags()).containsExactly("AI", "채용  시장");
        assertThat(result.get(1).draft()).isNull();
        assertThat(result.get(1).errors()).containsExactly("기사 #2: url 이(가) 필요합니다");
        assertThat(result.get(2).errors()).containsExactly("기사 #3: publishedAt 은 YYYY-MM-DD 형식이어야 합니다");
    }

    @Test
    void rejectsNonHttpUrl() {
        List<ArticleAiParser.Candidate> result = parser.parseCandidates(
                "{\"version\":1,\"articles\":[{\"title\":\"t\",\"url\":\"ftp://x.com/a\"}]}");
        assertThat(result.get(0).errors()).containsExactly("기사 #1: url 은 http(s) 주소여야 합니다");
    }

    @Test
    void rejectsMissingArticlesOrBrokenJson() {
        assertThatThrownBy(() -> parser.parseCandidates("```json\n{\"version\":1}\n```"))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> parser.parseCandidates("웹 검색을 쓸 수 없습니다."))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> parser.parseCandidates("```json\n{\"articles\": [,]}\n```"))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void readsReply() {
        assertThat(parser.parseReply("```json\n{\"version\": 1, \"reply\": \"  논점 1\\n면접 팁: 이렇게  \"}\n```"))
                .isEqualTo("논점 1\n면접 팁: 이렇게");
        assertThatThrownBy(() -> parser.parseReply("{\"version\": 1, \"reply\": \"  \"}"))
                .isInstanceOf(InvalidRequestException.class);
    }
}
