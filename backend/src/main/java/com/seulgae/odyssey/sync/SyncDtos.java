package com.seulgae.odyssey.sync;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import com.seulgae.odyssey.todo.entity.TodoPriority;

/**
 * 앱 내보내기·불러오기 API가 주고받는 값 묶음. 앱이 JSON 필드 이름을 그대로 쓴다.
 * @author seulgae
 * @version 1.0, snapshot 응답
 * @see SyncController
 */
public final class SyncDtos {
    private SyncDtos() {}

    /**
     * 내 서버 데이터 전체.
     * @param serverTime 조회 트랜잭션의 DB 시각
     * @param monthlyLimit 월 한도
     * @param todos 할 일
     * @param rewardSettings 월별 보상 설정
     * @param spends 사용 기록
     */
    public record SyncSnapshot(OffsetDateTime serverTime, int monthlyLimit, List<SyncTodo> todos,
                               List<SyncRewardSetting> rewardSettings, List<SyncSpend> spends) {}

    /** 할 일 한 건. */
    public record SyncTodo(long id, String title, String memo, LocalDate dueDate, TodoPriority priority,
                           boolean completed, OffsetDateTime completedAt, boolean held, String holdReason,
                           OffsetDateTime heldAt, String completionNote, String aiFeedback,
                           OffsetDateTime aiFeedbackAt, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}

    /**
     * 월별 보상 설정.
     * @param month YYYY-MM
     */
    public record SyncRewardSetting(String month, int completionsPerReward, int rewardAmount) {}

    /**
     * 사용 기록 한 줄.
     * @param kind SPEND 또는 PREVIOUS
     */
    public record SyncSpend(long id, int amount, LocalDate spentOn, String kind, String memo) {}
}
