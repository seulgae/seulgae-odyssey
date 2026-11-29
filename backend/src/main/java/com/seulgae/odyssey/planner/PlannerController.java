package com.seulgae.odyssey.planner;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.global.security.LoginMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회원별 월간 목표, 주간 과제 및 기존 할 일 연결을 관리한다.
 * @author seulgae
 * @version 1.0, 플래너 등록과 할 일 연결 API 추가
 * @see "None"
 */
@RestController
@RequestMapping("/api/v1/planner")
public class PlannerController {
    private final JdbcTemplate jdbc;

    public PlannerController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 목표와 연결된 할 일 ID를 조회한다.
     * @param me 로그인 회원
     * @return 회원의 목표와 할 일 연결 목록
     */
    @GetMapping
    public Map<String, List<Map<String, Object>>> list(@AuthenticationPrincipal LoginMember me) {
        return Map.of(
            "plans", jdbc.queryForList("""
                SELECT plan_id AS id, parent_id AS "parentId", title, to_char(due_date, 'YYYY-MM-DD') AS "dueDate"
                FROM tb_odsy_plan WHERE member_id = ? ORDER BY due_date, plan_id
                """, me.memberId()),
            "links", jdbc.queryForList("""
                SELECT plan_id AS "planId", todo_id AS "todoId"
                FROM tb_odsy_plan_todo WHERE member_id = ?
                """, me.memberId())
        );
    }

    /**
     * 월간 목표 또는 해당 회원의 월간 목표 아래에 주간 과제를 등록한다.
     * @param me 로그인 회원
     * @param request 목표 제목, 마감일 및 상위 목표
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@AuthenticationPrincipal LoginMember me, @Valid @RequestBody PlanRequest request) {
        if (request.parentId() == null) {
            jdbc.update("INSERT INTO tb_odsy_plan (member_id, title, due_date) VALUES (?, ?, ?)",
                me.memberId(), request.title().strip(), request.dueDate());
            return;
        }
        int inserted = jdbc.update("""
            INSERT INTO tb_odsy_plan (member_id, parent_id, title, due_date)
            SELECT member_id, plan_id, ?, ? FROM tb_odsy_plan
            WHERE member_id = ? AND plan_id = ? AND parent_id IS NULL
            """, request.title().strip(), request.dueDate(), me.memberId(), request.parentId());
        if (inserted == 0) throw new NotFoundException("월간 목표를 찾을 수 없어요.");
    }

    /**
     * 기존 할 일을 주간 과제에 연결하거나 현재 연결을 옮긴다.
     * @param me 로그인 회원
     * @param planId 주간 과제 ID
     * @param todoId 할 일 ID
     */
    @PutMapping("/{planId}/todos/{todoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void link(@AuthenticationPrincipal LoginMember me, @PathVariable long planId, @PathVariable long todoId) {
        int changed = jdbc.update("""
            INSERT INTO tb_odsy_plan_todo (member_id, plan_id, todo_id)
            SELECT p.member_id, p.plan_id, t.todo_id
            FROM tb_odsy_plan p JOIN tb_odsy_todo t ON t.member_id = p.member_id
            WHERE p.member_id = ? AND p.plan_id = ? AND p.parent_id IS NOT NULL AND t.todo_id = ?
            ON CONFLICT (member_id, todo_id) DO UPDATE SET plan_id = EXCLUDED.plan_id
            """, me.memberId(), planId, todoId);
        if (changed == 0) throw new NotFoundException("과제 또는 할 일을 찾을 수 없어요.");
    }

    /**
     * 할 일을 유지한 채 주간 과제와의 연결을 해제한다.
     * @param me 로그인 회원
     * @param planId 주간 과제 ID
     * @param todoId 할 일 ID
     */
    @DeleteMapping("/{planId}/todos/{todoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal LoginMember me, @PathVariable long planId, @PathVariable long todoId) {
        jdbc.update("DELETE FROM tb_odsy_plan_todo WHERE member_id = ? AND plan_id = ? AND todo_id = ?",
            me.memberId(), planId, todoId);
    }

    /**
     * 플래너 등록 양식의 입력값을 담는다.
     * @author seulgae
     * @version 1.0, 목표 등록 입력 검증
     * @see PlannerController
     */
    public record PlanRequest(Long parentId, @NotBlank @Size(max = 200) String title, @NotNull LocalDate dueDate) {}
}
