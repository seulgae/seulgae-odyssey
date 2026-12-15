package com.seulgae.odyssey.sync;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;

import com.seulgae.odyssey.sync.SyncDtos.SyncRewardSetting;
import com.seulgae.odyssey.sync.SyncDtos.SyncSnapshot;
import com.seulgae.odyssey.sync.SyncDtos.SyncSpend;
import com.seulgae.odyssey.sync.SyncDtos.SyncTodo;
import com.seulgae.odyssey.todo.entity.TodoPriority;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 앱 내보내기·불러오기용 서버 데이터 조회.
 * @author seulgae
 * @version 1.0, snapshot 조회
 * @see SyncController
 */
@Service
public class SyncService {
    static final int MONTHLY_LIMIT = 250_000;
    private final JdbcTemplate jdbc;

    public SyncService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 회원의 할 일·보상 설정·사용 기록 전체를 한 트랜잭션 시각 기준으로 읽는다.
     * @param memberId 회원 ID
     * @return 내 서버 데이터
     */
    @Transactional(readOnly = true)
    public SyncSnapshot snapshot(long memberId) {
        OffsetDateTime serverTime = jdbc.queryForObject("SELECT now()", OffsetDateTime.class);
        List<SyncTodo> todos = jdbc.query("""
            SELECT todo_id, title, memo, due_date, priority, completed, completed_at, held, hold_reason, held_at,
                   completion_note, ai_feedback, ai_feedback_at, created_at, updated_at
            FROM tb_odsy_todo WHERE member_id = ? ORDER BY todo_id
            """, (rs, i) -> new SyncTodo(rs.getLong("todo_id"), rs.getString("title"), rs.getString("memo"),
                rs.getObject("due_date", LocalDate.class), TodoPriority.valueOf(rs.getString("priority")),
                rs.getBoolean("completed"), rs.getObject("completed_at", OffsetDateTime.class),
                rs.getBoolean("held"), rs.getString("hold_reason"), rs.getObject("held_at", OffsetDateTime.class),
                rs.getString("completion_note"), rs.getString("ai_feedback"),
                rs.getObject("ai_feedback_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class), rs.getObject("updated_at", OffsetDateTime.class)),
            memberId);
        List<SyncRewardSetting> settings = jdbc.query("""
            SELECT month_start, completions_per_reward, reward_amount
            FROM tb_odsy_reward_settings WHERE member_id = ? ORDER BY month_start
            """, (rs, i) -> new SyncRewardSetting(YearMonth.from(rs.getObject("month_start", LocalDate.class)).toString(),
                rs.getInt("completions_per_reward"), rs.getInt("reward_amount")), memberId);
        List<SyncSpend> spends = jdbc.query("""
            SELECT spend_id, amount, spent_on, kind, memo
            FROM tb_odsy_reward_spend WHERE member_id = ? ORDER BY spend_id
            """, (rs, i) -> new SyncSpend(rs.getLong("spend_id"), rs.getInt("amount"),
                rs.getObject("spent_on", LocalDate.class), rs.getString("kind"), rs.getString("memo")), memberId);
        return new SyncSnapshot(serverTime, MONTHLY_LIMIT, todos, settings, spends);
    }
}
