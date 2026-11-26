package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.ingest.dto.ImportPreviewDTO;
import com.seulgae.odyssey.ingest.dto.ImportResultDTO;
import com.seulgae.odyssey.ingest.dto.ImportRowDTO;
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
 * ChatGPT 붙여넣기 → 미리보기 → 저장 → 다시 붙여넣기(수정) 흐름을 실제 DB 에서 확인한다.
 * 트랜잭션 롤백으로 개발 DB 에 데이터가 남지 않는다.
 */
@Tag("db")
@SpringBootTest
@ActiveProfiles("local")
@Transactional
class ImportFlowDbTest {

    private static final String FIRST = """
            ```json
            {"version": 1,
             "todos": [{"title": "포트폴리오 README 정리", "dueDate": "2026-11-27", "priority": "HIGH"}],
             "studies": [{"title": "토비의 스프링", "unit": "챕터", "totalAmount": 17, "currentAmount": 7}],
             "jobApplications": [{"companyName": "오디세이랩", "positionTitle": "백엔드", "status": "APPLIED"}]}
            ```
            """;

    /** 두 번째 대화: 진도 갱신, 서류 합격, 할 일 완료, 새 할 일 */
    private static final String SECOND = """
            {"todos": [{"title": "포트폴리오 README 정리", "completed": true},
                       {"title": "면접 예상 질문 정리"}],
             "studies": [{"title": "토비의  스프링", "currentAmount": 9}],
             "jobApplications": [{"companyName": "오디세이랩", "status": "서류 합격"}]}
            """;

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
    void previewSavesNothingAndApplyWritesEachTable() {
        ImportPreviewDTO preview = importService.preview(memberId, FIRST);
        assertThat(preview.errors()).isEmpty();
        assertThat(preview.createCount()).isEqualTo(3);
        assertThat(preview.rows()).extracting(ImportRowDTO::type)
                .containsExactly("TODO", "STUDY", "JOB_APPLICATION");
        assertThat(count("tb_odsy_todo")).isZero(); // 미리보기는 저장하지 않는다

        ImportResultDTO result = importService.apply(memberId, FIRST);
        flush();
        assertThat(result.createdCount()).isEqualTo(3);
        assertThat(count("tb_odsy_todo")).isEqualTo(1);
        assertThat(count("tb_odsy_study")).isEqualTo(1);
        assertThat(count("tb_odsy_job_application")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT raw_text FROM tb_odsy_import_history WHERE import_history_id = ?",
                String.class, result.importHistoryId())).isEqualTo(FIRST);
        // 지원 단계라 지원일이 오늘로 자동 기록된다.
        assertThat(jdbc.queryForObject("SELECT applied_date IS NOT NULL FROM tb_odsy_job_application WHERE member_id = ?",
                Boolean.class, memberId)).isTrue();
    }

    @Test
    void secondImportUpdatesExistingRowsInsteadOfDuplicating() {
        importService.apply(memberId, FIRST);
        flush();

        ImportPreviewDTO preview = importService.preview(memberId, SECOND);
        assertThat(preview.errors()).isEmpty();
        assertThat(preview.createCount()).isEqualTo(1); // 면접 예상 질문 정리
        assertThat(preview.updateCount()).isEqualTo(3);
        ImportRowDTO study = preview.rows().stream().filter(r -> r.type().equals("STUDY")).findFirst().orElseThrow();
        assertThat(study.changes()).singleElement()
                .satisfies(change -> {
                    assertThat(change.field()).isEqualTo("currentAmount");
                    assertThat(change.before()).isEqualTo("7");
                    assertThat(change.after()).isEqualTo("9");
                });

        importService.apply(memberId, SECOND);
        flush();
        assertThat(count("tb_odsy_todo")).isEqualTo(2);
        assertThat(count("tb_odsy_study")).isEqualTo(1);
        assertThat(count("tb_odsy_job_application")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT current_amount FROM tb_odsy_study WHERE member_id = ?",
                Integer.class, memberId)).isEqualTo(9);
        assertThat(jdbc.queryForObject("SELECT status FROM tb_odsy_job_application WHERE member_id = ?",
                String.class, memberId)).isEqualTo("DOCUMENT_PASSED");
        assertThat(jdbc.queryForObject(
                "SELECT completed FROM tb_odsy_todo WHERE member_id = ? AND title = '포트폴리오 README 정리'",
                Boolean.class, memberId)).isTrue();

        // 같은 내용을 또 붙여넣으면 바뀌는 값이 없다.
        ImportPreviewDTO again = importService.preview(memberId, SECOND);
        assertThat(again.rows()).extracting(ImportRowDTO::action).contains("UNCHANGED");
    }

    @Test
    void anyInvalidItemBlocksTheWholeImport() {
        String broken = """
                {"todos": [{"title": "정상 항목"}, {"title": "날짜 오류", "dueDate": "11월 30일"}],
                 "studies": [{"title": "새 강의"}]}
                """;

        ImportPreviewDTO preview = importService.preview(memberId, broken);
        assertThat(preview.errors()).hasSize(2)
                .anySatisfy(error -> assertThat(error).startsWith("할 일 #2").contains("YYYY-MM-DD"))
                .anySatisfy(error -> assertThat(error).startsWith("학습 #1").contains("totalAmount"));

        assertThatThrownBy(() -> importService.apply(memberId, broken))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).getDetails()).hasSize(2));
        assertThat(count("tb_odsy_todo")).isZero(); // 정상 항목도 저장되지 않는다
    }

    private void flush() {
        entityManager.flush();
        entityManager.clear();
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE member_id = ?", Integer.class, memberId);
    }
}
