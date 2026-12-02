package com.seulgae.odyssey.incident.service.impl;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.incident.entity.DevIncident;
import com.seulgae.odyssey.incident.entity.IncidentTicket;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * 장애 과제 AI 답변(```json 블록)을 읽는다.
 * <ul>
 *   <li>출제: {@code {"version": 1, "incident": {...}}} → 민원 티켓 + 봉인을 푼 정답</li>
 *   <li>검증: {@code {"version": 1, "verification": {...}}} → 판정과 정리한 결과 JSON</li>
 * </ul>
 * 하나라도 틀리면 오류를 모두 모아 한 번에 알려 준다.
 *
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see com.seulgae.odyssey.incident.service.impl.DevIncidentServiceImpl
 */
@Component
public class DevIncidentParser {

    private static final Pattern JSON_BLOCK = Pattern.compile("```(?:json)?\\s*\\n(.*?)\\n\\s*```", Pattern.DOTALL);
    private static final int MAX_SHORT = 1000;
    private static final int MAX_TEXT = 4000;
    private static final int MAX_ITEMS = 20;

    private final JsonMapper json = JsonMapper.builder().build();

    /**
     * 검증 결과.
     *
     * @param passed (boolean) PASS 인지
     * @param resultJson (String) 저장할 결과 JSON (verification 객체)
     */
    public record Verification(boolean passed, String resultJson) {
    }

    /**
     * 출제 답변을 읽는다.
     *
     * @param rawText (String) AI 답변 원문
     * @return 티켓
     * @exception InvalidRequestException 형식이 틀렸거나 정답 봉인을 풀 수 없을 때
     */
    public IncidentTicket parseTicket(String rawText) {
        JsonNode incident = readRoot(rawText).get("incident");
        if (incident == null || !incident.isObject()) {
            throw invalid("incident 객체가 필요합니다");
        }
        List<String> errors = new ArrayList<>();
        String title = text(incident, "title", 200, true, errors);
        String branch = text(incident, "branch", 200, true, errors);
        String commit = text(incident, "commit", 64, true, errors);
        String complaint = text(incident, "complaint", MAX_TEXT, true, errors);
        String feature = text(incident, "feature", MAX_TEXT, true, errors);
        List<String> reproduce = list(incident, "reproduce", errors);
        String dataSetup = text(incident, "dataSetup", MAX_TEXT, true, errors);
        String target = text(incident, "target", MAX_SHORT, true, errors);
        List<String> checklist = list(incident, "checklist", errors);
        String symptomTest = text(incident, "symptomTest", MAX_SHORT, true, errors);
        String sealed = text(incident, "sealedAnswer", 200_000, true, errors);
        String answer = sealed == null ? null : unseal(sealed, errors);
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("장애 과제 답변에 오류가 있습니다.", errors);
        }
        return new IncidentTicket(title, branch, commit, complaint, feature, reproduce, dataSetup, target, checklist,
                symptomTest, answer);
    }

    /**
     * 검증 답변을 읽는다.
     *
     * @param rawText (String) AI 답변 원문
     * @return 판정과 결과 JSON
     * @exception InvalidRequestException 형식이 틀렸을 때
     */
    public Verification parseVerification(String rawText) {
        JsonNode node = readRoot(rawText).get("verification");
        if (node == null || !node.isObject()) {
            throw invalid("verification 객체가 필요합니다");
        }
        List<String> errors = new ArrayList<>();
        String verdict = text(node, "verdict", 10, true, errors);
        if (verdict != null && !verdict.equals("PASS") && !verdict.equals("REWORK")) {
            errors.add("verdict 는 PASS 또는 REWORK 여야 합니다");
        }
        String summary = text(node, "summary", MAX_TEXT, true, errors);
        String before = text(node, "before", MAX_SHORT, false, errors);
        String after = text(node, "after", MAX_SHORT, false, errors);
        String review = text(node, "review", MAX_TEXT, false, errors);
        String nextStudy = text(node, "nextStudy", MAX_SHORT, false, errors);

        ObjectNode result = json.createObjectNode();
        result.put("verdict", verdict);
        result.put("summary", summary);
        var checks = result.putArray("checks");
        JsonNode checkNodes = node.get("checks");
        if (checkNodes == null || !checkNodes.isArray() || checkNodes.isEmpty()) {
            errors.add("checks 배열이 필요합니다");
        } else {
            int index = 0;
            for (JsonNode check : checkNodes) {
                index++;
                List<String> checkErrors = new ArrayList<>();
                String item = check.isObject() ? text(check, "item", MAX_SHORT, true, checkErrors) : null;
                String evidence = check.isObject() ? text(check, "evidence", MAX_TEXT, false, checkErrors) : null;
                JsonNode passed = check.get("passed");
                if (!check.isObject() || passed == null || !passed.isBoolean()) {
                    checkErrors.add("passed 는 true / false 여야 합니다");
                }
                if (!checkErrors.isEmpty()) {
                    for (String e : checkErrors) {
                        errors.add("checks #" + index + ": " + e);
                    }
                    continue;
                }
                ObjectNode out = checks.addObject();
                out.put("item", item);
                out.put("passed", passed.asBoolean());
                out.put("evidence", evidence);
            }
        }
        result.put("before", before);
        result.put("after", after);
        result.put("review", review);
        result.put("nextStudy", nextStudy);
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("검증 결과에 오류가 있습니다.", errors);
        }
        return new Verification("PASS".equals(verdict), result.toString());
    }

    // Base64 → UTF-8 → 정답 JSON 검사. 화면에 보낼 필드만 남긴 JSON 을 돌려준다
    private String unseal(String sealed, List<String> errors) {
        String decoded;
        try {
            decoded = new String(Base64.getMimeDecoder().decode(sealed.replaceAll("\\s", "")), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            errors.add("sealedAnswer 를 Base64 로 풀 수 없습니다");
            return null;
        }
        JsonNode answer;
        try {
            answer = json.readTree(decoded);
        } catch (JacksonException e) {
            errors.add("sealedAnswer 를 푼 내용이 JSON 이 아닙니다");
            return null;
        }
        if (answer == null || !answer.isObject()) {
            errors.add("sealedAnswer 를 푼 내용이 JSON 객체가 아닙니다");
            return null;
        }
        JsonNode causes = answer.get("rootCauses");
        if (causes == null || !causes.isArray() || causes.isEmpty()) {
            errors.add("정답: rootCauses 배열이 필요합니다");
        } else {
            int index = 0;
            for (JsonNode cause : causes) {
                index++;
                if (!cause.isObject() || blank(cause.get("location")) || blank(cause.get("cause"))) {
                    errors.add("정답: rootCauses #" + index + " 에 location 과 cause 가 필요합니다");
                }
            }
        }
        JsonNode hints = answer.get("hints");
        if (hints == null || !hints.isArray() || hints.size() != DevIncident.MAX_HINTS) {
            errors.add("정답: hints 는 " + DevIncident.MAX_HINTS + "개여야 합니다");
        } else {
            for (JsonNode hint : hints) {
                if (blank(hint)) {
                    errors.add("정답: 빈 힌트가 있습니다");
                    break;
                }
            }
        }
        JsonNode acceptance = answer.get("acceptance");
        if (acceptance == null || !acceptance.isArray() || acceptance.isEmpty()) {
            errors.add("정답: acceptance 배열이 필요합니다");
        }
        return answer.toString();
    }

    private static boolean blank(JsonNode node) {
        return node == null || !node.isString() || node.asString().isBlank();
    }

    // 문자열 필드: 없거나 비면 null (필수면 오류), 길이 초과는 오류
    private static String text(JsonNode node, String field, int max, boolean required, List<String> errors) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || value.isString() && value.asString().isBlank()) {
            if (required) {
                errors.add(field + " 이(가) 필요합니다");
            }
            return null;
        }
        if (!value.isString()) {
            errors.add(field + " 은(는) 문자열이어야 합니다");
            return null;
        }
        String text = value.asString().strip();
        if (text.length() > max) {
            errors.add(field + " 은(는) " + max + "자 이하여야 합니다");
            return null;
        }
        return text;
    }

    // 문자열 배열 필드 (필수, 1~20개)
    private static List<String> list(JsonNode node, String field, List<String> errors) {
        JsonNode value = node.get(field);
        if (value == null || !value.isArray() || value.isEmpty()) {
            errors.add(field + " 배열이 필요합니다");
            return List.of();
        }
        if (value.size() > MAX_ITEMS) {
            errors.add(field + " 은(는) " + MAX_ITEMS + "개까지 넣을 수 있습니다");
            return List.of();
        }
        List<String> items = new ArrayList<>();
        for (JsonNode item : value) {
            if (blank(item) || item.asString().length() > MAX_SHORT) {
                errors.add(field + " 의 각 항목은 " + MAX_SHORT + "자 이하의 문자열이어야 합니다");
                return List.of();
            }
            items.add(item.asString().strip());
        }
        return List.copyOf(items);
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
