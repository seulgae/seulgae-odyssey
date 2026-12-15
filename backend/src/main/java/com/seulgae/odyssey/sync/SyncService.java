package com.seulgae.odyssey.sync;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com.seulgae.odyssey.reward.RewardLimits;
import com.seulgae.odyssey.sync.SyncDtos.SyncApplyRequest;
import com.seulgae.odyssey.sync.SyncDtos.SyncApplyResult;
import com.seulgae.odyssey.sync.SyncDtos.SyncRewardSetting;
import com.seulgae.odyssey.sync.SyncDtos.SyncSnapshot;
import com.seulgae.odyssey.sync.SyncDtos.SyncSpend;
import com.seulgae.odyssey.sync.SyncDtos.SyncSpendUpsert;
import com.seulgae.odyssey.sync.SyncDtos.SyncTodo;
import com.seulgae.odyssey.sync.SyncDtos.SyncTodoUpsert;
import com.seulgae.odyssey.todo.entity.TodoPriority;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 앱 내보내기·불러오기용 서버 데이터 조회와 일괄 반영.
 * @author seulgae
 * @version 1.1, apply 일괄 반영 추가, snapshot 은 REPEATABLE_READ
 * @see SyncController
 */
@Service
public class SyncService {
    private static final int MONTHLY_LIMIT = RewardLimits.MONTHLY_LIMIT;
    private static final int MAX_COMPLETIONS_PER_REWARD = RewardLimits.MAX_COMPLETIONS_PER_REWARD;
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final Set<String> SPEND_KINDS = Set.of("SPEND", "PREVIOUS");
    private final JdbcTemplate jdbc;

    public SyncService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 회원의 할 일·보상 설정·사용 기록 전체를 한 시점의 일관된 모습으로 읽는다. (REPEATABLE_READ)
     * @param memberId 회원 ID
     * @return 내 서버 데이터
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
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

    /**
     * 앱의 변경을 삭제 → 할 일 → 보상 설정 → 사용 기록 순으로 반영하고 월 한도를 검증한다.
     * 검증에 실패하면 이 호출이 한 변경이 모두 되돌아간다.
     * @param memberId 회원 ID
     * @param request 반영할 변경 묶음
     * @return clientKey → 서버 ID 와 서버에 없던 항목
     * @exception IllegalArgumentException 값이 규칙을 어기거나 월 한도를 넘을 때 (400)
     */
    @Transactional
    public SyncApplyResult apply(long memberId, SyncApplyRequest request) {
        List<SyncTodoUpsert> todos = orEmpty(request.todos());
        List<SyncSpendUpsert> spends = orEmpty(request.spends());
        List<SyncRewardSetting> settings = orEmpty(request.rewardSettings());
        List<Long> deletedTodoIds = orEmpty(request.deletedTodoIds()).stream().filter(java.util.Objects::nonNull).toList();
        List<Long> deletedSpendIds = orEmpty(request.deletedSpendIds()).stream().filter(java.util.Objects::nonNull).toList();
        LocalDate today = LocalDate.now(SEOUL);

        todos.forEach(SyncService::validate);
        spends.forEach(spend -> validate(spend, today));
        settings.forEach(SyncService::validate);
        requireUniqueKeys(todos.stream().map(SyncTodoUpsert::clientKey).toList(), "할 일");
        requireUniqueKeys(spends.stream().map(SyncSpendUpsert::clientKey).toList(), "사용 기록");
        requireUniqueServerIds(todos.stream().map(SyncTodoUpsert::serverId).toList(), "할 일");
        requireUniqueServerIds(spends.stream().map(SyncSpendUpsert::serverId).toList(), "사용 기록");
        requireNoOverlap(todos.stream().map(SyncTodoUpsert::serverId).toList(), deletedTodoIds, "할 일");
        requireNoOverlap(spends.stream().map(SyncSpendUpsert::serverId).toList(), deletedSpendIds, "사용 기록");

        // 회원별 변경을 직렬화한다 (RewardController 와 같은 잠금)
        jdbc.queryForObject("SELECT member_id FROM tb_odsy_member WHERE member_id = ? FOR UPDATE", Long.class, memberId);

        // 남의 행·없는 행은 조건에 맞지 않아 지워지지 않는다
        for (Long id : deletedTodoIds) {
            jdbc.update("DELETE FROM tb_odsy_todo WHERE todo_id = ? AND member_id = ?", id, memberId);
        }
        for (Long id : deletedSpendIds) {
            jdbc.update("DELETE FROM tb_odsy_reward_spend WHERE spend_id = ? AND member_id = ?", id, memberId);
        }

        Map<String, Long> todoIds = new LinkedHashMap<>();
        List<String> missingTodos = new ArrayList<>();
        for (SyncTodoUpsert todo : todos) {
            Long id = upsertTodo(memberId, todo);
            if (id == null) {
                missingTodos.add(todo.clientKey());
            } else {
                todoIds.put(todo.clientKey(), id);
            }
        }

        settings.forEach(setting -> upsertSetting(memberId, setting));

        Map<String, Long> spendIds = new LinkedHashMap<>();
        List<String> missingSpends = new ArrayList<>();
        Set<YearMonth> changedMonths = new TreeSet<>();
        for (SyncSpendUpsert spend : spends) {
            Long id = upsertSpend(memberId, spend);
            if (id == null) {
                missingSpends.add(spend.clientKey());
            } else {
                spendIds.put(spend.clientKey(), id);
                changedMonths.add(YearMonth.from(spend.spentOn()));
            }
        }
        changedMonths.forEach(month -> requireWithinLimit(memberId, month));

        OffsetDateTime serverTime = jdbc.queryForObject("SELECT now()", OffsetDateTime.class);
        return new SyncApplyResult(todoIds, spendIds, missingTodos, missingSpends, serverTime);
    }

    // 내 할 일이면 고치고, serverId 가 없으면 만든다. 없거나 남의 것이면 null
    private Long upsertTodo(long memberId, SyncTodoUpsert todo) {
        String title = todo.title().strip();
        String holdReason = todo.held() ? todo.holdReason().strip() : null;
        OffsetDateTime heldAt = todo.held() ? orNow(todo.heldAt()) : null;
        OffsetDateTime completedAt = todo.completed() ? orNow(todo.completedAt()) : null;
        String priority = (todo.priority() == null ? TodoPriority.MEDIUM : todo.priority()).name();
        if (todo.serverId() == null) {
            return jdbc.queryForObject("""
                INSERT INTO tb_odsy_todo(member_id, title, memo, due_date, priority, completed, completed_at, held,
                    hold_reason, held_at, completion_note, ai_feedback, ai_feedback_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now())
                RETURNING todo_id
                """, Long.class, memberId, title, todo.memo(), todo.dueDate(), priority, todo.completed(), completedAt,
                todo.held(), holdReason, heldAt, todo.completionNote(), todo.aiFeedback(), todo.aiFeedbackAt(),
                orNow(todo.createdAt()));
        }
        int updated = jdbc.update("""
            UPDATE tb_odsy_todo SET title = ?, memo = ?, due_date = ?, priority = ?, completed = ?, completed_at = ?,
                held = ?, hold_reason = ?, held_at = ?, completion_note = ?, ai_feedback = ?, ai_feedback_at = ?,
                updated_at = now()
            WHERE todo_id = ? AND member_id = ?
            """, title, todo.memo(), todo.dueDate(), priority, todo.completed(), completedAt, todo.held(), holdReason,
            heldAt, todo.completionNote(), todo.aiFeedback(), todo.aiFeedbackAt(), todo.serverId(), memberId);
        return updated == 0 ? null : todo.serverId();
    }

    // RewardController.updateSettings 와 같은 ON CONFLICT 로 월별 설정을 저장한다
    private void upsertSetting(long memberId, SyncRewardSetting setting) {
        jdbc.update("""
            INSERT INTO tb_odsy_reward_settings(member_id, month_start, completions_per_reward, reward_amount)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (member_id, month_start) DO UPDATE SET
                completions_per_reward = EXCLUDED.completions_per_reward, reward_amount = EXCLUDED.reward_amount
            """, memberId, YearMonth.parse(setting.month()).atDay(1), setting.completionsPerReward(),
            setting.rewardAmount());
    }

    // 내 사용 기록이면 고치고, serverId 가 없으면 만든다. 없거나 남의 것이면 null
    private Long upsertSpend(long memberId, SyncSpendUpsert spend) {
        if (spend.serverId() == null) {
            return jdbc.queryForObject("""
                INSERT INTO tb_odsy_reward_spend(member_id, spent_on, amount, kind, memo)
                VALUES (?, ?, ?, ?, ?) RETURNING spend_id
                """, Long.class, memberId, spend.spentOn(), spend.amount(), spend.kind(), spend.memo());
        }
        int updated = jdbc.update("""
            UPDATE tb_odsy_reward_spend SET spent_on = ?, amount = ?, kind = ?, memo = ?
            WHERE spend_id = ? AND member_id = ?
            """, spend.spentOn(), spend.amount(), spend.kind(), spend.memo(), spend.serverId(), memberId);
        return updated == 0 ? null : spend.serverId();
    }

    // 그 달 사용 기록(SPEND+PREVIOUS) 합계가 월 한도 이하인지 확인한다
    private void requireWithinLimit(long memberId, YearMonth month) {
        LocalDate start = month.atDay(1);
        Long sum = jdbc.queryForObject("""
            SELECT COALESCE(SUM(amount), 0) FROM tb_odsy_reward_spend
            WHERE member_id = ? AND spent_on >= ? AND spent_on < ?
            """, Long.class, memberId, start, start.plusMonths(1));
        if (sum != null && sum > MONTHLY_LIMIT) {
            throw new IllegalArgumentException(
                month + " 사용 합계가 월 한도 " + String.format(java.util.Locale.ROOT, "%,d", MONTHLY_LIMIT) + "원을 넘어요.");
        }
    }

    // 할 일 한 건의 길이·보류 규칙 검증 (웹 TodoRequestDTO·Todo.hold 와 같은 기준)
    private static void validate(SyncTodoUpsert todo) {
        requireKey(todo.clientKey());
        if (todo.title() == null || todo.title().isBlank()) throw new IllegalArgumentException("할 일을 입력해 주세요.");
        if (todo.title().strip().length() > 200) throw new IllegalArgumentException("할 일은 200자 이하입니다.");
        if (todo.memo() != null && todo.memo().length() > 2000) throw new IllegalArgumentException("메모는 2000자 이하입니다.");
        if (todo.completionNote() != null && todo.completionNote().length() > 2000) {
            throw new IllegalArgumentException("완료 메모는 2000자 이하입니다.");
        }
        if (todo.held()) {
            if (todo.completed()) throw new IllegalArgumentException("완료한 할 일은 보류할 수 없습니다. 먼저 완료를 취소해 주세요.");
            if (todo.holdReason() == null || todo.holdReason().isBlank()) throw new IllegalArgumentException("보류 사유를 입력해 주세요.");
            if (todo.holdReason().strip().length() > 500) throw new IllegalArgumentException("보류 사유는 500자 이하입니다.");
        }
    }

    // 사용 기록 한 건의 금액·종류·날짜·메모 검증
    private static void validate(SyncSpendUpsert spend, LocalDate today) {
        requireKey(spend.clientKey());
        if (spend.amount() < 1 || spend.amount() > MONTHLY_LIMIT) {
            throw new IllegalArgumentException("사용 금액은 1원 이상 " + MONTHLY_LIMIT + "원 이하여야 해요.");
        }
        if (spend.kind() == null || !SPEND_KINDS.contains(spend.kind())) {
            throw new IllegalArgumentException("사용 기록 종류는 SPEND 또는 PREVIOUS 여야 해요.");
        }
        if (spend.spentOn() == null) throw new IllegalArgumentException("사용한 날을 입력해 주세요.");
        if (spend.spentOn().isAfter(today)) throw new IllegalArgumentException("사용한 날은 오늘 이전 날짜여야 해요.");
        if (spend.memo() != null && spend.memo().length() > 200) throw new IllegalArgumentException("사용 메모는 200자 이하입니다.");
    }

    // 보상 설정 한 건 검증 (RewardController.SettingsRequest 와 같은 범위)
    private static void validate(SyncRewardSetting setting) {
        if (setting.month() == null) throw new IllegalArgumentException("월은 YYYY-MM 형식으로 입력해 주세요.");
        try {
            YearMonth.parse(setting.month());
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("월은 YYYY-MM 형식으로 입력해 주세요.");
        }
        if (setting.completionsPerReward() < 1 || setting.completionsPerReward() > MAX_COMPLETIONS_PER_REWARD) {
            throw new IllegalArgumentException("적립 완료 건수는 1~" + MAX_COMPLETIONS_PER_REWARD + " 사이여야 해요.");
        }
        if (setting.rewardAmount() < 1 || setting.rewardAmount() > MONTHLY_LIMIT) {
            throw new IllegalArgumentException("적립 금액은 1원 이상 " + MONTHLY_LIMIT + "원 이하여야 해요.");
        }
    }

    private static void requireKey(String clientKey) {
        if (clientKey == null || clientKey.isBlank()) throw new IllegalArgumentException("clientKey 가 필요해요.");
    }

    private static void requireUniqueKeys(List<String> keys, String label) {
        if (new HashSet<>(keys).size() != keys.size()) throw new IllegalArgumentException(label + " clientKey 가 중복돼요.");
    }

    // 서로 다른 clientKey 로 같은 serverId 를 두 번 수정할 수 없다
    private static void requireUniqueServerIds(List<Long> ids, String label) {
        List<Long> present = ids.stream().filter(java.util.Objects::nonNull).toList();
        if (new HashSet<>(present).size() != present.size()) throw new IllegalArgumentException(label + " 하나를 두 번 수정할 수 없어요.");
    }

    // 같은 id 를 수정하면서 삭제할 수 없다
    private static void requireNoOverlap(List<Long> upsertIds, List<Long> deletedIds, String label) {
        Set<Long> upserted = new HashSet<>(upsertIds);
        upserted.remove(null);
        if (deletedIds.stream().anyMatch(upserted::contains)) {
            throw new IllegalArgumentException(label + " 하나를 수정하면서 동시에 삭제할 수 없어요.");
        }
    }

    private static OffsetDateTime orNow(OffsetDateTime value) {
        return value == null ? OffsetDateTime.now() : value;
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
