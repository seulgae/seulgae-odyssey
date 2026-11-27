package com.seulgae.odyssey.posting.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.seulgae.odyssey.posting.dto.JobPostingImportItemDTO;
import com.seulgae.odyssey.posting.dto.JobPostingParseResultDTO;
import com.seulgae.odyssey.posting.entity.CareerLevel;
import com.seulgae.odyssey.posting.entity.CompanyType;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * GPT가 준 채용 공고 결과(JSON)를 읽고 검사한다.
 * ```json 블록이 있으면 그 안을, 없으면 맨 바깥 {...} 를 읽는다. 항목별 오류는 모아서 돌려주고 그 항목만 뺀다.
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.dto.JobPostingParseResultDTO
 */
@Component
public class JobPostingImportParser {

    private static final Pattern JSON_BLOCK = Pattern.compile("```(?:json)?\\s*\\n(.*?)\\n\\s*```", Pattern.DOTALL);
    private static final int MAX_TAGS = 10;

    private final JsonMapper json = JsonMapper.builder().build();

    /**
     * GPT 답변을 읽는다.
     *
     * @param rawText (String) GPT 답변 원문
     * @return 통과한 공고와 오류
     */
    public JobPostingParseResultDTO parse(String rawText) {
        List<String> errors = new ArrayList<>();
        List<JobPostingImportItemDTO> items = new ArrayList<>();
        JsonNode postings = readPostings(rawText, errors);
        if (postings == null) {
            return new JobPostingParseResultDTO(List.of(), List.copyOf(errors));
        }
        int index = 0;
        for (JsonNode node : postings) {
            index++;
            Item item = new Item("공고 #" + index, errors);
            if (!node.isObject()) {
                item.error("객체 {...} 여야 합니다");
                continue;
            }
            int before = errors.size();
            String company = item.text(node, "companyName", 100, true);
            String position = item.text(node, "positionTitle", 200, true);
            String url = item.text(node, "postingUrl", 500, true);
            Optional<String> urlKey = url == null ? Optional.empty() : UrlKey.of(url);
            if (url != null && urlKey.isEmpty()) {
                item.error("postingUrl은 http(s) 주소여야 합니다");
            }
            String source = item.text(node, "source", 50, false);
            String location = item.text(node, "location", 100, false);
            String employmentType = item.text(node, "employmentType", 30, false);
            String summary = item.text(node, "summary", 2000, false);
            String evidence = item.text(node, "evidenceUrl", 500, false);
            if (evidence != null && UrlKey.of(evidence).isEmpty()) {
                item.error("evidenceUrl은 http(s) 주소여야 합니다");
            }
            boolean remote = node.path("remote").asBoolean(false);
            CareerLevel career = item.enumValue(node, "careerLevel", CareerLevel.class, CareerLevel.ANY);
            CompanyType companyType = item.enumValue(node, "companyType", CompanyType.class, null);
            LocalDate deadline = item.date(node, "deadlineDate");
            BigDecimal rating = item.rating(node);
            Integer employees = item.nonNegativeInt(node, "employeeCount");
            List<String> tags = item.tags(node);
            if (errors.size() > before) {
                continue;
            }
            items.add(new JobPostingImportItemDTO(index, company, position, url, urlKey.orElseThrow(), source,
                    location, remote, career, employmentType, deadline, rating, employees, companyType, evidence,
                    summary, tags));
        }
        if (index == 0) {
            errors.add("postings가 비어 있습니다");
        }
        return new JobPostingParseResultDTO(List.copyOf(items), List.copyOf(errors));
    }

    private JsonNode readPostings(String rawText, List<String> errors) {
        String text = rawText == null ? "" : rawText.replace("\r\n", "\n");
        Matcher block = JSON_BLOCK.matcher(text);
        String body;
        if (block.find()) {
            body = block.group(1);
        } else {
            int start = text.indexOf('{');
            int end = text.lastIndexOf('}');
            if (start < 0 || end <= start) {
                errors.add("JSON을 찾을 수 없습니다. GPT 답변의 ```json 블록을 그대로 붙여넣어 주세요");
                return null;
            }
            body = text.substring(start, end + 1);
        }
        JsonNode root;
        try {
            root = json.readTree(body);
        } catch (JacksonException e) {
            errors.add("JSON 형식 오류 (쉼표·따옴표·괄호를 확인하세요)");
            return null;
        }
        JsonNode postings = root == null ? null : root.get("postings");
        if (postings == null || !postings.isArray()) {
            errors.add("postings 배열이 필요합니다");
            return null;
        }
        return postings;
    }

    /* 항목 하나의 값 검사 도우미. 오류 문구 앞에 "공고 #n: " 을 붙인다. */
    private static final class Item {
        private final String where;
        private final List<String> errors;

        Item(String where, List<String> errors) {
            this.where = where;
            this.errors = errors;
        }

        void error(String message) {
            errors.add(where + ": " + message);
        }

        String text(JsonNode node, String field, int max, boolean required) {
            JsonNode value = node.get(field);
            String text = value == null || value.isNull() ? null
                    : (value.isString() ? value.asString() : value.toString()).strip();
            if (text == null || text.isEmpty()) {
                if (required) {
                    error(field + "이 필요합니다");
                }
                return null;
            }
            if (text.length() > max) {
                error(field + "은 " + max + "자 이하여야 합니다");
                return null;
            }
            return text;
        }

        <E extends Enum<E>> E enumValue(JsonNode node, String field, Class<E> type, E fallback) {
            String text = text(node, field, 20, false);
            if (text == null) {
                return fallback;
            }
            try {
                return Enum.valueOf(type, text.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                error(field + " 값이 올바르지 않습니다: " + text);
                return fallback;
            }
        }

        LocalDate date(JsonNode node, String field) {
            String text = text(node, field, 10, false);
            if (text == null) {
                return null;
            }
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                error(field + "은 YYYY-MM-DD 형식이어야 합니다");
                return null;
            }
        }

        BigDecimal rating(JsonNode node) {
            JsonNode value = node.get("jobplanetRating");
            if (value == null || value.isNull()) {
                return null;
            }
            if (!value.isNumber() || value.asDouble() < 0 || value.asDouble() > 5) {
                error("jobplanetRating은 0.0~5.0 숫자여야 합니다");
                return null;
            }
            return value.decimalValue().setScale(1, RoundingMode.HALF_UP);
        }

        Integer nonNegativeInt(JsonNode node, String field) {
            JsonNode value = node.get(field);
            if (value == null || value.isNull()) {
                return null;
            }
            if (!value.isIntegralNumber() || value.asLong() < 0 || value.asLong() > Integer.MAX_VALUE) {
                error(field + "은 0 이상 정수여야 합니다");
                return null;
            }
            return value.asInt();
        }

        List<String> tags(JsonNode node) {
            JsonNode value = node.get("tags");
            if (value == null || value.isNull()) {
                return List.of();
            }
            if (!value.isArray()) {
                error("tags는 문자열 배열이어야 합니다");
                return List.of();
            }
            List<String> tags = new ArrayList<>();
            for (JsonNode tag : value) {
                String text = tag.isString() ? tag.asString().strip() : tag.toString();
                if (!text.isEmpty() && tags.size() < MAX_TAGS) {
                    tags.add(text.length() > 30 ? text.substring(0, 30) : text);
                }
            }
            return List.copyOf(tags);
        }
    }
}
