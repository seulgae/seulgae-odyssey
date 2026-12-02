package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import com.seulgae.odyssey.global.security.LoginMember;
import org.junit.jupiter.api.Test;

/**
 * 개발 과제 화면의 선택 삭제: 일괄 삭제 API 로 내 개발 과제만 지워진다.
 *
 * @author seulgae
 * @version 1.0, 개발 과제 선택 삭제
 * @see com.seulgae.odyssey.todo.repository.TodoRepository#deleteSelectedForMember(Long, java.util.List)
 */
class DevAssignmentDeleteDbTest extends DbTestBase {

    private long devAssignment(LoginMember me, String title) {
        LocalDate today = LocalDate.now();
        return jdbc.queryForObject("""
                INSERT INTO tb_odsy_todo(member_id, title, development_assignment, start_date, due_date)
                VALUES (?, ?, true, ?, ?) RETURNING todo_id
                """, Long.class, me.memberId(), title, today, today.plusDays(3));
    }

    @Test
    void bulkDeleteRemovesOnlyMySelectedAssignments() {
        LoginMember me = signup("dev_del_1");
        LoginMember other = signup("dev_del_2");
        long a = devAssignment(me, "과제 A");
        long b = devAssignment(me, "과제 B");
        long keep = devAssignment(me, "남길 과제");
        long theirs = devAssignment(other, "남의 과제");

        assertThat(send("POST", "/api/v1/todos/bulk-delete", me,
                "{\"ids\":[" + a + "," + b + "," + theirs + "]}")).hasStatus(204);

        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE todo_id IN (?, ?)", a, b)).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE todo_id = ?", keep)).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE todo_id = ?", theirs)).isEqualTo(1);
    }
}
