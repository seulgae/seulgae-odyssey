package com.seulgae.odyssey.article.service.impl;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.seulgae.odyssey.article.entity.ArticleDraft;
import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.posting.service.impl.UrlKey;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * AI 답변(```json 블록)을 읽는다.
 * <ul>
 *   <li>기사 찾기: {@code {"version": 1, "articles": [...]}} → 후보마다 검사 결과</li>
 *   <li>토론 답변: {@code {"version": 1, "reply": "..."}} → 답변 문자열</li>
 * </ul>
 *
 * @author seulgae
 * @version 1.0, 업계 기사 스크랩·토론
 * @see com.seulgae.odyssey.article.service.impl.ArticleServiceImpl
 */
@Component
public class ArticleAiParser {

    static final int MAX_CANDIDATES = 10;
    static final int MAX_REPLY = 8000;
    private static final int MAX_TITLE = 300;
    private static final int MAX_URL = 1000;
    private static final int MAX_SOURCE = 100;
    private static final int MAX_TEXT = 2000;
    private static final int MAX_TAGS = 10;
    private static final int MAX_TAG = 40;
    private static final Pattern JSON_BLOCK = Pattern.compile("```(?:json)?\\s*\\n(.*?)\\n\\s*```", Pattern.DOTALL);

    private final JsonMapper json = JsonMapper.builder().build();

    /**
     * 후보 한 건을 읽은 결과. 형식이 맞으면 draft 가 있고, 틀리면 errors 가 있다.
     *
     * @param number (int) 후보 번호 (1부터)
     * @param draft (ArticleDraft) 검사를 마친 기사 (오류가 있으면 null)
     * @param urlKey (String) 중복 판단용 링크 키 (오류가 있으면 null)
     * @param errors (List&lt;String&gt;) 오류 목록
     */
    public record Candidate(int number, ArticleDraft draft, String urlKey, List<String> errors) {
    }

    /**
     * 기사 후보들을 읽는다.
     *
     * @param rawText (String) AI 답변 원문
     * @return 후보마다 읽은 결과 (답변 순서)
     * @exception InvalidRequestException JSON 을 찾을 수 없거나 articles 가 없을 때
     */
    public List<Candidate> parseCandidates(String rawText) {
        JsonNode root = readRoot(rawText);
        JsonNode articles = root.get("articles");
        if (articles == null || !articles.isArray() || articles.isEmpty()) {
            throw invalid("articles 배열이 필요합니다");
        }
        if (articles.size() > MAX_CANDIDATES) {
            throw invalid("기사 후보는 " + MAX_CANDIDATES + "건까지 읽을 수 있습니다");
        }
        List<Candidate> result = new ArrayList<>();
        int number = 0;
        for (JsonNode item : articles) {
            number++;
            result.add(readCandidate(number, item));
        }
        return result;
    }

    /**
     * 토론 답변을 읽는다.
     *
     * @param rawText (String) AI 답변 원문
     * @return 답변 문자열 (앞뒤 공백 제거)
     * @exception InvalidRequestException 형식이 틀리거나 답변이 비었거나 너무 길 때
     */
    public String parseReply(String rawText) {
        JsonNode node = readRoot(rawText).get("reply");
        String reply = node == null || node.isNull() ? null
                : node.isString() ? node.asString().strip() : node.toString();
        if (reply == null || reply.isEmpty()) {
            throw invalid("reply 가 필요합니다");
        }
        if (reply.length() > MAX_REPLY) {
            throw invalid("reply 는 " + MAX_REPLY + "자 이하여야 합니다");
        }
        return reply;
    }

    private Candidate readCandidate(int number, JsonNode item) {
        String where = "기사 #" + number + ": ";
        List<String> errors = new ArrayList<>();
        if (item == null || !item.isObject()) {
            return new Candidate(number, null, null, List.of(where + "객체({ ... }) 형식이어야 합니다"));
        }
        String title = text(item, "title", MAX_TITLE, true, where, errors);
        String url = text(item, "url", MAX_URL, true, where, errors);
        String source = text(item, "source", MAX_SOURCE, false, where, errors);
        String summary = text(item, "summary", MAX_TEXT, false, where, errors);
        String why = text(item, "whyItMatters", MAX_TEXT, false, where, errors);
        LocalDate publishedOn = date(item, where, errors);
        List<String> tags = tags(item, where, errors);
        String urlKey = null;
        if (url != null) {
            urlKey = UrlKey.of(url).orElse(null);
            if (urlKey == null) {
                errors.add(where + "url 은 http(s) 주소여야 합니다");
            }
        }
        if (!errors.isEmpty()) {
            return new Candidate(number, null, null, List.copyOf(errors));
        }
        return new Candidate(number, new ArticleDraft(title, url, source, publishedOn, summary, why, tags),
                urlKey, List.of());
    }

    // 문자열 필드: 없거나 비면 null (필수면 오류), 길이 초과는 오류
    private static String text(JsonNode item, String field, int max, boolean required, String where,
                               List<String> errors) {
        JsonNode node = item.get(field);
        if (node == null || node.isNull() || node.isString() && node.asString().isBlank()) {
            if (required) {
                errors.add(where + field + " 이(가) 필요합니다");
            }
            return null;
        }
        if (!node.isString()) {
            errors.add(where + field + " 은(는) 문자열이어야 합니다");
            return null;
        }
        String value = node.asString().strip();
        if (value.length() > max) {
            errors.add(where + field + " 은(는) " + max + "자 이하여야 합니다");
            return null;
        }
        return value;
    }

    private static LocalDate date(JsonNode item, String where, List<String> errors) {
        JsonNode node = item.get("publishedAt");
        if (node == null || node.isNull() || node.isString() && node.asString().isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(node.asString().strip());
        } catch (DateTimeParseException e) {
            errors.add(where + "publishedAt 은 YYYY-MM-DD 형식이어야 합니다");
            return null;
        }
    }

    // 태그: 앞뒤 공백·쉼표를 정리하고 중복을 뺀다
    private static List<String> tags(JsonNode item, String where, List<String> errors) {
        JsonNode node = item.get("tags");
        if (node == null || node.isNull()) {
            return List.of();
        }
        if (!node.isArray()) {
            errors.add(where + "tags 는 문자열 배열이어야 합니다");
            return List.of();
        }
        Set<String> tags = new LinkedHashSet<>();
        for (JsonNode tag : node) {
            if (!tag.isString()) {
                errors.add(where + "tags 는 문자열 배열이어야 합니다");
                return List.of();
            }
            String value = tag.asString().replace(",", " ").strip();
            if (value.length() > MAX_TAG) {
                errors.add(where + "태그는 " + MAX_TAG + "자 이하여야 합니다");
                return List.of();
            }
            if (!value.isEmpty()) {
                tags.add(value);
            }
        }
        if (tags.size() > MAX_TAGS) {
            errors.add(where + "태그는 " + MAX_TAGS + "개까지 넣을 수 있습니다");
            return List.of();
        }
        return List.copyOf(tags);
    }

    // ```json 블록이 있으면 그 안을, 없으면 맨 바깥 { ... } 를 읽는다
    private JsonNode readRoot(String rawText) {
        String text = rawText == null ? "" : rawText.replace("\r\n", "\n");
        Matcher block = JSON_BLOCK.matcher(text);
        String body;
        if (block.find()) {
            body = block.group(1);
        } else {
            int start = text.indexOf('{');
            int end = text.lastIndexOf('}');
            if (start < 0 || end <= start) {
                throw invalid("JSON을 찾을 수 없습니다. AI 답변의 ```json 블록을 그대로 붙여넣어 주세요");
            }
            body = text.substring(start, end + 1);
        }
        JsonNode root;
        try {
            root = json.readTree(body);
        } catch (JacksonException e) {
            throw invalid("JSON 형식 오류 (쉼표·따옴표·괄호를 확인하세요)");
        }
        if (root == null || !root.isObject()) {
            throw invalid("JSON 은 { ... } 객체여야 합니다");
        }
        return root;
    }

    private static InvalidRequestException invalid(String detail) {
        return new InvalidRequestException("AI 답변을 읽을 수 없습니다.", List.of(detail));
    }
}
