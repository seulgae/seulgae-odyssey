package com.seulgae.odyssey.ingest.service.impl;

import java.util.List;

import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.ingest.dto.ImportPayloadDTO;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.json.JsonReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * 붙여넣은 ChatGPT 답변에서 JSON 을 꺼내 ImportPayloadDTO 로 바꾼다.
 * ChatGPT 답변의 흔한 흔들림을 너그럽게 받아준다.
 * - ```json 코드 블록이나 앞뒤 설명 문장 → 첫 '{' 부터 마지막 '}' 까지만 사용
 * - 끝에 붙은 쉼표, // 주석 → 허용
 * - 모르는 필드 → 무시
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see com.seulgae.odyssey.ingest.dto.ImportPayloadDTO
 */
@Component
public class ImportPayloadParser {

    static final int MAX_ITEMS = 100;
    private static final int SUPPORTED_VERSION = 1;

    private final JsonMapper mapper = JsonMapper.builder()
            .enable(JsonReadFeature.ALLOW_TRAILING_COMMA, JsonReadFeature.ALLOW_JAVA_COMMENTS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    /**
     * 붙여넣은 원문에서 JSON 을 꺼내 해석한다.
     *
     * @param rawText (String) 붙여넣은 원문
     * @return 해석된 붙여넣기 내용
     * @exception InvalidRequestException JSON 이 없거나 형식이 틀렸거나, 비어 있거나, 100건을 넘을 때
     */
    public ImportPayloadDTO parse(String rawText) {
        String json = extractJsonObject(rawText);
        ImportPayloadDTO payload;
        try {
            payload = mapper.readValue(json, ImportPayloadDTO.class);
        } catch (JacksonException e) {
            String where = e.getLocation() == null ? ""
                    : " (" + e.getLocation().getLineNr() + "번째 줄 근처)";
            throw invalid("JSON 형식이 올바르지 않습니다" + where + ". ChatGPT 답변의 코드 블록을 그대로 붙여넣어 주세요.");
        }
        if (payload == null) {
            throw invalid("내용이 비어 있습니다.");
        }
        if (payload.version() != null && payload.version() != SUPPORTED_VERSION) {
            throw invalid("지원하지 않는 version 입니다: " + payload.version() + " (1만 지원)");
        }
        if (payload.size() == 0) {
            throw invalid("todos, studies, jobApplications 가 모두 비어 있습니다.");
        }
        if (payload.size() > MAX_ITEMS) {
            throw invalid("한 번에 " + MAX_ITEMS + "건까지만 가져올 수 있습니다. (현재 " + payload.size() + "건)");
        }
        return payload;
    }

    static String extractJsonObject(String rawText) {
        if (rawText == null) {
            throw invalid("내용이 비어 있습니다.");
        }
        int start = rawText.indexOf('{');
        int end = rawText.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw invalid("JSON 을 찾을 수 없습니다. ChatGPT 답변의 { ... } 부분을 붙여넣어 주세요.");
        }
        return rawText.substring(start, end + 1);
    }

    private static InvalidRequestException invalid(String message) {
        return new InvalidRequestException(message, List.of());
    }
}
