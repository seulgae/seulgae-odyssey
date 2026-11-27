package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * 문제집 테이블(V6)이 owner 역할 소유로 만들어지고, 앱 계정이 DML 권한을 갖는지 확인한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see "V6__create_book_tables.sql"
 */
@Tag("db")
@SpringBootTest
@ActiveProfiles("local")
@Transactional
class BookSchemaDbTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void bookTablesOwnedByOwnerRoleWithAppDml() {
        assertThat(jdbc.queryForObject(
                "SELECT success FROM flyway_schema_history WHERE version = '6'", Boolean.class)).isTrue();

        for (String table : new String[] {"tb_odsy_book", "tb_odsy_book_chapter", "tb_odsy_book_question",
                "tb_odsy_book_subscription", "tb_odsy_book_answer"}) {
            assertThat(jdbc.queryForObject(
                    "SELECT tableowner FROM pg_tables WHERE schemaname = 'odyssey' AND tablename = ?",
                    String.class, table)).as(table).isEqualTo("odyssey_dev_owner");
            assertThat(jdbc.queryForObject(
                    "SELECT has_table_privilege(current_user, 'odyssey.' || ?, 'SELECT,INSERT,UPDATE,DELETE')",
                    Boolean.class, table)).as(table).isTrue();
        }
    }

    @Test
    void answerScoreOutOfRangeRejected() {
        Long memberId = jdbc.queryForObject(
                "INSERT INTO tb_odsy_member (login_id, password_hash, nickname) VALUES ('schema_u1', 'x', 'n') "
                        + "RETURNING member_id", Long.class);
        Long bookId = jdbc.queryForObject(
                "INSERT INTO tb_odsy_book (owner_member_id, title, category, source_md) VALUES (?, 't', 'LEARNING', 'md') "
                        + "RETURNING book_id", Long.class, memberId);
        Long chapterId = jdbc.queryForObject(
                "INSERT INTO tb_odsy_book_chapter (book_id, seq, title, body_md) VALUES (?, 1, 'c', '') "
                        + "RETURNING chapter_id", Long.class, bookId);
        Long questionId = jdbc.queryForObject(
                "INSERT INTO tb_odsy_book_question (book_id, chapter_id, seq, type, question, model_answer) "
                        + "VALUES (?, ?, 1, 'ESSAY', 'q', 'a') RETURNING question_id", Long.class, bookId, chapterId);

        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO tb_odsy_book_answer (question_id, member_id, answer_text, score) VALUES (?, ?, 'x', 101)",
                questionId, memberId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
