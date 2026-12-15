package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.ingest.dto.ImportPreviewDTO;
import com.seulgae.odyssey.ingest.dto.ImportResultDTO;
import com.seulgae.odyssey.ingest.dto.ImportRowDTO;
import com.seulgae.odyssey.ingest.dto.ImportTarget;
import com.seulgae.odyssey.ingest.service.ImportService;
import com.seulgae.odyssey.member.dto.SignupRequestDTO;
import com.seulgae.odyssey.member.service.AuthService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * 할 일 AI 붙여넣기 → 미리보기 → 저장 → 다시 붙여넣기(수정) 흐름을 실제 DB 에서 확인한다.
 * 트랜잭션 롤백으로 개발 DB 에 데이터가 남지 않는다.
 *
 * @author seulgae
 * @version 1.2, 할 일만 남김
 * @see com.seulgae.odyssey.ingest.service.ImportService
 */
@Tag("db")
@SpringBootTest
@ActiveProfiles("local")
@Transactional
class ImportFlowDbTest {

    private static final String TODO_FIRST = """
            ```json
            {"version": 1, "todos": [
              {"title": "포트폴리오 README 정리", "dueDate": "2026-11-30", "priority": "HIGH"},
              {"title": "운동", "priority": "LOW"}]}
            ```
            """;

    /** 두 번째 대화: 기존 할 일 완료 처리 (공백이 달라도 같은 항목) */
    private static final String TODO_DONE = "{\"todos\": [{\"title\": \"포트폴리오  README 정리\", \"completed\": true}]}";

    @Autowired
    private ImportService importService;

    @Autowired
    private AuthService authService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    private Long memberId;

    @BeforeEach
    void signup() {
        memberId = authService.signup(new SignupRequestDTO("import_tester", "password123", "임포터")).getId();
    }

    @Test
    void todoPromptMentionsTodos() {
        assertThat(importService.aiPrompt(ImportTarget.TODO)).contains("\"todos\"");
    }

    @Test
    void previewSavesNothingAndApplyWritesTodosWithHistory() {
        ImportPreviewDTO preview = importService.preview(memberId, ImportTarget.TODO, TODO_FIRST);
        assertThat(preview.errors()).isEmpty();
        assertThat(preview.createCount()).isEqualTo(2);
        assertThat(preview.rows()).extracting(ImportRowDTO::type).containsOnly("TODO");
        assertThat(count("tb_odsy_todo")).isZero(); // 미리보기는 저장하지 않는다

        ImportResultDTO result = importService.apply(memberId, ImportTarget.TODO, TODO_FIRST);
        flush();
        assertThat(result.createdCount()).isEqualTo(2);
        assertThat(count("tb_odsy_todo")).isEqualTo(2);
        assertThat(jdbc.queryForObject(
                "SELECT target || ':' || (raw_text = ?) FROM tb_odsy_import_history WHERE import_history_id = ?",
                String.class, TODO_FIRST, result.importHistoryId())).isEqualTo("TODO:true");
    }

    @Test
    void secondImportUpdatesExistingRowsInsteadOfDuplicating() {
        importService.apply(memberId, ImportTarget.TODO, TODO_FIRST);
        flush();

        ImportPreviewDTO second = importService.preview(memberId, ImportTarget.TODO, TODO_DONE);
        assertThat(second.updateCount()).isEqualTo(1);
        assertThat(second.rows().get(0).changes()).singleElement().satisfies(change -> {
            assertThat(change.field()).isEqualTo("completed");
            assertThat(change.before()).isEqualTo("false");
            assertThat(change.after()).isEqualTo("true");
        });

        importService.apply(memberId, ImportTarget.TODO, TODO_DONE);
        flush();
        assertThat(count("tb_odsy_todo")).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT completed FROM tb_odsy_todo WHERE member_id = ? AND title = '포트폴리오 README 정리'",
                Boolean.class, memberId)).isTrue();
    }

    @Test
    void payloadWithoutTodosIsRejected() {
        // 예전 형식(studies 만 있음)은 할 일이 0건이라 읽는 단계에서 거절한다
        assertThatThrownBy(() -> importService.preview(memberId, ImportTarget.TODO,
                "{\"todos\": [], \"studies\": [{\"title\": \"옛 학습\"}]}"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("todos 가 비어 있습니다");
    }

    @Test
    void anyInvalidItemBlocksTheWholeImport() {
        String broken = "{\"todos\": [{\"title\": \"정상 항목\"}, {\"title\": \"날짜 오류\", \"dueDate\": \"11월 30일\"}]}";

        ImportPreviewDTO preview = importService.preview(memberId, ImportTarget.TODO, broken);
        assertThat(preview.errors()).singleElement().asString().startsWith("할 일 #2").contains("YYYY-MM-DD");

        assertThatThrownBy(() -> importService.apply(memberId, ImportTarget.TODO, broken))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).getDetails()).hasSize(1));
        assertThat(count("tb_odsy_todo")).isZero();
    }

    private void flush() {
        entityManager.flush();
        entityManager.clear();
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE member_id = ?", Integer.class, memberId);
    }
}
