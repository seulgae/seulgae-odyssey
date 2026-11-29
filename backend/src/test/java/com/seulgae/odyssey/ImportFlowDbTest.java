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
 * 화면별 ChatGPT 붙여넣기 → 미리보기 → 저장 → 다시 붙여넣기(수정) 흐름을 실제 DB 에서 확인한다.
 * 트랜잭션 롤백으로 개발 DB 에 데이터가 남지 않는다.
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see com.seulgae.odyssey.ingest.service.ImportService
 */
@Tag("db")
@SpringBootTest
@ActiveProfiles("local")
@Transactional
class ImportFlowDbTest {

    private static final String STUDY_FIRST = """
            ```json
            {"version": 1, "studies": [
              {"title": "토비의 스프링", "unit": "챕터", "totalAmount": 17, "currentAmount": 7},
              {"title": "JPA 강의", "totalAmount": 40, "currentAmount": 10}]}
            ```
            """;

    /** 두 번째 대화: 기존 학습 진도 갱신 (공백이 달라도 같은 항목) */
    private static final String STUDY_SECOND = "{\"studies\": [{\"title\": \"토비의  스프링\", \"currentAmount\": 9}]}";

    private static final String TODO_FIRST = """
            {"todos": [{"title": "포트폴리오 README 정리", "dueDate": "2026-11-30", "priority": "HIGH"}]}
            """;

    private static final String TODO_DONE = "{\"todos\": [{\"title\": \"포트폴리오 README 정리\", \"completed\": true}]}";

    private static final String JOB_FIRST = """
            {"jobApplications": [{"companyName": "오디세이랩", "positionTitle": "백엔드", "status": "APPLIED"}]}
            """;

    private static final String JOB_PASSED = "{\"jobApplications\": [{\"companyName\": \"오디세이랩\", \"status\": \"서류 합격\"}]}";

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
    void eachTargetHasItsOwnPrompt() {
        assertThat(importService.chatGptPrompt(ImportTarget.TODO)).contains("\"todos\"").doesNotContain("\"studies\": [");
        assertThat(importService.chatGptPrompt(ImportTarget.STUDY)).contains("\"studies\"");
        assertThat(importService.chatGptPrompt(ImportTarget.JOB_APPLICATION)).contains("DOCUMENT_PASSED");
    }

    /** 제목이 같은 일반 할 일과 개발 과제를 분리하고 기간 입력을 검증한다. */
    @Test
    void developmentImportPersistsRangeWithoutOverwritingRegularTodo() {
        importService.apply(memberId, ImportTarget.TODO, TODO_FIRST);
        String assignment = """
                {"todos":[{"title":"포트폴리오 README 정리","startDate":"2026-11-28","dueDate":"2026-11-30"}]}
                """;
        assertThat(importService.preview(memberId, ImportTarget.DEVELOPMENT, assignment).createCount()).isEqualTo(1);
        importService.apply(memberId, ImportTarget.DEVELOPMENT, assignment);
        flush();
        assertThat(count("tb_odsy_todo")).isEqualTo(2);
        assertThat(jdbc.queryForObject("""
                SELECT start_date::text FROM tb_odsy_todo WHERE member_id = ? AND development_assignment
                """, String.class, memberId)).isEqualTo("2026-11-28");
        assertThat(importService.preview(memberId, ImportTarget.DEVELOPMENT,
                assignment.replace("2026-11-28", "2026-12-01")).errors()).isNotEmpty();
    }

    @Test
    void previewSavesNothingAndApplyWritesTargetTableWithHistory() {
        ImportPreviewDTO preview = importService.preview(memberId, ImportTarget.STUDY, STUDY_FIRST);
        assertThat(preview.errors()).isEmpty();
        assertThat(preview.createCount()).isEqualTo(2);
        assertThat(preview.rows()).extracting(ImportRowDTO::type).containsOnly("STUDY");
        assertThat(count("tb_odsy_study")).isZero(); // 미리보기는 저장하지 않는다

        ImportResultDTO result = importService.apply(memberId, ImportTarget.STUDY, STUDY_FIRST);
        flush();
        assertThat(result.createdCount()).isEqualTo(2);
        assertThat(count("tb_odsy_study")).isEqualTo(2);
        assertThat(jdbc.queryForObject(
                "SELECT target || ':' || (raw_text = ?) FROM tb_odsy_import_history WHERE import_history_id = ?",
                String.class, STUDY_FIRST, result.importHistoryId())).isEqualTo("STUDY:true");
    }

    @Test
    void secondImportUpdatesExistingRowsInsteadOfDuplicating() {
        importService.apply(memberId, ImportTarget.STUDY, STUDY_FIRST);
        importService.apply(memberId, ImportTarget.TODO, TODO_FIRST);
        importService.apply(memberId, ImportTarget.JOB_APPLICATION, JOB_FIRST);
        flush();

        ImportPreviewDTO study = importService.preview(memberId, ImportTarget.STUDY, STUDY_SECOND);
        assertThat(study.updateCount()).isEqualTo(1);
        assertThat(study.rows().get(0).changes()).singleElement().satisfies(change -> {
            assertThat(change.field()).isEqualTo("currentAmount");
            assertThat(change.before()).isEqualTo("7");
            assertThat(change.after()).isEqualTo("9");
        });

        importService.apply(memberId, ImportTarget.STUDY, STUDY_SECOND);
        importService.apply(memberId, ImportTarget.TODO, TODO_DONE);
        importService.apply(memberId, ImportTarget.JOB_APPLICATION, JOB_PASSED);
        flush();

        assertThat(count("tb_odsy_study")).isEqualTo(2);
        assertThat(count("tb_odsy_todo")).isEqualTo(1);
        assertThat(count("tb_odsy_job_application")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT current_amount FROM tb_odsy_study WHERE member_id = ? AND title = '토비의 스프링'",
                Integer.class, memberId)).isEqualTo(9);
        assertThat(jdbc.queryForObject("SELECT completed FROM tb_odsy_todo WHERE member_id = ?",
                Boolean.class, memberId)).isTrue();
        assertThat(jdbc.queryForObject("SELECT status FROM tb_odsy_job_application WHERE member_id = ?",
                String.class, memberId)).isEqualTo("DOCUMENT_PASSED");

        // 같은 내용을 또 붙여넣으면 바뀌는 값이 없고 저장할 것도 없다.
        assertThat(importService.preview(memberId, ImportTarget.STUDY, STUDY_SECOND).rows())
                .extracting(ImportRowDTO::action).containsOnly("UNCHANGED");
        assertThatThrownBy(() -> importService.apply(memberId, ImportTarget.STUDY, STUDY_SECOND))
                .hasMessageContaining("저장할 변경 사항이 없습니다");
    }

    @Test
    void otherTargetItemsAreRejectedOnThisScreen() {
        String mixed = TODO_FIRST.replace("}]}", "}], \"studies\": [{\"title\": \"섞인 학습\", \"totalAmount\": 3}]}");

        ImportPreviewDTO preview = importService.preview(memberId, ImportTarget.TODO, mixed);
        assertThat(preview.errors()).singleElement().asString()
                .contains("할 일만 등록할 수 있습니다").contains("studies 1건");

        ImportPreviewDTO wrongScreen = importService.preview(memberId, ImportTarget.JOB_APPLICATION, TODO_FIRST);
        assertThat(wrongScreen.errors()).anySatisfy(error -> assertThat(error).contains("jobApplications 항목이 없습니다"));

        assertThatThrownBy(() -> importService.apply(memberId, ImportTarget.TODO, mixed))
                .isInstanceOf(InvalidRequestException.class);
        assertThat(count("tb_odsy_todo")).isZero(); // 정상 항목도 저장되지 않는다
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
