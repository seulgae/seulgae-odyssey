package com.seulgae.odyssey.ingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.ingest.dto.ImportPayloadDTO;
import com.seulgae.odyssey.ingest.service.impl.ImportPayloadParser;
import org.junit.jupiter.api.Test;

/**
 * ChatGPT 답변의 흔한 형태를 그대로 붙여넣었을 때 JSON 을 잘 꺼내는지 확인한다 (Spring 없이 실행).
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see com.seulgae.odyssey.ingest.service.impl.ImportPayloadParser
 */
class ImportPayloadParserTest {

    private final ImportPayloadParser parser = new ImportPayloadParser();

    @Test
    void extractsJsonFromCodeFenceWithSurroundingText() {
        String answer = """
                네, 정리했어요!
                ```json
                {
                  "version": 1,
                  "todos": [{"title": "README 정리", "dueDate": "2026-11-27", "priority": "HIGH"},],
                  // 학습은 없음
                  "studies": [],
                  "jobApplications": [{"companyName": "오디세이랩", "status": "면접", "unknownField": 1}]
                }
                ```
                필요하면 더 말씀해 주세요.
                """;

        ImportPayloadDTO payload = parser.parse(answer);

        assertThat(payload.todosOrEmpty()).hasSize(1);
        assertThat(payload.todosOrEmpty().get(0).title()).isEqualTo("README 정리");
        assertThat(payload.studiesOrEmpty()).isEmpty();
        assertThat(payload.jobApplicationsOrEmpty().get(0).status()).isEqualTo("면접");
    }

    @Test
    void missingArraysAreTreatedAsEmpty() {
        ImportPayloadDTO payload = parser.parse("{\"studies\": [{\"title\": \"JPA\", \"currentAmount\": 35}]}");
        assertThat(payload.todosOrEmpty()).isEmpty();
        assertThat(payload.jobApplicationsOrEmpty()).isEmpty();
        assertThat(payload.studiesOrEmpty().get(0).currentAmount()).isEqualTo(35);
    }

    @Test
    void rejectsTextWithoutJson() {
        assertThatThrownBy(() -> parser.parse("오늘 할 일은 운동입니다."))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("JSON 을 찾을 수 없습니다");
    }

    @Test
    void rejectsBrokenJsonWithLineHint() {
        assertThatThrownBy(() -> parser.parse("{\n\"todos\": [{\"title\": \"운동\" \"memo\": \"x\"}]\n}"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("JSON 형식이 올바르지 않습니다")
                .hasMessageContaining("번째 줄");
    }

    @Test
    void rejectsEmptyPayloadAndUnsupportedVersion() {
        assertThatThrownBy(() -> parser.parse("{\"version\": 1, \"todos\": []}"))
                .hasMessageContaining("모두 비어 있습니다");
        assertThatThrownBy(() -> parser.parse("{\"version\": 2, \"todos\": [{\"title\": \"a\"}]}"))
                .hasMessageContaining("지원하지 않는 version");
    }
}
