package com.seulgae.odyssey.ingest.service.impl;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.todo.entity.TodoPriority;

/**
 * 붙여넣기 값 하나하나를 검사·변환한다.
 * 문제가 있으면 예외 대신 errors 목록에 "어느 항목의 어느 값이 왜" 를 쌓는다. (한 번에 모두 보여주기 위해)
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see ImportServiceImpl
 */
final class ImportValues {

    // 영문 코드 외에 사람이 흔히 쓰는 한글 표현도 받아준다.
    private static final Map<String, TodoPriority> PRIORITY_ALIASES = Map.of(
            "낮음", TodoPriority.LOW, "보통", TodoPriority.MEDIUM, "중간", TodoPriority.MEDIUM,
            "높음", TodoPriority.HIGH, "중요", TodoPriority.HIGH, "긴급", TodoPriority.HIGH);

    private static final Map<String, JobApplicationStatus> STATUS_ALIASES = Map.ofEntries(
            Map.entry("관심", JobApplicationStatus.INTERESTED),
            Map.entry("지원", JobApplicationStatus.APPLIED),
            Map.entry("지원완료", JobApplicationStatus.APPLIED),
            Map.entry("서류합격", JobApplicationStatus.DOCUMENT_PASSED),
            Map.entry("면접", JobApplicationStatus.INTERVIEW),
            Map.entry("최종합격", JobApplicationStatus.OFFER),
            Map.entry("합격", JobApplicationStatus.OFFER),
            Map.entry("불합격", JobApplicationStatus.REJECTED),
            Map.entry("탈락", JobApplicationStatus.REJECTED));

    private final String itemName;
    private final List<String> errors;

    ImportValues(String itemName, List<String> errors) {
        this.itemName = itemName;
        this.errors = errors;
    }

    /** 앞뒤 공백 제거, 빈 문자열은 null(언급 없음) */
    static String clean(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }

    /** 같은 항목인지 비교하기 위한 키: 공백 제거 + 소문자 */
    static String key(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    String required(String field, String value, int maxLength) {
        String cleaned = clean(value);
        if (cleaned == null) {
            error(field + " 값이 비어 있습니다.");
            return null;
        }
        return text(field, cleaned, maxLength);
    }

    String text(String field, String value, int maxLength) {
        String cleaned = clean(value);
        if (cleaned != null && cleaned.length() > maxLength) {
            error(field + " 은(는) " + maxLength + "자 이하여야 합니다.");
            return null;
        }
        return cleaned;
    }

    LocalDate date(String field, String value) {
        String cleaned = clean(value);
        if (cleaned == null) {
            return null;
        }
        try {
            return LocalDate.parse(cleaned);
        } catch (DateTimeParseException e) {
            error(field + " 날짜 형식이 올바르지 않습니다: \"" + cleaned + "\" (YYYY-MM-DD)");
            return null;
        }
    }

    TodoPriority priority(String value) {
        String cleaned = clean(value);
        if (cleaned == null) {
            return null;
        }
        try {
            return TodoPriority.valueOf(cleaned.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            TodoPriority alias = PRIORITY_ALIASES.get(key(cleaned));
            if (alias == null) {
                error("priority 값을 알 수 없습니다: \"" + cleaned + "\" (LOW / MEDIUM / HIGH)");
            }
            return alias;
        }
    }

    JobApplicationStatus status(String value) {
        String cleaned = clean(value);
        if (cleaned == null) {
            return null;
        }
        try {
            return JobApplicationStatus.valueOf(cleaned.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            JobApplicationStatus alias = STATUS_ALIASES.get(key(cleaned));
            if (alias == null) {
                error("status 값을 알 수 없습니다: \"" + cleaned
                        + "\" (INTERESTED / APPLIED / DOCUMENT_PASSED / INTERVIEW / OFFER / REJECTED)");
            }
            return alias;
        }
    }

    String url(String field, String value) {
        String cleaned = text(field, value, 500);
        if (cleaned != null && !cleaned.matches("^https?://.+")) {
            error(field + " 은(는) http:// 또는 https:// 로 시작해야 합니다.");
            return null;
        }
        return cleaned;
    }

    void error(String message) {
        errors.add(itemName + ": " + message);
    }
}
